package com.tf.stock.handler.api.v1.au.etfs.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/**
 * ETF 화면 표시 정보 수정 API의 request.
 */
public record ReqEtfsPatchPathDisplayInfo(
        @NotBlank @Size(max = 100) String name,
        @PositiveOrZero int displayOrder,
        Boolean active
) {
}
