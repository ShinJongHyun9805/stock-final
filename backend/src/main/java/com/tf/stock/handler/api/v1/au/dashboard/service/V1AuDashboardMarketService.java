package com.tf.stock.handler.api.v1.au.dashboard.service;

import com.tf.stock.common.external.market.MarketIndexLookupPort;
import com.tf.stock.common.external.market.MarketIndexLookupResult;
import com.tf.stock.handler.api.v1.au.dashboard.dto.ResDashboardGetMarketIndices;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class V1AuDashboardMarketService {

    private static final Duration CACHE_TTL = Duration.ofSeconds(20);
    private static final List<MarketIndexDefinition> INDICES = List.of(
            // new MarketIndexDefinition("NASDAQ", "나스닥", "TOSSINVEST", "COMP.NAI", "COMP.NAI"),
            // new MarketIndexDefinition("SP500", "S&P 500", "TOSSINVEST", "SPX.CBI", "SPX.CBI"),
            // new MarketIndexDefinition("VIX", "공포지수", "TOSSINVEST", "RGI..VIX", "RGI..VIX"),
            new MarketIndexDefinition("KOSPI", "코스피", "TOSSINVEST", "KOSPI", "KOSPI")
    );

    private final List<MarketIndexLookupPort> marketIndexLookupPorts;
    private List<ResDashboardGetMarketIndices> cachedResponses = List.of();
    private Instant cachedAt;

    /**
     * 대시보드에 표시할 주요 시장 지수를 조회한다.
     */
    public synchronized List<ResDashboardGetMarketIndices> getMarketIndices() {
        Instant now = Instant.now();
        if (cachedAt != null && Duration.between(cachedAt, now).compareTo(CACHE_TTL) < 0) {
            return cachedResponses;
        }

        cachedResponses = INDICES.stream()
                .map(this::toResponse)
                .toList();
        cachedAt = now;
        return cachedResponses;
    }

    /**
     * 지수 정의와 Provider 조회 결과를 화면 응답으로 변환한다.
     */
    private ResDashboardGetMarketIndices toResponse(final MarketIndexDefinition definition) {
        MarketIndexLookupResult result = findLatestIndex(definition.provider(), definition.lookupSymbol())
                .orElse(null);
        if (result == null) {
            return new ResDashboardGetMarketIndices(
                    definition.code(),
                    definition.name(),
                    definition.provider(),
                    definition.providerSymbol(),
                    null,
                    null,
                    null,
                    null
            );
        }
        return new ResDashboardGetMarketIndices(
                definition.code(),
                definition.name(),
                definition.provider(),
                definition.providerSymbol(),
                result.tradeDate(),
                result.value(),
                result.change(),
                result.changeRate()
        );
    }

    /**
     * 등록된 Provider 어댑터 중 요청 Provider를 처리할 수 있는 어댑터의 결과를 사용한다.
     */
    private java.util.Optional<MarketIndexLookupResult> findLatestIndex(final String provider, final String lookupSymbol) {
        return marketIndexLookupPorts.stream()
                .map(port -> port.findLatestIndex(provider, lookupSymbol))
                .filter(java.util.Optional::isPresent)
                .map(java.util.Optional::get)
                .findFirst();
    }

    private record MarketIndexDefinition(
            String code,
            String name,
            String provider,
            String providerSymbol,
            String lookupSymbol
    ) {
    }
}
