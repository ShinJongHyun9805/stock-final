package com.tf.stock.dao.data_source_default;

import com.tf.stock.dao.data_source_default.model.entity.menu.Menu;
import java.util.List;
import java.util.Optional;

public interface MenuDao {

    /**
     * 메뉴 코드 중복 여부를 확인한다.
     */
    boolean existsByCode(String code);

    /**
     * 메뉴 이동 경로 중복 여부를 확인한다.
     */
    boolean existsByPath(String path);

    /**
     * 메뉴 코드로 단건 조회한다.
     */
    Optional<Menu> findByCode(String code);

    /**
     * 메뉴 이동 경로로 단건 조회한다.
     */
    Optional<Menu> findByPath(String path);

    /**
     * 활성 상태인 메뉴만 단건 조회한다.
     */
    Optional<Menu> findByIdAndActiveTrue(Long id);

    /**
     * 활성 메뉴를 화면 표시 순서 기준으로 조회한다.
     */
    List<Menu> findAllActiveOrderByDisplayOrder();

    /**
     * 메뉴 엔티티를 저장한다.
     */
    Menu save(Menu menu);
}
