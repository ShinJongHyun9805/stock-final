package com.tf.stock.dao.data_source_default.jpa.repository;

import com.tf.stock.dao.data_source_default.model.entity.etf.EtfCategory;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface EtfCategoryJpaRepository extends JpaRepository<EtfCategory, Long> {

    /**
     * 카테고리 코드 중복 여부를 확인한다.
     */
    boolean existsByCode(String code);

    /**
     * 카테고리 코드로 단건 조회한다.
     */
    Optional<EtfCategory> findByCode(String code);

    /**
     * 활성 상태인 카테고리만 단건 조회한다.
     */
    Optional<EtfCategory> findByIdAndActiveTrue(Long id);

    /**
     * 특정 표시 순서를 쓰는 다른 활성 카테고리가 있는지 확인한다.
     */
    @Query("""
            select count(c) > 0
            from EtfCategory c
            where c.displayOrder = :displayOrder
              and c.active = true
              and c.id <> :excludedId
            """)
    boolean existsActiveByDisplayOrderExcludingId(int displayOrder, Long excludedId);

    /**
     * 전체 카테고리를 화면 표시 순서 기준으로 조회한다.
     */
    List<EtfCategory> findAllByOrderByDisplayOrderAscNameAsc();

    /**
     * 활성 카테고리를 화면 표시 순서 기준으로 조회한다.
     */
    List<EtfCategory> findAllByActiveTrueOrderByDisplayOrderAscNameAsc();
}
