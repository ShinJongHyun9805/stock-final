package com.tf.stock.dao.data_source_default.jpa;

import com.tf.stock.dao.data_source_default.EtfPriceDao;
import com.tf.stock.dao.data_source_default.jpa.repository.EtfPriceJpaRepository;
import com.tf.stock.dao.data_source_default.model.entity.etf.EtfPrice;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class JpaEtfPriceDao implements EtfPriceDao {

    private final EtfPriceJpaRepository etfPriceJpaRepository;

    @Override
    public List<StoredDate> findIncompleteDates(LocalDate since, LocalDate through) {
        return etfPriceJpaRepository.findIncompleteDates(since, through);
    }

    @Override
    public List<EtfPrice> findByEtfIdAndTradeDateBetween(Long etfId, LocalDate start, LocalDate end) {
        return etfPriceJpaRepository.findByEtfIdAndTradeDateBetween(etfId, start, end);
    }

    @Override
    public List<StoredDate> findStoredDates(LocalDate startDate, LocalDate endDate) {
        return etfPriceJpaRepository.findAllProjectedByTradeDateBetween(startDate, endDate);
    }

    /**
     * 특정 거래일의 ETF 가격 데이터를 조회한다.
     */
    @Override
    public List<EtfPrice> findAllByTradeDate(LocalDate tradeDate) {
        return etfPriceJpaRepository.findAllByTradeDate(tradeDate);
    }

    /**
     * 특정 기간의 ETF 가격 데이터를 조회한다.
     */
    @Override
    public List<EtfPrice> findAllByTradeDateBetween(LocalDate startDate, LocalDate endDate) {
        return etfPriceJpaRepository.findAllByTradeDateBetween(startDate, endDate);
    }

    /**
     * 저장된 ETF 가격 데이터 중 최신 거래일을 조회한다.
     */
    @Override
    public Optional<LocalDate> findLatestTradeDate() {
        return etfPriceJpaRepository.findLatestTradeDate();
    }

    /**
     * 저장된 ETF 가격 데이터 중 최근 거래일 목록을 조회한다.
     */
    @Override
    public List<LocalDate> findRecentTradeDates(LocalDate through, int limit) {
        if (limit <= 0) {
            return List.of();
        }
        return etfPriceJpaRepository.findRecentTradeDates(through, PageRequest.of(0, limit))
                .stream()
                .sorted()
                .toList();
    }

    /**
     * ETF와 거래일 기준으로 가격 데이터를 조회한다.
     */
    @Override
    public Optional<EtfPrice> findByEtfIdAndTradeDate(Long etfId, LocalDate tradeDate) {
        return etfPriceJpaRepository.findByEtfIdAndTradeDate(etfId, tradeDate);
    }

    /**
     * ETF 가격 데이터를 저장한다.
     */
    @Override
    public EtfPrice save(EtfPrice etfPrice) {
        return etfPriceJpaRepository.save(etfPrice);
    }
}
