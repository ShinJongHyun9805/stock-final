package com.tf.stock.dao.data_source_default;

import com.tf.stock.dao.data_source_default.model.entity.etf.EtfPrice;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface EtfPriceDao {

    record StoredDate(Long etfId, LocalDate tradeDate, LocalDate previousTradeDate) {}

    List<StoredDate> findIncompleteDates(LocalDate since, LocalDate through);

    List<EtfPrice> findByEtfIdAndTradeDateBetween(Long etfId, LocalDate start, LocalDate end);

    List<StoredDate> findStoredDates(LocalDate startDate, LocalDate endDate);

    /**
     * 특정 거래일의 ETF 가격 데이터를 조회한다.
     */
    List<EtfPrice> findAllByTradeDate(LocalDate tradeDate);

    /**
     * 특정 기간의 ETF 가격 데이터를 조회한다.
     */
    List<EtfPrice> findAllByTradeDateBetween(LocalDate startDate, LocalDate endDate);

    /**
     * 저장된 ETF 가격 데이터 중 최신 거래일을 조회한다.
     */
    Optional<LocalDate> findLatestTradeDate();

    /**
     * 저장된 ETF 가격 데이터 중 최근 거래일 목록을 조회한다.
     */
    List<LocalDate> findRecentTradeDates(LocalDate through, int limit);

    /**
     * ETF와 거래일 기준으로 가격 데이터를 조회한다.
     */
    Optional<EtfPrice> findByEtfIdAndTradeDate(Long etfId, LocalDate tradeDate);

    /**
     * ETF 가격 데이터를 저장한다.
     */
    EtfPrice save(EtfPrice etfPrice);
}
