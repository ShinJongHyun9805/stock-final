package com.tf.stock.handler.api.v1.au.menus.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/**
 * 메뉴 수정 API의 request.
 */
public record ReqMenusPutPath(
        @NotBlank @Size(max = 50) String code,
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Size(max = 200) String path,
        @NotBlank @Size(max = 50) String iconName,
        @PositiveOrZero int displayOrder
) {
}
