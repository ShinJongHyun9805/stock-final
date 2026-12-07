package com.tf.stock.handler.api.v1.au.barometer.dto;

import java.util.List;

/**
 * ETF 바로미터의 카테고리 그룹 response.
 */
public record BarometerGroup(
        Long categoryId,
        String categoryName,
        String itemLabel,
        List<BarometerItem> items
) {
}
