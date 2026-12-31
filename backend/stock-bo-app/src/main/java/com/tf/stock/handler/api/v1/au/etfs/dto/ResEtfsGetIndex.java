package com.tf.stock.handler.api.v1.au.etfs.dto;

import com.tf.stock.dao.data_source_default.model.entity.etf.Etf;
import com.tf.stock.dao.data_source_default.model.entity.etf.EtfCategory;

/**
 * 카테고리 표시 정보가 포함된 ETF 목록 response.
 */
public record ResEtfsGetIndex(
        Long id,
        Long categoryId,
        String categoryCode,
        String categoryName,
        String ticker,
        String name,
        String provider,
        String providerSymbol,
        int displayOrder,
        boolean active
) {
    /**
     * ETF와 카테고리 엔티티를 외부 응답 DTO로 변환한다.
     */
    public static ResEtfsGetIndex from(Etf etf, EtfCategory category) {
        return new ResEtfsGetIndex(
                etf.getId(),
                category.getId(),
                category.getCode(),
                category.getName(),
                etf.getTicker(),
                etf.getName(),
                etf.getProvider(),
                etf.getProviderSymbol(),
                etf.getDisplayOrder(),
                etf.isActive()
        );
    }
}
