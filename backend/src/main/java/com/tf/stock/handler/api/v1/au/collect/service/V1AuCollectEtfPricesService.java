package com.tf.stock.handler.api.v1.au.collect.service;

import com.tf.stock.common.exception.InvalidResourceException;
import com.tf.stock.common.exception.NotFoundException;
import com.tf.stock.common.external.market.UsMarketCalendarLookupPort;
import com.tf.stock.common.external.market.UsMarketSession;
import com.tf.stock.common.manager.collect.EtfPriceCollectionWorker;
import com.tf.stock.common.manager.collect.EtfPricePlanner;
import com.tf.stock.common.manager.collect.EtfRotationHistoryService;
import com.tf.stock.dao.data_source_default.CollectExecutionDao;
import com.tf.stock.dao.data_source_default.CollectExecutionItemDao;
import com.tf.stock.dao.data_source_default.EtfCategoryDao;
import com.tf.stock.dao.data_source_default.EtfDao;
import com.tf.stock.dao.data_source_default.model.entity.collect.CollectExecution;
import com.tf.stock.dao.data_source_default.model.entity.collect.CollectExecutionItem;
import com.tf.stock.dao.data_source_default.model.entity.collect.CollectType;
import com.tf.stock.dao.data_source_default.model.entity.etf.Etf;
import com.tf.stock.handler.api.v1.au.collect.dto.ResCollectEtfPricesPostIndex;
import java.time.Duration;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class V1AuCollectEtfPricesService {

    private static final ZoneId NEW_YORK_ZONE = ZoneId.of("America/New_York");

    private final EtfRotationHistoryService rotationHistory;
    private final EtfPricePlanner planner;
    private final EtfDao etfDao;
    private final EtfCategoryDao etfCategoryDao;
    private final CollectExecutionDao collectExecutionDao;
    private final CollectExecutionItemDao collectExecutionItemDao;
    private final EtfPriceCollectionWorker etfPriceCollectionWorker;
    private final UsMarketCalendarLookupPort usMarketCalendarLookupPort;

    @Value("${stock.collect.etf-price.candle-count}")
    private int candleCount;

    @Value("${stock.etf-price.market-close-delay}")
    private Duration marketCloseDelay;

    /**
     * ETF 일별 가격 수집 실행을 생성하고 백그라운드 처리를 시작한다.
     * 요청 일자가 있으면 해당 일자를 기준으로 수집하고, 없으면 최신 완료 미국 정규장 날짜를 자동으로 사용한다.
     * 같은 수집 유형, 기준일, 캔들 개수로 이미 실행 중인 작업이 있으면 새 작업을 만들지 않고 기존 실행 정보를 반환한다.
     */
    public synchronized ResCollectEtfPricesPostIndex postIndex(final LocalDate requestedToDate, boolean full) {
        // 사용자가 기준일을 지정하지 않은 경우, 데이터가 수집 가능한 가장 최근 미국 장 날짜를 기준일로 삼는다.
        LocalDate toDate = requestedToDate == null ? latestCompletedUsMarketDate() : requestedToDate;

        // 동일 조건의 수집 작업이 이미 실행 중이면 중복 실행을 막기 위해 기존 실행을 재사용한다.
        return collectExecutionDao.findRunningByCollectTypeAndToDateAndCandleCount(CollectType.ETF_DAILY_PRICE, toDate, candleCount)
                .map(ResCollectEtfPricesPostIndex::from)
                // 실행 중인 작업이 없을 때만 새 수집 실행을 만들고 비동기 처리를 시작한다.
                .orElseGet(() -> startNewExecution(toDate, full));
    }

    private ResCollectEtfPricesPostIndex startNewExecution(LocalDate toDate, boolean full) {
        List<Etf> etfs = findCollectionTargetEtfs();
        if (etfs.isEmpty()) throw new NotFoundException("Active ETF not found");

        var plan = planner.plan(etfs, toDate, candleCount, full);
        var pending = CollectExecution.create(CollectType.ETF_DAILY_PRICE, toDate, candleCount, plan.ranges().size());
        if (plan.ranges().isEmpty()) {
            rotationHistory.recordIfAbsent(toDate);
            pending.markRunning();
            pending.complete(0, 0);
            return ResCollectEtfPricesPostIndex.from(collectExecutionDao.save(pending));
        }
        CollectExecution execution = collectExecutionDao.save(pending);
        // 한 ETF에 불연속 누락이 있으면 구간마다 별도 요청과 재시도 이력을 남긴다.
        collectExecutionItemDao.saveAll(plan.ranges().stream()
                .map(r -> CollectExecutionItem.create(execution, r.etf(), r.end(), r.count()))
                .toList());
        etfPriceCollectionWorker.runAsync(execution.getId(), plan.dates());
        return ResCollectEtfPricesPostIndex.from(execution);
    }

    private List<Etf> findCollectionTargetEtfs() {
        // 비활성 카테고리에 속한 ETF는 수집 대상에서 제외하기 위해 활성 카테고리 ID만 먼저 모은다.
        Set<Long> activeCategoryIds = etfCategoryDao.findAllActiveOrderByDisplayOrder()
                .stream()
                .map(category -> category.getId())
                .collect(java.util.stream.Collectors.toSet());

        // 활성 ETF 목록 중에서도 활성 카테고리에 속한 ETF만 최종 수집 대상으로 남긴다.
        return etfDao.findAllActiveOrderByCategoryAndDisplayOrder()
                .stream()
                .filter(etf -> activeCategoryIds.contains(etf.getCategoryId()))
                .toList();
    }

    /**
     * 요청 일자가 없을 때 수집 기준일로 사용할 가장 최근의 완료된 미국 정규장 날짜를 찾는다.
     * 뉴욕 기준 오늘의 장 세션 중 정규장 종료 시각에 marketCloseDelay까지 지난 세션만
     * 데이터 수집이 가능한 완료 장으로 판단한다.
     */
    private LocalDate latestCompletedUsMarketDate() {
        // 정규장 종료 후 지연 시간까지 지났는지 판단하기 위한 현재 시각이다.
        OffsetDateTime now = OffsetDateTime.now();

        // 미국 장 캘린더는 뉴욕 날짜 기준으로 조회한다.
        return usMarketCalendarLookupPort.findSessions(LocalDate.now(NEW_YORK_ZONE))
                .stream()
                // 휴장일 등 정규장 종료 시각이 없는 세션은 완료 장 후보에서 제외한다.
                .filter(session -> session.regularMarketEndAt() != null)
                // 종가 직후 데이터 제공 지연을 고려해 설정된 대기 시간이 지난 장만 완료로 본다.
                .filter(session -> !session.regularMarketEndAt().plus(marketCloseDelay).isAfter(now))
                // 완료 후보가 여러 개이면 정규장 종료 시각이 가장 늦은 세션을 사용한다.
                .max(Comparator.comparing(UsMarketSession::regularMarketEndAt))
                // 외부 API 조회 기준으로 사용할 시장 날짜만 반환한다.
                .map(UsMarketSession::marketDate)
                .orElseThrow(() -> new InvalidResourceException("Completed US market date not found"));
    }
}
