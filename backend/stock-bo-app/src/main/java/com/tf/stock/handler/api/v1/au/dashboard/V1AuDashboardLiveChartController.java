package com.tf.stock.handler.api.v1.au.dashboard;

import com.tf.stock.common.model.chart.LiveChartEvent.State;
import com.tf.stock.common.model.chart.LiveChartEvent;
import com.tf.stock.handler.api.v1.au.dashboard.docs.V1AuDashboardLiveChartApiDocs;
import com.tf.stock.handler.api.v1.au.dashboard.service.V1AuDashboardChartService;
import java.io.IOException;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.async.AsyncRequestNotUsableException;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/** 실시간 차트 요청을 처리한다. */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/dashboard")
public class V1AuDashboardLiveChartController implements V1AuDashboardLiveChartApiDocs {

    private final V1AuDashboardChartService chartService;
    private final Semaphore writers = new Semaphore(8);

    /** Streams live chart events to the authenticated browser through a single SSE response. */
    @Override
    @GetMapping(value = "/live-chart", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public ResponseEntity<SseEmitter> getLiveChart(@RequestParam final String symbol, @RequestParam(defaultValue = "0") final int minutes,
                                            @RequestParam(defaultValue = "0") final long since) {
        SseEmitter emitter = new SseEmitter(0L);
        if (!writers.tryAcquire()) {
            try {
                emitter.send(SseEmitter.event().name("status").data(new LiveChartEvent.Status(State.PAUSED), MediaType.APPLICATION_JSON));
                emitter.complete();
            } catch (IOException exception) {
                emitter.completeWithError(exception);
            }
            return streamResponse(emitter);
        }

        ArrayBlockingQueue<LiveChartEvent> events = new ArrayBlockingQueue<>(16);
        Runnable release;
        try {
            release = chartService.watchLiveChart(symbol, minutes, since, event -> {
                if (!events.offer(event)) {
                    events.clear();
                    events.offer(new LiveChartEvent.Status(State.PAUSED));
                }
            });
        } catch (RuntimeException exception) {
            writers.release();
            throw exception;
        }

        Thread writer = Thread.ofVirtual().unstarted(() -> write(emitter, events, release));
        emitter.onCompletion(writer::interrupt);
        emitter.onTimeout(writer::interrupt);
        emitter.onError(error -> writer.interrupt());
        writer.start();
        return streamResponse(emitter);
    }

    /** Keeps the HTTP stream unbuffered and out of shared caches. */
    private ResponseEntity<SseEmitter> streamResponse(SseEmitter emitter) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore().noTransform())
                .header("X-Accel-Buffering", "no").body(emitter);
    }

    /** A closed browser stream has no usable response to send an error to. */
    @ExceptionHandler(AsyncRequestNotUsableException.class)
    public void handleDisconnectedStream() {
    }

    /** Writes browser events off the shared upstream state thread and releases disconnected watches. */
    private void write(SseEmitter emitter, ArrayBlockingQueue<LiveChartEvent> events, Runnable release) {
        try {
            while (!Thread.currentThread().isInterrupted()) {
                LiveChartEvent event = events.poll(3, TimeUnit.SECONDS);
                if (event == null) {
                    emitter.send(SseEmitter.event().comment("keepalive"));
                    continue;
                }
                String name = switch (event) {
                    case LiveChartEvent.Status ignored -> "status";
                    case LiveChartEvent.Trade ignored -> "trade";
                    case LiveChartEvent.Snapshot ignored -> "snapshot";
                    case LiveChartEvent.MinuteSnapshot ignored -> "minute-snapshot";
                };
                emitter.send(SseEmitter.event().name(name).data(event, MediaType.APPLICATION_JSON));
                if (event instanceof LiveChartEvent.Status status && status.state().terminal()) {
                    break;
                }
            }
            emitter.complete();
        } catch (IOException | IllegalStateException exception) {
            // The servlet container completes an already disconnected response.
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        } finally {
            release.run();
            writers.release();
        }
    }
}
