package com.tf.stock.batch.job.watch_daily;

import com.tf.stock.dao.data_source_default.WatchDailyDao.Target;
import com.tf.stock.batch.job.common.abstracts.BatchTask;
import com.tf.stock.common.manager.collect.WatchDailyCollector;
import com.tf.stock.common.external.market.UsMarketCalendarLookupPort;
import com.tf.stock.common.external.market.UsMarketSession;
import com.tf.stock.common.external.tossinvest.TossInvestAccessTokenProvider;
import com.tf.stock.dao.data_source_default.BatchJobDao;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@Slf4j
@RequiredArgsConstructor
public class WatchDailyJob implements BatchTask {
    private static final ZoneId NY = ZoneId.of("America/New_York");
    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
    private final UsMarketCalendarLookupPort calendar;
    private final TossInvestAccessTokenProvider tokens;
    private final WatchDailyCollector collector;

    @Override
    public String code() {
        return BatchJobDao.WATCH;
    }

    @Override
    public Optional<Plan> prepare(Instant now, Mode mode) {
        if (!tokens.isConfigured()) {
            log.warn("대표주 수집 보류: 토스 설정 없음");
            return Optional.empty();
        }
        LocalDate today = now.atZone(NY).toLocalDate();
        List<UsMarketSession> sessions = calendar.findSessions(today);
        if (sessions.isEmpty()) log.warn("대표주 수집 보류: 미국 캘린더 조회 실패");
        return sessions.stream().filter(s -> s.regularMarketEndAt() != null)
                .filter(s -> {
                    Instant due = s.regularMarketEndAt().plusMinutes(5).toInstant();
                    return mode != Mode.SCHEDULED ? !due.isAfter(now)
                            : today.equals(s.marketDate()) && due.equals(now.truncatedTo(ChronoUnit.MINUTES));
                })
                .map(UsMarketSession::marketDate).max(Comparator.naturalOrder())
                .map(day -> {
                    LocalDate roster = now.atZone(SEOUL).toLocalDate();
                    List<Target> targets = collector.targets(roster, day);
                    return new Plan(day, targets.size(), run -> collector.collect(run, day, targets, mode == Mode.MANUAL));
                });
    }
}
