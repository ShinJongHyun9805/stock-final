package com.tf.stock.handler.api.v1.au.etf_categories.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/**
 * ETF 카테고리 수정 API의 request.
 */
public record ReqEtfCategoriesPutPath(
        @NotBlank @Size(max = 50) @Pattern(regexp = "^[A-Za-z0-9_-]+$") String code,
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Size(max = 50) String itemLabel,
        @PositiveOrZero int displayOrder,
        Boolean active
) {
}
