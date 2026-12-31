package com.tf.stock.dao.data_source_default.jpa;

import com.tf.stock.dao.data_source_default.EtfStockView;
import com.tf.stock.dao.data_source_default.EtfDao;
import com.tf.stock.dao.data_source_default.jpa.repository.EtfJpaRepository;
import com.tf.stock.dao.data_source_default.model.entity.etf.Etf;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class JpaEtfDao implements EtfDao {

    private final EtfJpaRepository etfJpaRepository;

    /**
     * 티커 중복 여부를 확인한다.
     */
    @Override
    public boolean existsByTicker(String ticker) {
        return etfJpaRepository.existsByTicker(ticker);
    }

    /**
     * 티커로 단건 조회한다.
     */
    @Override
    public Optional<Etf> findByTicker(String ticker) {
        return etfJpaRepository.findByTicker(ticker);
    }

    /**
     * 활성 여부와 무관하게 ETF를 단건 조회한다.
     */
    @Override
    public Optional<Etf> findById(Long id) {
        return etfJpaRepository.findById(id);
    }

    /**
     * 활성 상태인 ETF만 단건 조회한다.
     */
    @Override
    public Optional<Etf> findByIdAndActiveTrue(Long id) {
        return etfJpaRepository.findByIdAndActiveTrue(id);
    }

    /**
     * 같은 카테고리 안에서 특정 표시 순서를 쓰는 다른 활성 ETF가 있는지 확인한다.
     */
    @Override
    public boolean existsActiveByCategoryIdAndDisplayOrderExcludingId(
            Long categoryId,
            int displayOrder,
            Long excludedId
    ) {
        return etfJpaRepository.existsActiveByCategoryIdAndDisplayOrderExcludingId(
                categoryId,
                displayOrder,
                excludedId
        );
    }

    /**
     * 활성 ETF를 카테고리와 ETF 표시 순서 기준으로 조회한다.
     */
    @Override
    public List<Etf> findAllActiveOrderByCategoryAndDisplayOrder() {
        return etfJpaRepository.findAllByActiveTrueOrderByCategoryIdAscDisplayOrderAscTickerAsc();
    }

    /**
     * 전체 ETF를 카테고리와 ETF 표시 순서 기준으로 조회한다.
     */
    @Override
    public List<Etf> findAllOrderByCategoryAndDisplayOrder() {
        return etfJpaRepository.findAllByOrderByCategoryIdAscDisplayOrderAscTickerAsc();
    }

    /**
     * 특정 카테고리의 활성 ETF를 표시 순서 기준으로 조회한다.
     */
    @Override
    public List<Etf> findAllActiveByCategoryIdOrderByDisplayOrder(Long categoryId) {
        return etfJpaRepository.findAllByCategoryIdAndActiveTrueOrderByDisplayOrderAscTickerAsc(categoryId);
    }

    /**
     * ETF 엔티티를 저장한다.
     */
    @Override
    public Etf save(Etf etf) {
        return etfJpaRepository.save(etf);
    }

    @Override
    public List<EtfStockView> findStocks(Long etfId) {
        return etfJpaRepository.findStocks(etfId);
    }
}
