package com.tf.stock.common.manager.collect;

import com.tf.stock.common.external.etf.EtfClosingPriceLookupResult;
import com.tf.stock.common.exception.InvalidResourceException;
import com.tf.stock.dao.data_source_default.EtfPriceDao;
import com.tf.stock.dao.data_source_default.model.entity.etf.Etf;
import com.tf.stock.dao.data_source_default.model.entity.etf.EtfPrice;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class EtfPriceSaveService {

    private final EtfPriceDao etfPriceDao;

    /**
     * ETF의 최근 일봉을 짧은 트랜잭션으로 저장한다.
     */
    @Transactional
    public String saveLatestClosingPrice(Etf etf, EtfClosingPriceLookupResult lookupResult) {
        // 기존 단건 저장 호출부와의 호환을 위해 다건 저장 메서드에 1건짜리 목록으로 위임한다.
        EtfPriceSaveResult result = saveClosingPrices(etf, List.of(lookupResult));

        // insert가 발생했으면 신규 저장 상태를 반환한다.
        if (result.savedCount() > 0) {
            return "SAVED";
        }

        // insert 없이 update만 발생했으면 수정 상태를 반환한다.
        if (result.updatedCount() > 0) {
            return "UPDATED";
        }

        // 저장/수정이 모두 없으면 실패로 취급한다.
        return "FAILED";
    }

    /**
     * ETF의 여러 거래일 일봉을 하나의 짧은 트랜잭션으로 저장한다.
     */
    @Transactional
    public EtfPriceSaveResult saveClosingPrices(Etf etf, List<EtfClosingPriceLookupResult> lookupResults) {
        // 조회 결과가 없으면 처리할 candle이 없으므로 모든 카운트를 0으로 반환한다.
        if (lookupResults == null || lookupResults.isEmpty()) {
            return new EtfPriceSaveResult(0, 0, 0);
        }

        int savedCount = 0;
        int updatedCount = 0;
        int failedCount = 0;

        LocalDate previous = null;
        for (EtfClosingPriceLookupResult lookupResult : lookupResults) {
            // 저장 필수값이 빠진 candle은 DB 저장을 시도하지 않고 실패 개수만 올린다.
            if (!isSavable(lookupResult)) {
                previous = null;
                failedCount++;
                continue;
            }

            // 같은 ETF와 거래일 데이터가 이미 있으면 update, 없으면 insert한다.
            Optional<EtfPrice> existingPrice = etfPriceDao
                    .findByEtfIdAndTradeDate(etf.getId(), lookupResult.tradeDate());

            // Optional 결과에 따라 기존 엔티티 갱신 또는 신규 엔티티 생성을 선택한다.
            EtfPrice etfPrice = existingPrice
                    .map(price -> updateExistingPrice(price, lookupResult))
                    .orElseGet(() -> createPrice(etf, lookupResult));

            // JPA save를 통해 신규/수정 엔티티를 영속화한다.
            if (previous != null && previous.isBefore(lookupResult.tradeDate())) {
                etfPrice.linkPreviousTradeDate(previous);
            }
            previous = lookupResult.tradeDate();
            etfPriceDao.save(etfPrice);

            // 저장 결과 응답에 사용할 insert/update 카운트를 구분해서 올린다.
            if (existingPrice.isPresent()) {
                updatedCount++;
            } else {
                savedCount++;
            }
        }

        return new EtfPriceSaveResult(savedCount, updatedCount, failedCount);
    }

    /** 응답에 요청 범위 밖의 과거 일봉이 섞여도 기존 가격을 덮어쓰지 않는다. */
    @Transactional
    public EtfPriceSaveResult saveMissing(Etf etf, List<EtfClosingPriceLookupResult> results,
                                           List<LocalDate> dates, int start, int end) {
        var byDate = new java.util.HashMap<LocalDate, EtfClosingPriceLookupResult>();
        for (var result : results) {
            if (isSavable(result)) byDate.put(result.tradeDate(), result);
        }
        var existing = new java.util.HashMap<LocalDate, EtfPrice>();
        for (var price : etfPriceDao.findByEtfIdAndTradeDateBetween(etf.getId(), dates.get(start), dates.get(end))) {
            existing.put(price.getTradeDate(), price);
        }
        int updated = 0;
        boolean insertedEnd = false;
        int saved = 0;
        for (int i = start; i <= end; i++) {
            var result = byDate.get(dates.get(i));
            if (result == null) continue;
            EtfPrice stored = existing.get(result.tradeDate());
            if (stored != null) {
                // 조회된 엔티티는 트랜잭션 종료 시 변경 감지로 갱신한다.
                if (stored.fillMissingPrices(result.openPrice(), result.highPrice(), result.lowPrice())) updated++;
                continue;
            }
            if (i == 0) continue; // 과거 보완 대상이 수집 도중 삭제된 경우
            EtfPrice price = createPrice(etf, result);
            insertedEnd = i == end;
            price.linkPreviousTradeDate(dates.get(i - 1));
            etfPriceDao.save(price);
            saved++;
        }
        // 중간 누락을 보충하면 이미 저장되어 있던 다음 일봉의 연결도 복구한다.
        if (insertedEnd && end + 1 < dates.size()) {
            etfPriceDao.findByEtfIdAndTradeDate(etf.getId(), dates.get(end + 1))
                    .filter(next -> !dates.get(end).equals(next.getPreviousTradeDate()))
                    .ifPresent(next -> next.linkPreviousTradeDate(dates.get(end)));
        }
        return new EtfPriceSaveResult(saved, updated, end - start + 1 - saved - updated);
    }

    /** 과거 일봉 한 페이지를 검증하고 기존 종가·거래량을 유지한 채 이전 거래일을 연결한다. */
    @Transactional
    public EtfPriceSaveResult saveHistoryPage(Etf etf, List<EtfClosingPriceLookupResult> page,
                                               List<LocalDate> dates) {
        if (page.size() + 1 != dates.size()) throw new InvalidResourceException("일봉 개수 불일치");
        var stored = new java.util.HashMap<LocalDate, EtfPrice>();
        for (var row : etfPriceDao.findByEtfIdAndTradeDateBetween(etf.getId(), dates.get(1), dates.getLast())) {
            stored.put(row.getTradeDate(), row);
        }
        var sorted = page.stream().sorted(java.util.Comparator.comparing(EtfClosingPriceLookupResult::tradeDate)).toList();
        int inserted = 0, repaired = 0;
        for (int i = 1; i < dates.size(); i++) {
            var candle = sorted.get(i - 1);
            if (!isSavable(candle) || !dates.get(i).equals(candle.tradeDate())) {
                throw new InvalidResourceException("일봉 검증 실패. 해당 구간 저장을 취소했습니다.");
            }
            var row = stored.remove(candle.tradeDate());
            if (row == null) {
                row = createPrice(etf, candle);
                row.linkPreviousTradeDate(dates.get(i - 1));
                etfPriceDao.save(row);
                inserted++;
            } else {
                if (!row.fillMissingPrices(candle.openPrice(), candle.highPrice(), candle.lowPrice())) {
                    throw new InvalidResourceException("기존 종가와 고저가가 일치하지 않습니다.");
                }
                row.linkPreviousTradeDate(dates.get(i - 1));
                repaired++;
            }
        }
        if (!stored.isEmpty()) throw new InvalidResourceException("기존 거래일과 토스 응답이 다릅니다.");
        return new EtfPriceSaveResult(inserted, repaired, 0);
    }

    private boolean isSavable(EtfClosingPriceLookupResult lookupResult) {
        // 불완전하거나 고저가 범위가 잘못된 봉은 다음 수집에서 재시도한다.
        return lookupResult != null
                && lookupResult.tradeDate() != null
                && lookupResult.closePrice() != null
                && lookupResult.volume() != null && lookupResult.volume() >= 0
                && lookupResult.openPrice() != null && lookupResult.highPrice() != null
                && lookupResult.lowPrice() != null && lookupResult.lowPrice().signum() > 0
                && lookupResult.lowPrice().compareTo(lookupResult.openPrice().min(lookupResult.closePrice())) <= 0
                && lookupResult.highPrice().compareTo(lookupResult.openPrice().max(lookupResult.closePrice())) >= 0;
    }

    /**
     * 기존 가격 데이터를 최신 수집값으로 갱신한다.
     */
    private EtfPrice updateExistingPrice(EtfPrice etfPrice, EtfClosingPriceLookupResult lookupResult) {
        // 동일 거래일 데이터는 최신 수집 결과로 덮어쓴다.
        etfPrice.updatePrice(lookupResult.openPrice(), lookupResult.highPrice(), lookupResult.lowPrice(),
                lookupResult.closePrice(), lookupResult.volume());
        return etfPrice;
    }

    /**
     * 신규 가격 데이터를 생성한다.
     */
    private EtfPrice createPrice(Etf etf, EtfClosingPriceLookupResult lookupResult) {
        // 신규 거래일이면 ETF ID와 수집된 일봉 값을 이용해 새 가격 엔티티를 만든다.
        return EtfPrice.builder()
                .etfId(etf.getId())
                .tradeDate(lookupResult.tradeDate())
                .openPrice(lookupResult.openPrice())
                .highPrice(lookupResult.highPrice())
                .lowPrice(lookupResult.lowPrice())
                .closePrice(lookupResult.closePrice())
                .volume(lookupResult.volume())
                .build();
    }
}
