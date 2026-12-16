package com.tf.stock.dao.data_source_default.jpa.repository;

import com.tf.stock.dao.data_source_default.EtfStockView;
import com.tf.stock.dao.data_source_default.model.entity.etf.Etf;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface EtfJpaRepository extends JpaRepository<Etf, Long> {

    /**
     * 티커 중복 여부를 확인한다.
     */
    boolean existsByTicker(String ticker);

    /**
     * 티커로 단건 조회한다.
     */
    Optional<Etf> findByTicker(String ticker);

    /**
     * 활성 상태인 ETF만 단건 조회한다.
     */
    Optional<Etf> findByIdAndActiveTrue(Long id);

    /**
     * 같은 카테고리 안에서 특정 표시 순서를 쓰는 다른 활성 ETF가 있는지 확인한다.
     */
    @Query("""
            select count(e) > 0
            from Etf e
            where e.categoryId = :categoryId
              and e.displayOrder = :displayOrder
              and e.active = true
              and e.id <> :excludedId
            """)
    boolean existsActiveByCategoryIdAndDisplayOrderExcludingId(Long categoryId, int displayOrder, Long excludedId);

    /**
     * 활성 ETF를 카테고리와 ETF 표시 순서 기준으로 조회한다.
     */
    List<Etf> findAllByActiveTrueOrderByCategoryIdAscDisplayOrderAscTickerAsc();

    /**
     * 전체 ETF를 카테고리와 ETF 표시 순서 기준으로 조회한다.
     */
    List<Etf> findAllByOrderByCategoryIdAscDisplayOrderAscTickerAsc();

    /**
     * 특정 카테고리의 활성 ETF를 표시 순서 기준으로 조회한다.
     */
    List<Etf> findAllByCategoryIdAndActiveTrueOrderByDisplayOrderAscTickerAsc(Long categoryId);

    @Query("""
            select s.stockSymbol as symbol, t.name as name, s.weight as weight, s.asOfDate as asOfDate
            from EtfStock s
            join StockTicker t on t.symbol = s.stockSymbol
            where s.etfId = :etfId
            order by s.displayOrder
            """)
    List<EtfStockView> findStocks(Long etfId);
}
