package com.tf.stock.common.external.market;

import java.time.LocalDate;
import java.util.List;

public interface UsMarketCalendarLookupPort {

    /**
     * 기준 미국 현지 날짜 주변의 미국 시장 운영 일정을 조회한다.
     */
    List<UsMarketSession> findSessions(LocalDate baseDate);
}
