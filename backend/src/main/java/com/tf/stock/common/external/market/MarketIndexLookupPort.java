package com.tf.stock.common.external.market;

import java.util.Optional;

public interface MarketIndexLookupPort {

    /**
     * Provider에서 시장 지수의 최근 값을 조회한다.
     */
    Optional<MarketIndexLookupResult> findLatestIndex(String provider, String providerSymbol);
}
