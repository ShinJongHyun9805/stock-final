package com.tf.stock.dao.data_source_default.jpa;

import com.tf.stock.dao.data_source_default.EtfCategoryDao;
import com.tf.stock.dao.data_source_default.jpa.repository.EtfCategoryJpaRepository;
import com.tf.stock.dao.data_source_default.model.entity.etf.EtfCategory;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class JpaEtfCategoryDao implements EtfCategoryDao {

    private final EtfCategoryJpaRepository etfCategoryJpaRepository;

    /**
     * 카테고리 코드 중복 여부를 확인한다.
     */
    @Override
    public boolean existsByCode(String code) {
        return etfCategoryJpaRepository.existsByCode(code);
    }

    /**
     * 카테고리 코드로 단건 조회한다.
     */
    @Override
    public Optional<EtfCategory> findByCode(String code) {
        return etfCategoryJpaRepository.findByCode(code);
    }

    /**
     * 활성 여부와 무관하게 카테고리를 단건 조회한다.
     */
    @Override
    public Optional<EtfCategory> findById(Long id) {
        return etfCategoryJpaRepository.findById(id);
    }

    /**
     * 활성 상태인 카테고리만 단건 조회한다.
     */
    @Override
    public Optional<EtfCategory> findByIdAndActiveTrue(Long id) {
        return etfCategoryJpaRepository.findByIdAndActiveTrue(id);
    }

    /**
     * 특정 표시 순서를 쓰는 다른 활성 카테고리가 있는지 확인한다.
     */
    @Override
    public boolean existsActiveByDisplayOrderExcludingId(int displayOrder, Long excludedId) {
        return etfCategoryJpaRepository.existsActiveByDisplayOrderExcludingId(displayOrder, excludedId);
    }

    /**
     * 전체 카테고리를 화면 표시 순서 기준으로 조회한다.
     */
    @Override
    public List<EtfCategory> findAllOrderByDisplayOrder() {
        return etfCategoryJpaRepository.findAllByOrderByDisplayOrderAscNameAsc();
    }

    /**
     * 활성 카테고리를 화면 표시 순서 기준으로 조회한다.
     */
    @Override
    public List<EtfCategory> findAllActiveOrderByDisplayOrder() {
        return etfCategoryJpaRepository.findAllByActiveTrueOrderByDisplayOrderAscNameAsc();
    }

    /**
     * 카테고리 엔티티를 저장한다.
     */
    @Override
    public EtfCategory save(EtfCategory category) {
        return etfCategoryJpaRepository.save(category);
    }
}
