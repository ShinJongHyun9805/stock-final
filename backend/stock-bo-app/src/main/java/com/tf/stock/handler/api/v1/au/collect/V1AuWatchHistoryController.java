package com.tf.stock.handler.api.v1.au.collect;

import com.tf.stock.handler.api.v1.au.collect.service.WatchHistoryService;
import io.swagger.v3.oas.annotations.Operation;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class V1AuWatchHistoryController {
    private final WatchHistoryService history;

    public record HistoryRequest(String ticker) {}

    @Operation(summary = "대표주 한 종목의 최근 2년 일봉 수집")
    @PostMapping("/api/v1/au/batch/watch-daily/history")
    public ResponseEntity<Void> history(@RequestBody HistoryRequest request) {
        String ticker = request.ticker() == null ? "" : request.ticker().strip().toUpperCase(Locale.ROOT);
        if (!ticker.matches("[A-Z][A-Z0-9.-]{0,19}")) return ResponseEntity.badRequest().build();
        return history.start(ticker) ? ResponseEntity.accepted().build() : ResponseEntity.status(409).build();
    }
}
