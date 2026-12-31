package com.tf.stock.common.manager.collect;

import com.tf.stock.dao.data_source_default.CollectExecutionItemDao;
import com.tf.stock.dao.data_source_default.model.entity.collect.CollectExecutionItem;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class EtfPriceCollectionWorker {

    private final CollectExecutionItemDao collectExecutionItemDao;
    private final CollectExecutionCommandService collectExecutionCommandService;
    private final EtfPriceCollectionItemProcessor itemProcessor;

    @Value("${stock.collect.etf-price.request-interval}")
    private Duration requestInterval = Duration.ZERO;

    public EtfPriceCollectionWorker(
            CollectExecutionItemDao collectExecutionItemDao,
            CollectExecutionCommandService collectExecutionCommandService,
            EtfPriceCollectionItemProcessor itemProcessor
    ) {
        this.collectExecutionItemDao = collectExecutionItemDao;
        this.collectExecutionCommandService = collectExecutionCommandService;
        this.itemProcessor = itemProcessor;
    }

    /**
     * 수집 실행 item을 백그라운드에서 순차 처리한다.
     */
    @Async("etfPriceCollectionExecutor")
    public void runAsync(Long executionId, List<LocalDate> dates) {
        try {
            // 실행 레코드를 RUNNING 상태로 바꿔 외부에서 진행 중인 작업으로 조회될 수 있게 한다.
            collectExecutionCommandService.markExecutionRunning(executionId);

            // 이번 실행에 연결된 수집 항목 ID만 뽑아 순차 처리 입력값으로 사용한다.
            List<Long> itemIds = collectExecutionItemDao.findByCollectExecutionId(executionId)
                    .stream()
                    .map(CollectExecutionItem::getId)
                    .toList();

            // Toss candles API는 429가 쉽게 발생할 수 있어 한 종목씩 처리한다.
            for (int index = 0; index < itemIds.size(); index++) {
                itemProcessor.process(itemIds.get(index), dates);

                // item 하나가 끝날 때마다 중간 집계를 저장해 프론트 폴링 화면에 진행 숫자를 보여준다.
                collectExecutionCommandService.refreshExecutionProgress(executionId);

                waitBeforeNextItem(index, itemIds.size());
            }

            // 모든 항목 처리가 끝나면 item 상태를 집계해 전체 실행 상태를 마무리한다.
            finishExecution(executionId, null);
        } catch (Exception exception) {
            // Worker 자체에서 예상하지 못한 예외가 나면 전체 실행 실패로 기록한다.
            finishExecution(executionId, exception);
        }
    }

    private void finishExecution(Long executionId, Throwable exception) {
        // ItemProcessor가 개별 실패로 흡수하지 못한 예외가 Worker 밖으로 새면 전체 실행 실패로 기록한다.
        if (exception != null) {
            collectExecutionCommandService.failExecution(executionId, exception.getMessage());
            return;
        }

        // 일반적인 ETF별 실패는 item 상태에 저장되어 있으므로 여기서 전체 실행 상태로 집계한다.
        collectExecutionCommandService.finishExecution(executionId);
    }

    private void waitBeforeNextItem(int currentIndex, int totalCount) {
        // 마지막 item 이후에는 다음 API 호출이 없으므로 쉬지 않는다.
        if (currentIndex >= totalCount - 1 || requestInterval.isZero() || requestInterval.isNegative()) {
            return;
        }

        try {
            // 종목 간 호출 간격을 둬 Toss API rate limit에 걸릴 가능성을 낮춘다.
            Thread.sleep(requestInterval.toMillis());
        } catch (InterruptedException exception) {
            // 인터럽트 상태를 복구한 뒤 Worker 실패로 기록될 수 있게 예외를 올린다.
            Thread.currentThread().interrupt();
            throw new IllegalStateException("ETF price collection interrupted while waiting next request", exception);
        }
    }
}
