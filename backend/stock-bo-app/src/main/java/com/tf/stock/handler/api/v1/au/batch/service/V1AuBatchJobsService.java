package com.tf.stock.handler.api.v1.au.batch.service;

import com.tf.stock.dao.data_source_default.BatchJobDao;
import com.tf.stock.handler.api.v1.au.batch.dto.BatchJobResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class V1AuBatchJobsService {
    private final BatchJobDao jobs;

    public BatchJobResponse getJob(String code) {
        return BatchJobResponse.from(jobs.get(code));
    }

    public BatchJobResponse update(String code, String useYn) {
        return BatchJobResponse.from(jobs.setUseYn(code, useYn));
    }
}
