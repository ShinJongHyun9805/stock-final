package com.tf.stock.dao.data_source_default.model.entity.menu;

import com.tf.stock.common.domain.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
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
        name = "menu",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_menu_code", columnNames = "code"),
                @UniqueConstraint(name = "uk_menu_path", columnNames = "path")
        }
)
public class Menu extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "menu_id")
    private Long id;

    @Column(name = "code", nullable = false, length = 50)
    private String code;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "path", nullable = false, length = 200)
    private String path;

    @Column(name = "icon_name", nullable = false, length = 50)
    private String iconName;

    @Column(name = "display_order", nullable = false)
    private int displayOrder;

    @Column(name = "active", nullable = false)
    private boolean active = true;

    /**
     * 운영자가 관리할 수 있는 화면 이동 메뉴를 생성한다.
     */
    @Builder
    public Menu(String code, String name, String path, String iconName, int displayOrder) {
        this.code = normalizeCode(code);
        this.name = name;
        this.path = path;
        this.iconName = iconName;
        this.displayOrder = displayOrder;
    }

    /**
     * 메뉴의 표시명, 이동 경로, 아이콘, 표시 순서를 수정한다.
     */
    public void update(String code, String name, String path, String iconName, int displayOrder) {
        this.code = normalizeCode(code);
        this.name = name;
        this.path = path;
        this.iconName = iconName;
        this.displayOrder = displayOrder;
    }

    /**
     * 메뉴를 화면 노출 대상에서 제외한다.
     */
    public void deactivate() {
        this.active = false;
    }

    /**
     * 메뉴 코드 저장과 중복 검사의 기준을 통일한다.
     */
    private String normalizeCode(String code) {
        return code == null ? null : code.trim().toUpperCase();
    }
}
