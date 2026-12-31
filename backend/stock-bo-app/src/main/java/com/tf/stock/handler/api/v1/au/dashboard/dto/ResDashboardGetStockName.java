package com.tf.stock.handler.api.v1.au.dashboard.dto;

/** 종목 코드에 대응하는 표시 이름. 이름을 찾지 못하면 null을 반환한다. */
public record ResDashboardGetStockName(String name) {}
