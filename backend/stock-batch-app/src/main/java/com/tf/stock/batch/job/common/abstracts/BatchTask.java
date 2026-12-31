package com.tf.stock.batch.job.common.abstracts;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.function.LongFunction;

/** 잡마다 거래일과 대상을 결정하고, 실행 ID를 받아 업무 결과 상태를 반환한다. */
public interface BatchTask {
    String code();
    enum Mode { SCHEDULED, MANUAL }
    Optional<Plan> prepare(Instant scheduledAt, Mode mode);
    record Plan(LocalDate date, int count, LongFunction<String> execute) {}
}
