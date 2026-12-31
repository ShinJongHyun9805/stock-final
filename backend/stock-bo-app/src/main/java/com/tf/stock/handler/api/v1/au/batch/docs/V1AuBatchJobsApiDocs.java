package com.tf.stock.handler.api.v1.au.batch.docs;

import com.tf.stock.handler.api.v1.au.batch.dto.BatchJobRequest;
import com.tf.stock.handler.api.v1.au.batch.dto.BatchJobResponse;
import io.swagger.v3.oas.annotations.Operation;

public interface V1AuBatchJobsApiDocs {
    @Operation(operationId="getBatchJob", summary="관리자 전용 예약 잡 설정 조회")
    BatchJobResponse getJob(String jobCode);

    @Operation(operationId="patchBatchJobUseYn", summary="다음 예약부터 허용하거나 다음 종목 요청 전 중단")
    BatchJobResponse update(String jobCode, BatchJobRequest request);
}
