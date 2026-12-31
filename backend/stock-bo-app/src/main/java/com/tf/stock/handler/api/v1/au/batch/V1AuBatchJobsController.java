package com.tf.stock.handler.api.v1.au.batch;

import com.tf.stock.handler.api.v1.au.batch.docs.V1AuBatchJobsApiDocs;
import com.tf.stock.handler.api.v1.au.batch.dto.BatchJobRequest;
import com.tf.stock.handler.api.v1.au.batch.dto.BatchJobResponse;
import com.tf.stock.handler.api.v1.au.batch.service.V1AuBatchJobsService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/batch-jobs/{jobCode}")
public class V1AuBatchJobsController implements V1AuBatchJobsApiDocs {
    private final V1AuBatchJobsService service;

    @Override
    @GetMapping
    public BatchJobResponse getJob(@PathVariable String jobCode) {
        return service.getJob(jobCode);
    }

    @Override
    @PatchMapping("/use-yn")
    public BatchJobResponse update(@PathVariable String jobCode, @Valid @RequestBody BatchJobRequest request) {
        return service.update(jobCode, request.useYn());
    }
}
