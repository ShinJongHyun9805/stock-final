package com.tf.stock.common.external.etf;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public interface EtfClosingPriceLookupPort {

    /**
     * Provider에서 기준일 이하의 최근 일봉 종가와 거래량을 여러 건 조회한다.
     */
    List<EtfClosingPriceLookupResult> findRecentDailyClosingPrices(
            String provider,
            String providerSymbol,
            LocalDate toDate,
            int count
    );

    /**
     * Provider에서 ETF의 최근 일봉 종가와 거래량을 조회한다.
     */
    default Optional<EtfClosingPriceLookupResult> findLatestClosingPrice(String provider, String providerSymbol) {
        return findRecentDailyClosingPrices(provider, providerSymbol, null, 5)
                .stream()
                .max(Comparator.comparing(EtfClosingPriceLookupResult::tradeDate));
    }

    /**
     * Provider에서 특정 거래일의 일봉 종가와 거래량을 조회한다.
     */
    default Optional<EtfClosingPriceLookupResult> findClosingPrice(String provider, String providerSymbol, LocalDate tradeDate) {
        return findRecentDailyClosingPrices(provider, providerSymbol, tradeDate, 5)
                .stream()
                .filter(result -> tradeDate.equals(result.tradeDate()))
                .findFirst();
    }
}
