package com.tf.stock.common.external.etf;

import java.util.Map;

public record EtfRealtimeQuoteLookupResponse(
        Map<String, EtfRealtimeQuoteLookupResult> results,
        Map<String, String> failures
) {
    public static EtfRealtimeQuoteLookupResponse empty() {
        return new EtfRealtimeQuoteLookupResponse(Map.of(), Map.of());
    }
}
