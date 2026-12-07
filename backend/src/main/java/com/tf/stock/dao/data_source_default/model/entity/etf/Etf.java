package com.tf.stock.dao.data_source_default.model.entity.etf;

import com.tf.stock.common.domain.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(
        name = "etf",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_etf_ticker", columnNames = "ticker")
        },
        indexes = {
                @Index(name = "idx_etf_category_id", columnList = "etf_category_id")
        }
)
public class Etf extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "etf_id")
    private Long id;

    @Column(name = "etf_category_id", nullable = false)
    private Long categoryId;

    @Column(name = "ticker", nullable = false, length = 20)
    private String ticker;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "provider", nullable = false, length = 50)
    private String provider;

    @Column(name = "provider_symbol", nullable = false, length = 50)
    private String providerSymbol;

    @Column(name = "display_order", nullable = false)
    private int displayOrder;

    @Column(name = "active", nullable = false)
    private boolean active = true;

    /**
     * ETF 바로미터의 분석 대상 티커를 생성한다.
     */
    @Builder
    public Etf(
            Long categoryId,
            String ticker,
            String name,
            String provider,
            String providerSymbol,
            int displayOrder
    ) {
        this.categoryId = categoryId;
        this.ticker = normalizeTicker(ticker);
        this.name = name;
        this.provider = normalizeProvider(provider);
        this.providerSymbol = normalizeProviderSymbol(providerSymbol, ticker);
        this.displayOrder = displayOrder;
    }

    /**
     * ETF의 소속 카테고리와 표시/수집 정보를 수정한다.
     */
    public void update(
            Long categoryId,
            String ticker,
            String name,
            String provider,
            String providerSymbol,
            int displayOrder
    ) {
        this.categoryId = categoryId;
        this.ticker = normalizeTicker(ticker);
        this.name = name;
        this.provider = normalizeProvider(provider);
        this.providerSymbol = normalizeProviderSymbol(providerSymbol, ticker);
        this.displayOrder = displayOrder;
    }

    /**
     * 카테고리 내 화면 정렬 순서만 수정한다.
     */
    public void updateDisplayOrder(int displayOrder) {
        this.displayOrder = displayOrder;
    }

    /**
     * 화면 표시명과 카테고리 내 정렬 순서를 수정한다.
     */
    public void updateDisplayInfo(String name, int displayOrder) {
        this.name = name;
        this.displayOrder = displayOrder;
    }

    /**
     * 화면 표시명, 카테고리 내 정렬 순서, 활성 상태를 수정한다.
     */
    public void updateDisplayInfo(String name, int displayOrder, boolean active) {
        this.name = name;
        this.displayOrder = displayOrder;
        this.active = active;
    }

    /**
     * ETF를 가격 수집과 바로미터 표시 대상에서 제외한다.
     */
    public void deactivate() {
        this.active = false;
    }

    /**
     * 티커 저장과 중복 검사의 기준을 통일한다.
     */
    private String normalizeTicker(String ticker) {
        return ticker == null ? null : ticker.trim().toUpperCase();
    }

    /**
     * 데이터 제공자 코드를 저장 기준에 맞게 정규화한다.
     */
    private String normalizeProvider(String provider) {
        return provider == null ? null : provider.trim().toUpperCase();
    }

    /**
     * Provider 심볼이 비어 있으면 티커를 기본값으로 사용한다.
     */
    private String normalizeProviderSymbol(String providerSymbol, String ticker) {
        if (providerSymbol == null || providerSymbol.isBlank()) {
            return normalizeTicker(ticker);
        }
        return providerSymbol.trim().toUpperCase();
    }
}
