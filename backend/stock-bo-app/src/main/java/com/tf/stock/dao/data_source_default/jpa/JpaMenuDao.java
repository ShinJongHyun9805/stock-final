package com.tf.stock.dao.data_source_default.jpa;

import com.tf.stock.dao.data_source_default.MenuDao;
import com.tf.stock.dao.data_source_default.jpa.repository.MenuJpaRepository;
import com.tf.stock.dao.data_source_default.model.entity.menu.Menu;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class JpaMenuDao implements MenuDao {

    private final MenuJpaRepository menuJpaRepository;

    /**
     * 메뉴 코드 중복 여부를 확인한다.
     */
    @Override
    public boolean existsByCode(String code) {
        return menuJpaRepository.existsByCode(code);
    }

    /**
     * 메뉴 이동 경로 중복 여부를 확인한다.
     */
    @Override
    public boolean existsByPath(String path) {
        return menuJpaRepository.existsByPath(path);
    }

    /**
     * 메뉴 코드로 단건 조회한다.
     */
    @Override
    public Optional<Menu> findByCode(String code) {
        return menuJpaRepository.findByCode(code);
    }

    /**
     * 메뉴 이동 경로로 단건 조회한다.
     */
    @Override
    public Optional<Menu> findByPath(String path) {
        return menuJpaRepository.findByPath(path);
    }

    /**
     * 활성 상태인 메뉴만 단건 조회한다.
     */
    @Override
    public Optional<Menu> findByIdAndActiveTrue(Long id) {
        return menuJpaRepository.findByIdAndActiveTrue(id);
    }

    /**
     * 활성 메뉴를 화면 표시 순서 기준으로 조회한다.
     */
    @Override
    public List<Menu> findAllActiveOrderByDisplayOrder() {
        return menuJpaRepository.findAllByActiveTrueOrderByDisplayOrderAscNameAsc();
    }

    /**
     * 메뉴 엔티티를 저장한다.
     */
    @Override
    public Menu save(Menu menu) {
        return menuJpaRepository.save(menu);
    }
}
