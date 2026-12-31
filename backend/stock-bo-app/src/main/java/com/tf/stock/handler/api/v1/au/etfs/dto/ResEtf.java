package com.tf.stock.handler.api.v1.au.etfs.dto;

import com.tf.stock.dao.data_source_default.model.entity.etf.Etf;

/**
 * ETF 조회와 등록/수정 결과로 반환하는 response.
 */
public record ResEtf(
        Long id,
        Long categoryId,
        String ticker,
        String name,
        String provider,
        String providerSymbol,
        int displayOrder,
        boolean active
) {
    /**
     * ETF 엔티티를 외부 응답 DTO로 변환한다.
     */
    public static ResEtf from(Etf etf) {
        return new ResEtf(
                etf.getId(),
                etf.getCategoryId(),
                etf.getTicker(),
                etf.getName(),
                etf.getProvider(),
                etf.getProviderSymbol(),
                etf.getDisplayOrder(),
                etf.isActive()
        );
    }
}
