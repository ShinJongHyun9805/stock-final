package com.tf.stock.common.manager.collect;

/**
 * ETF 일별 가격 다건 저장 결과.
 */
public record EtfPriceSaveResult(
        /** 새로 insert한 etf_price row 개수다. */
        int savedCount,

        /** 기존 etf_price row를 update한 개수다. */
        int updatedCount,

        /** 필수값 누락 등으로 저장하지 못한 candle 개수다. */
        int failedCount
) {
}
