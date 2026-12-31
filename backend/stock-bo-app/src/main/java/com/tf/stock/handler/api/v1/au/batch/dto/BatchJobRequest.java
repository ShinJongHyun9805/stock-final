package com.tf.stock.handler.api.v1.au.batch.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record BatchJobRequest(@NotNull @Pattern(regexp = "[YN]") String useYn) {}
