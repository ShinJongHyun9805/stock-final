package com.tf.stock.common.external.tossinvest;

import com.tf.stock.common.external.etf.EtfSymbolLookupPort;
import com.tf.stock.common.external.etf.EtfSymbolLookupResult;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class TossInvestEtfSymbolClient implements EtfSymbolLookupPort {

    private static final String PROVIDER = "TOSSINVEST";
    private static final String PROVIDER_ALIAS = "TOSS";

    @Override
    public Optional<EtfSymbolLookupResult> findEtfSymbol(String provider, String ticker) {
        if (!supports(provider)) {
            return Optional.empty();
        }

        String normalizedTicker = normalizeTicker(ticker);
        if (normalizedTicker.isBlank() || !normalizedTicker.matches("^[A-Z0-9.\\-]+$")) {
            return Optional.empty();
        }

        // 토스 현재가 API는 미국 티커/국내 6자리 심볼 자체를 providerSymbol로 사용한다.
        return Optional.of(new EtfSymbolLookupResult(
                normalizedTicker,
                normalizedTicker,
                "",
                "ETF",
                normalizedTicker
        ));
    }

    private boolean supports(String provider) {
        return PROVIDER.equalsIgnoreCase(provider) || PROVIDER_ALIAS.equalsIgnoreCase(provider);
    }

    private String normalizeTicker(String ticker) {
        return ticker == null ? "" : ticker.trim().toUpperCase();
    }
}
