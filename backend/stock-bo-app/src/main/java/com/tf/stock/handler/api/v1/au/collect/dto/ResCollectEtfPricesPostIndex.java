package com.tf.stock.handler.api.v1.au.collect.dto;

import com.tf.stock.dao.data_source_default.model.entity.collect.CollectExecution;
import java.time.LocalDate;

/**
 * ETF 일별 데이터 수집 요청을 접수한 뒤 즉시 반환하는 response.
 */
public record ResCollectEtfPricesPostIndex(
        /** 수집 실행 이력 ID다. */
        Long executionId,

        /** 이 날짜까지의 최신 일봉을 수집한다는 기준 거래일이다. */
        LocalDate toDate,

        /** ETF마다 요청할 최근 일봉 개수다. */
        int candleCount,

        /** 수집 실행의 현재 상태다. */
        String status,

        /** 이번 실행에서 처리할 전체 ETF item 개수다. */
        int totalCount,

        /** 성공으로 종료된 ETF item 개수다. */
        int successCount,

        /** 실패로 종료된 ETF item 개수다. */
        int failedCount
) {
    /**
     * 수집 실행 엔티티를 수집 시작 응답 DTO로 변환한다.
     */
    public static ResCollectEtfPricesPostIndex from(CollectExecution execution) {
        return new ResCollectEtfPricesPostIndex(
                execution.getId(),
                execution.getToDate(),
                execution.getCandleCount(),
                execution.getStatus().name(),
                execution.getTotalCount(),
                execution.getSuccessCount(),
                execution.getFailedCount()
        );
    }
}
