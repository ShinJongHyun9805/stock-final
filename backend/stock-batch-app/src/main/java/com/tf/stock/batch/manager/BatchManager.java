package com.tf.stock.batch.manager;

import com.tf.stock.batch.job.common.abstracts.BatchTask.Mode;
import com.tf.stock.batch.job.common.DispatchJob;
import com.tf.stock.batch.service.BatchJobExecutor;
import com.tf.stock.dao.data_source_default.BatchJobDao;
import java.time.ZoneId;
import java.util.HashSet;
import java.util.List;
import java.util.TimeZone;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.quartz.*;
import org.quartz.impl.matchers.GroupMatcher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class BatchManager {
    private static final String GROUP = "stock";
    private final Scheduler scheduler;
    private final BatchJobDao jobs;
    private final BatchJobExecutor executor;

    @Scheduled(fixedDelay = 15000)
    public synchronized void reloadSchedules() throws SchedulerException {
        var stale = new HashSet<>(scheduler.getJobKeys(GroupMatcher.jobGroupEquals(GROUP)));
        for (var row : jobs.active()) {
            String code = row.jobCode();
            if (!executor.supports(code)) {
                log.warn("등록되지 않은 배치 코드 {}", code);
                continue;
            }
            var key = new JobKey(code, GROUP);
            var triggerKey = new TriggerKey(code, GROUP);
            try {
                var zone = TimeZone.getTimeZone(ZoneId.of(row.timezone()));
                var expression = quartzCron(row.cronExpression());
                var old = (CronTrigger) scheduler.getTrigger(triggerKey);
                if (old == null || !expression.equals(old.getCronExpression()) || !zone.equals(old.getTimeZone())) {
                    var trigger = TriggerBuilder.newTrigger().withIdentity(triggerKey).forJob(key)
                            .withSchedule(CronScheduleBuilder.cronSchedule(expression)
                                    .inTimeZone(zone).withMisfireHandlingInstructionDoNothing()).build();
                    if (old == null) {
                        var job = JobBuilder.newJob(DispatchJob.class).withIdentity(key)
                                .usingJobData("mode", Mode.SCHEDULED.name()).build();
                        scheduler.scheduleJob(job, trigger);
                    } else {
                        scheduler.rescheduleJob(triggerKey, trigger);
                    }
                }
                stale.remove(key);
            } catch (RuntimeException invalid) {
                log.error("크론 또는 시간대 확인 필요 code={}", code);
            }
        }
        if (!stale.isEmpty()) scheduler.deleteJobs(List.copyOf(stale));
    }

    static String quartzCron(String expression) {
        var fields = expression.trim().split("\\s+");
        if (fields.length == 6 && "*".equals(fields[3]) && !"?".equals(fields[5])) fields[3] = "?";
        return String.join(" ", fields);
    }

    public synchronized boolean requestRun(String code) throws SchedulerException {
        reloadSchedules();
        var key = new JobKey(code, GROUP);
        if (!jobs.enabled(code) || !scheduler.checkExists(key)) return false;
        var data = new JobDataMap();
        data.put("mode", Mode.MANUAL.name());
        scheduler.triggerJob(key, data);
        return true;
    }
}
