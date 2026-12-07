package com.tf.stock.common.manager.collect;

import com.tf.stock.common.external.etf.EtfClosingPriceLookupResult;
import com.tf.stock.dao.data_source_default.EtfPriceDao;
import com.tf.stock.dao.data_source_default.model.entity.etf.Etf;
import com.tf.stock.dao.data_source_default.model.entity.etf.EtfPrice;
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
     * ETF의 최근 종가와 거래량을 짧은 트랜잭션으로 저장한다.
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
     * ETF의 여러 거래일 종가와 거래량을 하나의 짧은 트랜잭션으로 저장한다.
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

        for (EtfClosingPriceLookupResult lookupResult : lookupResults) {
            // 저장 필수값이 빠진 candle은 DB 저장을 시도하지 않고 실패 개수만 올린다.
            if (!isSavable(lookupResult)) {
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

    /**
     * etf_price 저장에 필요한 필수값이 모두 있는지 확인한다.
     */
    private boolean isSavable(EtfClosingPriceLookupResult lookupResult) {
        // tradeDate, closePrice, volume은 etf_price 테이블의 필수 컬럼이다.
        return lookupResult != null
                && lookupResult.tradeDate() != null
                && lookupResult.closePrice() != null
                && lookupResult.volume() != null;
    }

    /**
     * 기존 가격 데이터를 최신 수집값으로 갱신한다.
     */
    private EtfPrice updateExistingPrice(EtfPrice etfPrice, EtfClosingPriceLookupResult lookupResult) {
        // 동일 거래일 데이터는 최신 수집 결과로 덮어쓴다.
        etfPrice.updatePrice(lookupResult.closePrice(), lookupResult.volume());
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
                .closePrice(lookupResult.closePrice())
                .volume(lookupResult.volume())
                .build();
    }
}
