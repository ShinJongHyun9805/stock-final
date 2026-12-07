package com.tf.stock.handler.api.v1.au.barometer.dto;

import java.util.List;

public record BarometerViewGroup(
        Long categoryId,
        String categoryName,
        String itemLabel,
        List<BarometerViewItem> items
) {
}
