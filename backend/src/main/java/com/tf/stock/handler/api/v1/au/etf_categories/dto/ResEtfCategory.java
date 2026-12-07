package com.tf.stock.handler.api.v1.au.etf_categories.dto;

import com.tf.stock.dao.data_source_default.model.entity.etf.EtfCategory;

/**
 * ETF 카테고리 조회와 등록/수정 결과로 반환하는 response.
 */
public record ResEtfCategory(
        Long id,
        String code,
        String name,
        String itemLabel,
        int displayOrder,
        boolean active
) {
    /**
     * ETF 카테고리 엔티티를 외부 응답 DTO로 변환한다.
     */
    public static ResEtfCategory from(EtfCategory category) {
        return new ResEtfCategory(
                category.getId(),
                category.getCode(),
                category.getName(),
                category.getItemLabel(),
                category.getDisplayOrder(),
                category.isActive()
        );
    }
}
