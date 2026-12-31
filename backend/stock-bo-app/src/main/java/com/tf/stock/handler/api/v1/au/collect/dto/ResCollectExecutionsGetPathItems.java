package com.tf.stock.handler.api.v1.au.collect.dto;

import com.tf.stock.dao.data_source_default.model.entity.collect.CollectExecutionItem;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 수집 실행에 포함된 ETF item의 처리 결과를 조회할 때 반환하는 response.
 */
public record ResCollectExecutionsGetPathItems(
        /** 수집 실행 item ID다. */
        Long itemId,

        /** 이 item이 속한 수집 실행 이력 ID다. */
        Long executionId,

        /** 이 item이 수집한 ETF ID다. */
        Long etfId,

        /** 실행 당시의 ETF 화면 티커다. */
        String ticker,

        /** 실행 당시의 데이터 제공자 코드다. */
        String provider,

        /** 실행 당시 외부 API 조회에 사용한 provider 심볼이다. */
        String providerSymbol,

        /** 이 날짜까지의 최신 일봉을 저장한다는 기준 거래일이다. */
        LocalDate toDate,

        /** 이 ETF item에서 요청한 최근 일봉 개수다. */
        int candleCount,

        /** ETF item의 처리 상태다. */
        String status,

        /** 새로 insert한 etf_price row 개수다. */
        int savedPriceCount,

        /** 기존 etf_price row를 update한 개수다. */
        int updatedPriceCount,

        /** 저장하지 못한 candle 개수다. */
        int failedPriceCount,

        /** ETF item 처리 중 발생한 오류 메시지다. */
        String errorMessage,

        /** 이 ETF item 처리를 시작한 시각이다. */
        LocalDateTime startedAt,

        /** 이 ETF item 처리를 종료한 시각이다. */
        LocalDateTime finishedAt
) {
    /**
     * 수집 실행 item 엔티티를 item 응답 DTO로 변환한다.
     */
    public static ResCollectExecutionsGetPathItems from(CollectExecutionItem item) {
        return new ResCollectExecutionsGetPathItems(
                item.getId(),
                item.getCollectExecution().getId(),
                item.getEtfId(),
                item.getTicker(),
                item.getProvider(),
                item.getProviderSymbol(),
                item.getToDate(),
                item.getCandleCount(),
                item.getStatus().name(),
                item.getSavedPriceCount(),
                item.getUpdatedPriceCount(),
                item.getFailedPriceCount(),
                item.getErrorMessage(),
                item.getStartedAt(),
                item.getFinishedAt()
        );
    }
}
