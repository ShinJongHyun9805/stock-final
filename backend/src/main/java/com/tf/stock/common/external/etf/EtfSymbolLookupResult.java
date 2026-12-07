package com.tf.stock.common.external.etf;

public record EtfSymbolLookupResult(
        String symbol,
        String name,
        String exchange,
        String quoteType,
        String providerSymbol
) {
    /**
     * 조회 결과가 ETF 상품인지 확인한다.
     */
    public boolean isEtf() {
        return "ETF".equalsIgnoreCase(quoteType);
    }
}
