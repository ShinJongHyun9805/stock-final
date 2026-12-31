package com.tf.stock.handler.api.v1.au.menus.dto;

import com.tf.stock.dao.data_source_default.model.entity.menu.Menu;

/**
 * 메뉴 조회와 등록/수정 결과로 반환하는 response.
 */
public record ResMenu(
        Long id,
        String code,
        String name,
        String path,
        String iconName,
        int displayOrder,
        boolean active
) {
    /**
     * 메뉴 엔티티를 외부 응답 DTO로 변환한다.
     */
    public static ResMenu from(Menu menu) {
        return new ResMenu(
                menu.getId(),
                menu.getCode(),
                menu.getName(),
                menu.getPath(),
                menu.getIconName(),
                menu.getDisplayOrder(),
                menu.isActive()
        );
    }
}
