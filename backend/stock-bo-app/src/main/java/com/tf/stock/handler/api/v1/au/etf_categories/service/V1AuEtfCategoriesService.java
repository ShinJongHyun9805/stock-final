package com.tf.stock.handler.api.v1.au.etf_categories.service;

import com.tf.stock.common.exception.DuplicateResourceException;
import com.tf.stock.common.exception.InvalidResourceException;
import com.tf.stock.common.exception.NotFoundException;
import com.tf.stock.dao.data_source_default.EtfCategoryDao;
import com.tf.stock.dao.data_source_default.model.entity.etf.EtfCategory;
import com.tf.stock.handler.api.v1.au.etf_categories.dto.ReqEtfCategoriesPostIndex;
import com.tf.stock.handler.api.v1.au.etf_categories.dto.ReqEtfCategoriesPutPath;
import com.tf.stock.handler.api.v1.au.etf_categories.dto.ResEtfCategory;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class V1AuEtfCategoriesService {

    private final EtfCategoryDao etfCategoryDao;

    /** 활성 필터에 맞는 카테고리 목록을 표시 순서로 조회한다. */
    @Cacheable(cacheNames = "etfCategories", key = "#includeInactive ? 'all' : 'active'")
    public List<ResEtfCategory> getIndex(final boolean includeInactive) {
        List<EtfCategory> categories = includeInactive
                ? etfCategoryDao.findAllOrderByDisplayOrder()
                : etfCategoryDao.findAllActiveOrderByDisplayOrder();
        return categories.stream().map(ResEtfCategory::from).toList();
    }

    /**
     * 신규 ETF 카테고리를 등록한다.
     */
    @Transactional
    @CacheEvict(cacheNames = "etfCategories", allEntries = true)
    public ResEtfCategory postIndex(final ReqEtfCategoriesPostIndex request) {
        String code = normalizeCode(request.code());

        // 1. 카테고리 중복 검사
        validateCreateUnique(code);

        // 2. 카테고리 생성
        EtfCategory category = EtfCategory.builder()
                .code(code)
                .name(request.name())
                .itemLabel(request.itemLabel())
                .displayOrder(request.displayOrder())
                .build();

        // 3. 카테고리 저장
        return ResEtfCategory.from(etfCategoryDao.save(category));
    }

    /**
     * 기존 ETF 카테고리의 표시 정보, 순서, 활성 상태를 수정한다.
     */
    @Transactional
    @CacheEvict(cacheNames = "etfCategories", allEntries = true)
    public ResEtfCategory putPath(final Long id, final ReqEtfCategoriesPutPath request) {
        EtfCategory category = getCategory(id);
        String code = normalizeCode(request.code());
        validateUpdateUnique(id, code);
        boolean active = request.active() == null ? category.isActive() : request.active();
        if (active) {
            validateDisplayOrderUnique(id, request.displayOrder());
        }

        category.update(
                code,
                request.name(),
                request.itemLabel(),
                request.displayOrder(),
                active
        );
        return ResEtfCategory.from(category);
    }

    /**
     * ETF 카테고리를 물리 삭제하지 않고 비활성화한다.
     */
    @Transactional
    @CacheEvict(cacheNames = "etfCategories", allEntries = true)
    public void deletePath(final Long id) {
        getActiveCategory(id).deactivate();
    }

    /**
     * 활성 ETF 카테고리 엔티티를 조회한다.
     */
    public EtfCategory getActiveCategory(final Long id) {
        return etfCategoryDao.findByIdAndActiveTrue(id)
                .orElseThrow(() -> new NotFoundException("ETF category not found: " + id));
    }

    /**
     * 활성 여부와 무관하게 ETF 카테고리 엔티티를 조회한다.
     */
    public EtfCategory getCategory(final Long id) {
        return etfCategoryDao.findById(id)
                .orElseThrow(() -> new NotFoundException("ETF category not found: " + id));
    }

    /**
     * 신규 등록 시 카테고리 코드 중복을 검사한다.
     */
    private void validateCreateUnique(final String code) {
        if (etfCategoryDao.existsByCode(code)) {
            throw new DuplicateResourceException("ETF category code already exists: " + code);
        }
    }

    /**
     * 수정 시 현재 카테고리를 제외하고 코드 중복을 검사한다.
     */
    private void validateUpdateUnique(final Long id, final String code) {
        etfCategoryDao.findByCode(code)
                .filter(category -> !category.getId().equals(id))
                .ifPresent(category -> {
                    throw new DuplicateResourceException("ETF category code already exists: " + code);
                });
    }

    /**
     * 활성 카테고리끼리는 표시 순서가 겹치지 않도록 검사한다.
     */
    private void validateDisplayOrderUnique(final Long id, final int displayOrder) {
        if (etfCategoryDao.existsActiveByDisplayOrderExcludingId(displayOrder, id)) {
            throw new InvalidResourceException("ETF category display order already exists: " + displayOrder);
        }
    }

    private String normalizeCode(final String code) {
        // 카테고리 코드는 DB 값으로 관리하되, 비교/중복 검사가 흔들리지 않도록 대문자로 정규화한다.
        return code.trim().toUpperCase(Locale.ROOT);
    }
}
