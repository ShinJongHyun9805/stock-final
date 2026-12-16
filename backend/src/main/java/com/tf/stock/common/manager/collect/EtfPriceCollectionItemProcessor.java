package com.tf.stock.common.manager.collect;

import com.tf.stock.common.exception.NotFoundException;
import com.tf.stock.common.external.etf.EtfClosingPriceLookupException;
import com.tf.stock.common.external.etf.EtfClosingPriceLookupPort;
import com.tf.stock.common.external.etf.EtfClosingPriceLookupResult;
import com.tf.stock.dao.data_source_default.EtfDao;
import com.tf.stock.dao.data_source_default.model.entity.collect.CollectExecutionItem;
import com.tf.stock.dao.data_source_default.model.entity.etf.Etf;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class EtfPriceCollectionItemProcessor {

    private final EtfDao etfDao;
    private final List<EtfClosingPriceLookupPort> etfClosingPriceLookupPorts;
    private final EtfPriceSaveService etfPriceSaveService;
    private final CollectExecutionCommandService collectExecutionCommandService;

    @Value("${stock.collect.etf-price.item-retry-count}")
    private int itemRetryCount = 0;

    @Value("${stock.collect.etf-price.retry-backoff}")
    private Duration retryBackoff = Duration.ZERO;

    /**
     * ETF 수집 item 하나를 처리한다.
     */
    public void process(Long itemId, List<LocalDate> dates) {
        try {
            // item을 RUNNING으로 바꾸는 단계부터 개별 item 처리 범위로 본다.
            CollectExecutionItem item = collectExecutionCommandService.markItemRunning(itemId);

            // item에는 실행 당시의 etfId만 들어 있으므로 실제 저장에 사용할 ETF 엔티티를 다시 조회한다.
            Etf etf = etfDao.findById(item.getEtfId())
                    .orElseThrow(() -> new NotFoundException("ETF not found: " + item.getEtfId()));

            // provider/providerSymbol/toDate/candleCount 기준으로 최근 일봉 종가 목록을 조회한다.
            List<EtfClosingPriceLookupResult> lookupResults = findClosingPricesWithRetry(item);
            if (lookupResults.isEmpty()) {
                // 조회된 candle이 하나도 없으면 저장할 데이터가 없으므로 이 ETF item만 실패 처리한다.
                collectExecutionCommandService.markItemFailed(itemId, "closing price not found");
                return;
            }

            // 조회된 여러 거래일의 종가를 etf_price에 insert/update하고 결과 개수를 받는다.
            EtfPriceSaveResult saveResult;
            if (dates.isEmpty()) {
                saveResult = etfPriceSaveService.saveClosingPrices(etf, lookupResults);
            } else {
                int end = dates.indexOf(item.getToDate());
                saveResult = etfPriceSaveService.saveMissing(etf, lookupResults, dates, end - item.getCandleCount() + 1, end);
            }
            int savedOrUpdatedCount = saveResult.savedCount() + saveResult.updatedCount();
            if (savedOrUpdatedCount == 0) {
                // 조회는 됐지만 저장/수정이 하나도 안 됐으면 item 전체 실패로 본다.
                collectExecutionCommandService.markItemFailed(itemId, "closing price save failed");
            } else if (saveResult.failedCount() > 0) {
                // 일부 candle은 저장됐고 일부는 누락됐으면 부분 실패로 남겨 화면/이력에서 구분한다.
                collectExecutionCommandService.markItemPartialFailed(
                        itemId,
                        saveResult.savedCount(),
                        saveResult.updatedCount(),
                        saveResult.failedCount(),
                        "some candles were not saved"
                );
            } else {
                // 모든 candle이 저장 또는 수정됐으면 이 ETF item은 성공 처리한다.
                collectExecutionCommandService.markItemSuccess(
                        itemId,
                        saveResult.savedCount(),
                        saveResult.updatedCount()
                );
            }
        } catch (Exception exception) {
            // ETF 하나에서 발생한 예외는 worker 전체 예외로 올리지 않고 해당 item 실패로 흡수한다.
            markItemFailedQuietly(itemId, exception.getMessage());
        }
    }

    private void markItemFailedQuietly(Long itemId, String errorMessage) {
        try {
            // 실패 원인을 item에 기록해 전체 실행 집계에서 FAILED로 잡히게 한다.
            collectExecutionCommandService.markItemFailed(itemId, errorMessage);
        } catch (Exception ignored) {
            // 실패 상태 기록 자체가 실패해도 worker를 터뜨리지 않는다.
        }
    }

    private List<EtfClosingPriceLookupResult> findClosingPricesWithRetry(CollectExecutionItem item) {
        // itemRetryCount는 "추가 재시도 횟수"이므로 실제 시도 횟수는 최초 1회 + 재시도 횟수다.
        int maxAttempts = Math.max(1, itemRetryCount + 1);
        EtfClosingPriceLookupException lastException = null;

        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                // 정상 조회되면 즉시 결과를 반환하고 더 이상 재시도하지 않는다.
                return findClosingPrices(item);
            } catch (EtfClosingPriceLookupException exception) {
                lastException = exception;
                if (!isRateLimitException(exception)) {
                    // 429가 아닌 오류는 재시도해도 해결될 가능성이 낮으므로 원본 오류를 그대로 기록한다.
                    throw exception;
                }
                if (attempt == maxAttempts) {
                    // 마지막 시도까지 429가 계속되면 아래에서 재시도 소진 메시지로 실패 처리한다.
                    break;
                }

                // 429는 잠깐 쉬었다가 같은 종목만 다시 조회한다.
                waitBeforeRetry();
            }
        }

        throw new EtfClosingPriceLookupException(
                "Toss candles rate limit retry exhausted. attempts="
                        + maxAttempts
                        + ", lastError="
                        + lastException.getMessage(),
                lastException
        );
    }

    private boolean isRateLimitException(EtfClosingPriceLookupException exception) {
        String message = exception.getMessage();
        if (message == null) {
            return false;
        }

        // Toss adapter의 상세 오류 메시지에서 HTTP 429 또는 rate-limit 코드를 감지한다.
        return message.contains("status=429")
                || message.contains("rate-limit")
                || message.contains("rate limit");
    }

    private void waitBeforeRetry() {
        if (retryBackoff.isZero() || retryBackoff.isNegative()) {
            return;
        }

        try {
            // 같은 종목 재시도 전에 backoff를 둬 바로 또 429를 맞는 상황을 줄인다.
            Thread.sleep(retryBackoff.toMillis());
        } catch (InterruptedException exception) {
            // 인터럽트 상태를 복구한 뒤 item 실패로 기록될 수 있게 런타임 예외로 바꾼다.
            Thread.currentThread().interrupt();
            throw new IllegalStateException("ETF price collection retry interrupted", exception);
        }
    }

    private List<EtfClosingPriceLookupResult> findClosingPrices(CollectExecutionItem item) {
        // 등록된 조회 port 중 현재 provider를 처리할 수 있는 구현체가 결과를 반환한다.
        return etfClosingPriceLookupPorts.stream()
                .map(port -> port.findRecentDailyClosingPrices(
                        item.getProvider(),
                        item.getProviderSymbol(),
                        item.getToDate(),
                        item.getCandleCount()
                ))
                // provider가 맞지 않거나 조회 실패한 port는 빈 목록을 반환하므로 건너뛴다.
                .filter(results -> !results.isEmpty())
                // 결과를 반환한 첫 번째 port를 사용한다. 현재는 Toss adapter가 이 역할을 한다.
                .findFirst()
                .orElse(List.of());
    }
}
