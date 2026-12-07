package com.tf.stock.handler.api.v1.na.auth.dto;

import jakarta.validation.constraints.NotBlank;

public record ReqAuthPostLogin(
        @NotBlank String username,
        @NotBlank String password
) {
}
