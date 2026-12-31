package com.tf.stock.batch.service;

import com.tf.stock.batch.job.common.abstracts.BatchTask.Mode;
import com.tf.stock.dao.data_source_default.BatchRunDao;
import com.tf.stock.batch.job.common.abstracts.BatchTask;
import com.tf.stock.dao.data_source_default.BatchJobDao;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class BatchJobExecutor {
    private final Map<String, BatchTask> tasks;
    private final BatchJobDao jobs;
    private final BatchRunDao runs;

    public BatchJobExecutor(List<BatchTask> tasks, BatchJobDao jobs, BatchRunDao runs) {
        this.tasks = tasks.stream().collect(Collectors.toUnmodifiableMap(BatchTask::code, Function.identity()));
        this.jobs = jobs;
        this.runs = runs;
    }

    public boolean supports(String code) {
        return tasks.containsKey(code);
    }

    public void execute(String code, Instant scheduledAt, Mode mode) {
        BatchTask task = tasks.get(code);
        if (task == null || !jobs.enabled(code)) return;
        runs.exclusively(code, () -> {
            if (!jobs.enabled(code)) return;
            BatchTask.Plan plan = task.prepare(scheduledAt, mode).orElse(null);
            if (plan == null || plan.count() == 0 || !jobs.enabled(code)) return;
            long run = runs.start(code, plan.date(), plan.count());
            String status = "FAILED";
            try {
                log.info("배치 시작 code={} run={} count={}", code, run, plan.count());
                status = plan.execute().apply(run);
            } finally {
                runs.finish(run, status);
                log.info("배치 종료 code={} run={} status={}", code, run, status);
            }
        });
    }
}
