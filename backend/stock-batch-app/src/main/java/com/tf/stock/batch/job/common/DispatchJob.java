package com.tf.stock.batch.job.common;

import com.tf.stock.batch.job.common.abstracts.BatchTask.Mode;
import com.tf.stock.batch.service.BatchJobExecutor;
import org.quartz.DisallowConcurrentExecution;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.springframework.beans.factory.annotation.Autowired;

@DisallowConcurrentExecution
public class DispatchJob implements Job {
    @Autowired
    private BatchJobExecutor executor;

    @Override
    public void execute(JobExecutionContext context) {
        executor.execute(context.getJobDetail().getKey().getName(),
                context.getScheduledFireTime().toInstant(), Mode.valueOf(context.getMergedJobDataMap().getString("mode")));
    }
}
