package com.tf.stock.handler.api.v1.au.collect.dto;

import com.tf.stock.dao.data_source_default.model.entity.collect.CollectExecution;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 수집 실행 이력의 현재 상태를 조회할 때 반환하는 response.
 */
public record ResCollectExecutionsGetDetail(
        /** 수집 실행 이력 ID다. */
        Long executionId,

        /** 실행한 수집 작업 종류다. */
        String collectType,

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
        int failedCount,

        /** 사용자가 수집을 요청한 시각이다. */
        LocalDateTime requestedAt,

        /** 백그라운드 worker가 실제 수집을 시작한 시각이다. */
        LocalDateTime startedAt,

        /** 백그라운드 worker가 수집을 종료한 시각이다. */
        LocalDateTime finishedAt,

        /** 실행 전체가 실패했을 때 남기는 오류 메시지다. */
        String errorMessage
) {
    /**
     * 수집 실행 엔티티를 실행 상태 응답 DTO로 변환한다.
     */
    public static ResCollectExecutionsGetDetail from(CollectExecution execution) {
        return new ResCollectExecutionsGetDetail(
                execution.getId(),
                execution.getCollectType().name(),
                execution.getToDate(),
                execution.getCandleCount(),
                execution.getStatus().name(),
                execution.getTotalCount(),
                execution.getSuccessCount(),
                execution.getFailedCount(),
                execution.getRequestedAt(),
                execution.getStartedAt(),
                execution.getFinishedAt(),
                execution.getErrorMessage()
        );
    }
}
