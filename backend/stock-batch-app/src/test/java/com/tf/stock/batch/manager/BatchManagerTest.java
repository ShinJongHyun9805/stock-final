package com.tf.stock.batch.manager;

import com.tf.stock.batch.job.common.abstracts.BatchTask.Mode;
import com.tf.stock.dao.data_source_default.BatchRunDao;
import com.tf.stock.batch.handler.api.v1.au.batch.BatchControlController;
import com.tf.stock.batch.job.common.abstracts.BatchTask;
import com.tf.stock.dao.data_source_default.BatchJobDao;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.quartz.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest(properties = {
        "spring.sql.init.mode=never", "spring.datasource.url=jdbc:h2:mem:batch", "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver", "stock.toss-invest.client-id=",
        "stock.toss-invest.client-secret=", "stock.batch.control-token=test-only"
}, webEnvironment = SpringBootTest.WebEnvironment.NONE)
class BatchManagerTest {
    @MockitoBean BatchJobDao jobs;
    @MockitoBean BatchRunDao runs;
    @Autowired QuartzFixture fixture;
    @Autowired BatchManager manager;
    @Autowired Scheduler scheduler;
    @Autowired BatchControlController control;

    @org.springframework.boot.test.context.TestConfiguration
    static class Config {
        @org.springframework.context.annotation.Bean
        QuartzFixture fixture() { return new QuartzFixture(); }
    }

    static class QuartzFixture implements BatchTask {
        volatile boolean wasManual;
        public String code() { return "TEST_JOB"; }
        public Optional<Plan> prepare(java.time.Instant time, Mode mode) {
            wasManual = mode == Mode.MANUAL;
            return Optional.of(new Plan(LocalDate.of(2026, 12, 29), 1, id -> "SUCCESS"));
        }
    }

    @Test
    void reloadRunAndDisableWithRealQuartz() throws Exception {
        String code = fixture.code();
        var key = new JobKey(code, "stock");
        var trigger = new TriggerKey(code, "stock");
        when(jobs.active()).thenReturn(List.of(new BatchJobDao.Job(code,"fixture",
                "0 5 13,16 * * MON-FRI", "America/New_York","Y")));
        when(jobs.enabled(code)).thenReturn(true);
        doAnswer(inv -> { inv.<Runnable>getArgument(1).run(); return null; }).when(runs).exclusively(eq(code), any());
        when(runs.start(eq(code), any(), eq(1))).thenReturn(123L);
        manager.reloadSchedules();
        assertThat(scheduler.getJobDetail(key).isConcurrentExecutionDisallowed()).isTrue();
        var cron = (CronTrigger) scheduler.getTrigger(trigger);
        assertThat(cron.getCronExpression()).isEqualTo("0 5 13,16 ? * MON-FRI");
        assertThat(cron.getTimeZone().getID()).isEqualTo("America/New_York");
        when(jobs.active()).thenReturn(List.of(new BatchJobDao.Job(code,"fixture","0 0 1 1 1 ?","UTC","Y")));
        var reset = new BatchControlController.Request("reset", null);
        assertThat(control.handle("Bearer test-only", reset).getStatusCode().value()).isEqualTo(200);
        assertThat(((CronTrigger) scheduler.getTrigger(trigger)).getCronExpression()).isEqualTo("0 0 1 1 1 ?");
        var run = new BatchControlController.Request("run", code);
        assertThat(control.handle("", run).getStatusCode().value()).isEqualTo(403);
        assertThat(control.handle("Bearer test-only", run).getStatusCode().value()).isEqualTo(202);
        verify(runs, timeout(5000)).finish(123L, "SUCCESS");
        assertThat(fixture.wasManual).isTrue();
        when(jobs.active()).thenReturn(List.of());
        when(jobs.enabled(code)).thenReturn(false);
        assertThat(manager.requestRun(code)).isFalse();
        assertThat(scheduler.checkExists(key)).isFalse();
    }
}
