package com.tf.stock.handler.api.v1.au.batch.dto;

import com.tf.stock.dao.data_source_default.BatchJobDao.Job;

public record BatchJobResponse(String jobCode, String jobName, String cronExpression, String timezone, String useYn) {
    public static BatchJobResponse from(Job job) {
        return new BatchJobResponse(job.jobCode(), job.jobName(), job.cronExpression(), job.timezone(), job.useYn());
    }
}
