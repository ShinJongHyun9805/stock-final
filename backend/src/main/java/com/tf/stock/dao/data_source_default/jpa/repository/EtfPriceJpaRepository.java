package com.tf.stock.dao.data_source_default.jpa.repository;

import com.tf.stock.dao.data_source_default.model.entity.etf.EtfPrice;
import com.tf.stock.dao.data_source_default.EtfPriceDao.StoredDate;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface EtfPriceJpaRepository extends JpaRepository<EtfPrice, Long> {

    @Query("""
            select p.etfId, p.tradeDate, p.previousTradeDate from EtfPrice p
            where p.tradeDate between :since and :through
              and (p.openPrice is null or p.highPrice is null or p.lowPrice is null)
            """)
    List<StoredDate> findIncompleteDates(LocalDate since, LocalDate through);

    List<EtfPrice> findByEtfIdAndTradeDateBetween(Long etfId, LocalDate start, LocalDate end);

    List<StoredDate> findAllProjectedByTradeDateBetween(LocalDate startDate, LocalDate endDate);

    /**
     * 특정 거래일의 ETF 가격 데이터를 조회한다.
     */
    List<EtfPrice> findAllByTradeDate(LocalDate tradeDate);

    /**
     * 특정 기간의 ETF 가격 데이터를 조회한다.
     */
    List<EtfPrice> findAllByTradeDateBetween(LocalDate startDate, LocalDate endDate);

    /**
     * ETF와 거래일 기준으로 가격 데이터를 조회한다.
     */
    Optional<EtfPrice> findByEtfIdAndTradeDate(Long etfId, LocalDate tradeDate);

    /**
     * 저장된 ETF 가격 데이터 중 최신 거래일을 조회한다.
     */
    @Query("select max(p.tradeDate) from EtfPrice p")
    Optional<LocalDate> findLatestTradeDate();

    /**
     * 저장된 ETF 가격 데이터 중 최근 거래일 목록을 최신순으로 조회한다.
     */
    @Query("select distinct p.tradeDate from EtfPrice p where p.tradeDate <= :through order by p.tradeDate desc")
    List<LocalDate> findRecentTradeDates(LocalDate through, Pageable pageable);
}
