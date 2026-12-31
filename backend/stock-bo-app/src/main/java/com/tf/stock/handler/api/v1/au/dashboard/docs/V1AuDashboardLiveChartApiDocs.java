package com.tf.stock.handler.api.v1.au.dashboard.docs;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/** 실시간 차트 API 계약. */
@Tag(name = "실시간 차트")
public interface V1AuDashboardLiveChartApiDocs {

    @Operation(operationId = "getDashboardLiveChart", summary = "선택한 종목의 실시간 차트 이벤트를 SSE로 구독한다.")
    @ApiResponse(responseCode = "200", description = "차트 이벤트 스트림",
            content = @Content(mediaType = "text/event-stream", schema = @Schema(type = "string")))
    ResponseEntity<SseEmitter> getLiveChart(String symbol, int minutes, long since);
}
