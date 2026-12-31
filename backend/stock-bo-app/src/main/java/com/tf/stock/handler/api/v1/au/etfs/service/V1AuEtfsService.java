package com.tf.stock.handler.api.v1.au.etfs.service;

import com.tf.stock.common.exception.DuplicateResourceException;
import com.tf.stock.common.exception.InvalidResourceException;
import com.tf.stock.common.exception.NotFoundException;
import com.tf.stock.common.external.etf.EtfSymbolLookupPort;
import com.tf.stock.common.external.etf.EtfSymbolLookupResult;
import com.tf.stock.dao.data_source_default.EtfCategoryDao;
import com.tf.stock.dao.data_source_default.EtfDao;
import com.tf.stock.dao.data_source_default.model.entity.etf.Etf;
import com.tf.stock.dao.data_source_default.model.entity.etf.EtfCategory;
import com.tf.stock.handler.api.v1.au.etfs.dto.ReqEtfsPatchPathDisplayInfo;
import com.tf.stock.handler.api.v1.au.etfs.dto.ReqEtfsPatchPathDisplayOrder;
import com.tf.stock.handler.api.v1.au.etfs.dto.ReqEtfsPostIndex;
import com.tf.stock.handler.api.v1.au.etfs.dto.ReqEtfsPutPath;
import com.tf.stock.handler.api.v1.au.etfs.dto.ResEtf;
import com.tf.stock.handler.api.v1.au.etfs.dto.ResEtfsGetIndex;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class V1AuEtfsService {

    private final EtfDao etfDao;
    private final EtfCategoryDao etfCategoryDao;
    private final List<EtfSymbolLookupPort> etfSymbolLookupPorts;

    /**
     * 활성 ETF 목록을 카테고리 정보와 함께 조회한다.
     */
    public List<ResEtfsGetIndex> findActiveEtfs() {
        return getIndex(false);
    }

    /**
     * ETF 목록을 카테고리 정보와 함께 조회한다.
     * includeInactive=true는 관리 화면에서 비활성 ETF도 다시 켤 수 있게 하기 위한 옵션이다.
     */
    public List<ResEtfsGetIndex> getIndex(final boolean includeInactive) {
        List<Etf> etfs = includeInactive
                ? etfDao.findAllOrderByCategoryAndDisplayOrder()
                : etfDao.findAllActiveOrderByCategoryAndDisplayOrder();
        Map<Long, EtfCategory> categoriesById = etfCategoryDao.findAllActiveOrderByDisplayOrder()
                .stream()
                .collect(Collectors.toMap(EtfCategory::getId, Function.identity()));

        return etfs.stream()
                .filter(etf -> categoriesById.containsKey(etf.getCategoryId()))
                .map(etf -> ResEtfsGetIndex.from(etf, categoriesById.get(etf.getCategoryId())))
                .toList();
    }

    /**
     * 신규 ETF 티커를 등록한다.
     */
    @Transactional
    public ResEtf postIndex(final ReqEtfsPostIndex request) {

        // 1. 입력한 티커 값 확인
        String ticker = normalizeTicker(request.ticker());

        // 2. 중복 검사
        validateCreateUnique(ticker);

        // 3. 해당 티커의 카테고리 조회
        EtfCategory category = getActiveCategory(request.categoryId());

        // 4. Provider 심볼 검증
        EtfSymbolLookupResult lookupResult = validateEtfSymbol(request.provider(), ticker);

        Etf etf = Etf.builder()
                .categoryId(category.getId())
                .ticker(ticker)
                .name(request.name())
                .provider(request.provider())
                .providerSymbol(lookupResult.providerSymbol())
                .displayOrder(request.displayOrder())
                .build();

        return ResEtf.from(etfDao.save(etf));
    }

    /**
     * 기존 ETF의 소속 카테고리와 표시/수집 정보를 수정한다.
     */
    @Transactional
    public ResEtf putPath(final Long id, final ReqEtfsPutPath request) {
        Etf etf = getActiveEtf(id);
        String ticker = normalizeTicker(request.ticker());
        validateUpdateUnique(id, ticker);
        EtfCategory category = getActiveCategory(request.categoryId());
        validateDisplayOrderUnique(etf, request.displayOrder());
        EtfSymbolLookupResult lookupResult = validateEtfSymbol(request.provider(), ticker);

        etf.update(
                category.getId(),
                ticker,
                request.name(),
                request.provider(),
                lookupResult.providerSymbol(),
                request.displayOrder()
        );
        return ResEtf.from(etf);
    }

    /**
     * ETF의 화면 정렬 순서만 수정한다.
     */
    @Transactional
    public ResEtf patchPathDisplayOrder(final Long id, final ReqEtfsPatchPathDisplayOrder request) {
        Etf etf = getActiveEtf(id);
        validateDisplayOrderUnique(etf, request.displayOrder());
        etf.updateDisplayOrder(request.displayOrder());
        return ResEtf.from(etf);
    }

    /**
     * ETF의 화면 표시명과 정렬 순서를 수정한다.
     */
    @Transactional
    public ResEtf patchPathDisplayInfo(final Long id, final ReqEtfsPatchPathDisplayInfo request) {
        Etf etf = getEtf(id);
        boolean active = request.active() == null ? etf.isActive() : request.active();
        if (active) {
            validateDisplayOrderUnique(etf, request.displayOrder());
        }
        etf.updateDisplayInfo(request.name(), request.displayOrder(), active);
        return ResEtf.from(etf);
    }

    /**
     * ETF를 물리 삭제하지 않고 비활성화한다.
     */
    @Transactional
    public void deletePath(final Long id) {
        getActiveEtf(id).deactivate();
    }

    /**
     * 활성 ETF 엔티티를 조회한다.
     */
    public Etf getActiveEtf(final Long id) {
        return etfDao.findByIdAndActiveTrue(id)
                .orElseThrow(() -> new NotFoundException("ETF not found: " + id));
    }

    /**
     * 활성 여부와 무관하게 ETF 엔티티를 조회한다.
     */
    public Etf getEtf(final Long id) {
        return etfDao.findById(id)
                .orElseThrow(() -> new NotFoundException("ETF not found: " + id));
    }

    /**
     * 활성 ETF 카테고리 엔티티를 조회한다.
     */
    private EtfCategory getActiveCategory(final Long categoryId) {
        return etfCategoryDao.findByIdAndActiveTrue(categoryId)
                .orElseThrow(() -> new NotFoundException("ETF category not found: " + categoryId));
    }

    /**
     * 신규 등록 시 티커 중복을 검사한다.
     */
    private void validateCreateUnique(final String ticker) {
        if (etfDao.existsByTicker(ticker)) {
            throw new DuplicateResourceException("ETF ticker already exists: " + ticker);
        }
    }

    /**
     * 수정 시 현재 ETF를 제외하고 티커 중복을 검사한다.
     */
    private void validateUpdateUnique(final Long id, final String ticker) {
        etfDao.findByTicker(ticker)
                .filter(etf -> !etf.getId().equals(id))
                .ifPresent(etf -> {
                    throw new DuplicateResourceException("ETF ticker already exists: " + ticker);
                });
    }

    /**
     * 같은 카테고리 안에서 활성 ETF끼리 정렬 순서가 겹치지 않도록 검사한다.
     */
    private void validateDisplayOrderUnique(final Etf etf, final int displayOrder) {
        if (etfDao.existsActiveByCategoryIdAndDisplayOrderExcludingId(
                etf.getCategoryId(),
                displayOrder,
                etf.getId()
        )) {
            throw new DuplicateResourceException(
                    "ETF display order already exists in category. categoryId=%d, displayOrder=%d"
                            .formatted(etf.getCategoryId(), displayOrder)
            );
        }
    }

    /**
     * Provider에서 티커가 실제 ETF로 조회되는지 검증한다.
     */
    private EtfSymbolLookupResult validateEtfSymbol(final String provider, final String ticker) {
        return etfSymbolLookupPorts.stream()
                .map(port -> port.findEtfSymbol(provider, ticker))
                .filter(Optional::isPresent)
                .map(Optional::get)
                .findFirst()
                .orElseThrow(() -> new InvalidResourceException(
                        "Ticker is not valid for provider. provider=%s, ticker=%s".formatted(provider, ticker)
                ));
    }

    /**
     * 티커 중복 검사와 저장값을 동일한 기준으로 맞춘다.
     */
    private String normalizeTicker(final String ticker) {
        return ticker == null ? null : ticker.trim().toUpperCase();
    }
}
