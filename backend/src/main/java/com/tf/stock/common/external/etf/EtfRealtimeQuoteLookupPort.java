package com.tf.stock.common.external.etf;

import java.util.List;

public interface EtfRealtimeQuoteLookupPort {

    EtfRealtimeQuoteLookupResponse findLatestQuotes(String provider, List<String> providerSymbols);
}
