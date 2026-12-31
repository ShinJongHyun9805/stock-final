package com.tf.stock.dao.data_source_default.model.entity.etf;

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
        name = "etf_category",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_etf_category_code", columnNames = "code")
        }
)
public class EtfCategory extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "etf_category_id")
    private Long id;

    @Column(name = "code", nullable = false, length = 50)
    private String code;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "item_label", nullable = false, length = 50)
    private String itemLabel;

    @Column(name = "display_order", nullable = false)
    private int displayOrder;

    @Column(name = "active", nullable = false)
    private boolean active = true;

    /**
     * ETF 바로미터 화면의 그룹 카테고리를 생성한다.
     */
    @Builder
    public EtfCategory(String code, String name, String itemLabel, int displayOrder) {
        this.code = code;
        this.name = name;
        this.itemLabel = itemLabel;
        this.displayOrder = displayOrder;
    }

    /**
     * ETF 카테고리의 표시 정보, 순서, 활성 상태를 수정한다.
     */
    public void update(String code, String name, String itemLabel, int displayOrder, boolean active) {
        this.code = code;
        this.name = name;
        this.itemLabel = itemLabel;
        this.displayOrder = displayOrder;
        this.active = active;
    }

    /**
     * ETF 카테고리를 화면과 등록 대상에서 제외한다.
     */
    public void deactivate() {
        this.active = false;
    }
}
