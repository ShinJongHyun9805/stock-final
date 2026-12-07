package com.tf.stock.common.external.etf;

import java.util.Optional;

public interface EtfSymbolLookupPort {

    /**
     * Provider에서 티커를 조회하고 ETF로 등록 가능한 심볼인지 검증한다.
     */
    Optional<EtfSymbolLookupResult> findEtfSymbol(String provider, String ticker);
}
