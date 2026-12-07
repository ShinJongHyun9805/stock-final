package com.tf.stock.handler.api.v1.au.etfs.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/**
 * ETF 등록 API의 request.
 */
public record ReqEtfsPostIndex(
        @NotNull Long categoryId,
        @NotBlank @Size(max = 20) String ticker,
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Size(max = 50) String provider,
        @PositiveOrZero int displayOrder
) {
}
