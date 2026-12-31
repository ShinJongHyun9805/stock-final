package com.tf.stock.handler.api.v1.au.etfs.dto;

import jakarta.validation.constraints.PositiveOrZero;

/**
 * ETF 정렬 순서 수정 API의 request.
 */
public record ReqEtfsPatchPathDisplayOrder(
        @PositiveOrZero int displayOrder
) {
}
