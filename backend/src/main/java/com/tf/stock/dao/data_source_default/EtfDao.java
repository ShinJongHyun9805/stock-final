package com.tf.stock.dao.data_source_default;

import com.tf.stock.dao.data_source_default.model.entity.etf.Etf;
import java.util.List;
import java.util.Optional;

public interface EtfDao {

    /**
     * 티커 중복 여부를 확인한다.
     */
    boolean existsByTicker(String ticker);

    /**
     * 티커로 단건 조회한다.
     */
    Optional<Etf> findByTicker(String ticker);

    /**
     * 활성 여부와 무관하게 ETF를 단건 조회한다.
     */
    Optional<Etf> findById(Long id);

    /**
     * 활성 상태인 ETF만 단건 조회한다.
     */
    Optional<Etf> findByIdAndActiveTrue(Long id);

    /**
     * 같은 카테고리 안에서 특정 표시 순서를 쓰는 다른 활성 ETF가 있는지 확인한다.
     */
    boolean existsActiveByCategoryIdAndDisplayOrderExcludingId(Long categoryId, int displayOrder, Long excludedId);

    /**
     * 활성 ETF를 카테고리와 ETF 표시 순서 기준으로 조회한다.
     */
    List<Etf> findAllActiveOrderByCategoryAndDisplayOrder();

    /**
     * 전체 ETF를 카테고리와 ETF 표시 순서 기준으로 조회한다.
     */
    List<Etf> findAllOrderByCategoryAndDisplayOrder();

    /**
     * 특정 카테고리의 활성 ETF를 표시 순서 기준으로 조회한다.
     */
    List<Etf> findAllActiveByCategoryIdOrderByDisplayOrder(Long categoryId);

    /**
     * ETF 엔티티를 저장한다.
     */
    Etf save(Etf etf);

    List<EtfStockView> findStocks(Long etfId);
}
