package com.tf.stock.batch.handler.api.v1.au.batch;

import com.tf.stock.batch.manager.BatchManager;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.quartz.SchedulerException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
public class BatchControlController {
    private final BatchManager manager;
    private final String token;

    public BatchControlController(BatchManager manager, @Value("${stock.batch.control-token:}") String token) {
        this.manager = manager;
        this.token = token;
    }

    public record Request(String batchHandleTask, String batchName) {}

    private boolean authorized(String authorization) {
        return !token.isBlank() && MessageDigest.isEqual(("Bearer " + token).getBytes(StandardCharsets.UTF_8),
                authorization.getBytes(StandardCharsets.UTF_8));
    }

    /** 내부 제어 전용. 인증 설정을 생략하면 모든 요청을 거절한다. */
    @PostMapping("/api/v1/au/batch/handle")
    public ResponseEntity<Void> handle(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, defaultValue = "") String authorization,
            @RequestBody Request request) throws SchedulerException {
        if (!authorized(authorization)) return ResponseEntity.status(403).build();
        if ("reset".equals(request.batchHandleTask())) {
            manager.reloadSchedules();
            return ResponseEntity.ok().build();
        }
        if (!"run".equals(request.batchHandleTask()) || request.batchName() == null
                || request.batchName().isBlank()) return ResponseEntity.badRequest().build();

        return manager.requestRun(request.batchName()) ? ResponseEntity.accepted().build() : ResponseEntity.notFound().build();
    }
}
