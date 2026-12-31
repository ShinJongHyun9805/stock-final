package com.tf.stock.common.external.tossinvest;

import com.tf.stock.common.external.dashboard.DailyCandleLookupPort;
import com.tf.stock.common.external.dashboard.LiveChartFeedPort;
import com.tf.stock.common.model.chart.LiveChartEvent.State;
import com.tf.stock.common.model.chart.LiveChartEvent;
import jakarta.annotation.PreDestroy;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.net.http.WebSocketHandshakeException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Slf4j
@Component
public class TossInvestLiveChartClient implements LiveChartFeedPort {

    private static final long DECLARATION_INTERVAL_MS = 500;
    private static final long ACK_TIMEOUT_MS = 5_000;
    private static final long PING_INTERVAL_MS = 60_000;
    private static final long PONG_TIMEOUT_MS = 15_000;
    private static final long IDLE_CLOSE_MS = 3_000;
    private static final long SNAPSHOT_INTERVAL_MS = 60_000;
    private static final long SNAPSHOT_REQUEST_GAP_MS = 5_000;
    private static final long COOLDOWN_MS = 5 * 60_000;
    private static final int MAX_FRAME_CHARS = 65_536;
    private static final String NO_TOPIC = "";

    private final TossInvestAccessTokenProvider tokens;
    private final DailyCandleLookupPort candles;
    private final URI endpoint;
    private final boolean enabled;
    private final ObjectMapper json = new ObjectMapper();
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final ScheduledExecutorService state = Executors.newSingleThreadScheduledExecutor(
            Thread.ofPlatform().daemon().name("toss-live-chart").factory());
    private final ExecutorService io = Executors.newVirtualThreadPerTaskExecutor();
    private final Map<String, Long> rejectedTopics = new HashMap<>();

    // All mutable upstream state is owned by the single scheduled executor.
    private Watch active;
    private Connection connection;
    private long idleSince;
    private long connectAfter;
    private long authorizationRetryAfter;
    private long declareAfter;
    private long snapshotAfter;
    private long requestId;
    private int connectionFailures;
    private boolean snapshotRunning;

    public TossInvestLiveChartClient(
            TossInvestAccessTokenProvider tokens,
            DailyCandleLookupPort candles,
            @Value("${stock.toss-invest.websocket-url}") URI endpoint,
            @Value("${stock.toss-invest.realtime-enabled:true}") boolean enabled
    ) {
        this.tokens = tokens;
        this.candles = candles;
        this.endpoint = endpoint;
        this.enabled = enabled && tokens.isConfigured();
        if (this.enabled) {
            state.scheduleWithFixedDelay(this::tickSafely, 0, 250, TimeUnit.MILLISECONDS);
        }
    }

    /** Gives the newest view the exclusive upstream symbol and returns a release hook. */
    @Override
    public Runnable watch(String symbol, ZoneId exchangeZone, int minutes, long since, Consumer<LiveChartEvent> events) {
        if (!enabled) {
            events.accept(new LiveChartEvent.Status(State.DISABLED));
            return () -> {};
        }
        boolean domestic = exchangeZone.getId().equals("Asia/Seoul");
        String channel = domestic ? "trade:kr" : "trade:us";
        Watch watch = new Watch(symbol, exchangeZone, channel, channel + ":" + symbol, minutes, since, events);
        state.execute(() -> select(watch));
        return () -> dispatch(() -> {
            if (active == watch) releaseActive();
        });
    }

    /** Rejects cooled-down requests locally and supersedes the previous browser view. */
    private void select(Watch watch) {
        long now = System.currentTimeMillis();
        rejectedTopics.values().removeIf(until -> until <= now);
        if (now < authorizationRetryAfter) {
            watch.status(State.UNAVAILABLE);
            return;
        }
        if (rejectedTopics.containsKey(watch.topic)) {
            watch.status(State.REJECTED);
            return;
        }
        if (active != null) active.status(State.PAUSED);
        active = watch;
        idleSince = 0;
        watch.status(connectionFailures == 0 ? State.CONNECTING : State.RECONNECTING);
    }

    /** Starts the idle grace period without releasing any newer watch. */
    private void releaseActive() {
        active = null;
        idleSince = System.currentTimeMillis();
    }

    /** Keeps the scheduler alive and closes a failed upstream connection. */
    private void tickSafely() {
        try {
            tick(System.currentTimeMillis());
        } catch (RuntimeException exception) {
            if (connection != null) failed(connection, exception);
            else log.warn("Toss live chart state update failed: {}", exception.getClass().getSimpleName());
        }
    }

    /** Serializes declarations, PINGs, and snapshots with conservative upstream request limits. */
    private void tick(long now) {
        if (connection == null) {
            if (active != null && now >= connectAfter) connect();
            return;
        }
        Connection current = connection;
        if (current.socket == null) return;
        if (active == null && now - idleSince >= IDLE_CLOSE_MS) {
            close(current, true);
            return;
        }
        if (expired(current.ackDeadline, now) || expired(current.pongDeadline, now)) {
            failed(current, new IllegalStateException("Toss websocket response timed out"));
            return;
        }
        if (now - current.openedAt >= PING_INTERVAL_MS) connectionFailures = 0;
        if (now >= current.pingAfter && current.canSend()) {
            current.pingAfter = now + PING_INTERVAL_MS;
            current.pongDeadline = now + PONG_TIMEOUT_MS;
            send(current, "PING");
        }

        String desired = active == null ? NO_TOPIC : active.topic;
        if (current.ackDeadline == 0 && !desired.equals(current.confirmedTopic)
                && now >= declareAfter && current.canSend()) {
            declare(current, desired, now);
        }
        if (active != null && subscribed(current, active)) {
            active.status(State.LIVE);
            if (active.pendingTrade != null) {
                active.events.accept(active.pendingTrade);
                active.pendingTrade = null;
            }
            if (active.refreshNeeded && !snapshotRunning && now >= snapshotAfter && now >= active.refreshAfter) {
                refreshSnapshot(active, now);
            }
        }
    }

    /** Checks an armed response deadline. */
    private static boolean expired(long deadline, long now) {
        return deadline != 0 && now >= deadline;
    }

    /** Checks that the requested topic was confirmed by an upstream ACK. */
    private static boolean subscribed(Connection connection, Watch watch) {
        return connection.ackDeadline == 0 && watch.topic.equals(connection.confirmedTopic);
    }

    /** Opens a single authenticated JDK websocket without blocking the chart event loop. */
    private void connect() {
        Connection attempt = new Connection();
        connection = attempt;
        io.execute(() -> {
            try {
                String accessToken = tokens.getValidAccessToken();
                client.newWebSocketBuilder().connectTimeout(Duration.ofSeconds(5))
                        .header("Authorization", "Bearer " + accessToken)
                        .buildAsync(endpoint, attempt)
                        .whenComplete((socket, error) -> {
                            if (error != null) dispatch(() -> failed(attempt, error));
                        });
            } catch (RuntimeException exception) {
                dispatch(() -> failed(attempt, exception));
            }
        });
    }

    /** Sends a full replacement for the active symbol, or an empty array to unsubscribe. */
    private void declare(Connection current, String desired, long now) {
        current.sentTopic = desired;
        current.sentId = desired.isEmpty() ? null : Long.toString(++requestId);
        current.ackDeadline = now + ACK_TIMEOUT_MS;
        declareAfter = now + DECLARATION_INTERVAL_MS;
        if (desired.isEmpty()) {
            send(current, "[]");
        } else {
            send(current, json.writeValueAsString(List.of(
                    Map.of("type", active.channel, "codes", List.of(active.symbol)), Map.of("id", current.sentId))));
        }
    }

    /** Preserves JDK websocket write order and routes send failures through backoff. */
    private void send(Connection current, String text) {
        current.sent = current.socket.sendText(text, true);
        current.sent.whenComplete((socket, error) -> {
            if (error != null) dispatch(() -> failed(current, error));
        });
    }

    /** Routes JSON frames after verifying they belong to the current connection. */
    private void receive(Connection current, String text) {
        if (connection != current) return;
        try {
            JsonNode frame = json.readTree(text);
            switch (frame.path("type").asString()) {
                case "pong" -> current.pongDeadline = 0;
                case "subscriptions" -> acknowledge(current, frame);
                case "message" -> handleTrade(current, frame);
                case "error" -> handleErrorFrame(current, frame.path("error").path("code").asString());
                default -> { }
            }
        } catch (RuntimeException exception) {
            log.debug("Ignored invalid Toss websocket frame: {}", exception.getClass().getSimpleName());
        }
    }

    /** Confirms the echoed declaration and retires rejected symbols without retrying them. */
    private void acknowledge(Connection current, JsonNode frame) {
        if (current.ackDeadline == 0 || current.sentId != null && !current.sentId.equals(frame.path("id").asString())) {
            return;
        }
        current.ackDeadline = 0;
        current.rateLimitRejections = 0;
        current.confirmedTopic = NO_TOPIC;
        if (current.sentTopic.isEmpty()) return;
        for (JsonNode subscribed : frame.path("subscribed")) {
            if (current.sentTopic.equals(subscribed.asString())) {
                current.confirmedTopic = current.sentTopic;
                return;
            }
        }
        rejectedTopics.put(current.sentTopic, System.currentTimeMillis() + COOLDOWN_MS);
        if (active != null && active.topic.equals(current.sentTopic)) {
            active.status(State.REJECTED);
            releaseActive();
        }
    }

    /** Honors the documented declaration cooldown and reconnects on an upstream shutdown. */
    private void handleErrorFrame(Connection current, String code) {
        if ("rate-limit-exceeded".equals(code)) {
            current.ackDeadline = 0;
            long wait = ++current.rateLimitRejections >= 3 ? SNAPSHOT_INTERVAL_MS : 1_250;
            declareAfter = Math.max(declareAfter, System.currentTimeMillis() + wait);
        } else if ("server-shutdown".equals(code)) {
            failed(current, new IllegalStateException("Toss websocket is shutting down"));
        } else if (current.ackDeadline != 0) {
            current.ackDeadline = 0;
            if (!current.sentTopic.isEmpty()) {
                rejectedTopics.put(current.sentTopic, System.currentTimeMillis() + COOLDOWN_MS);
                if (active != null && active.topic.equals(current.sentTopic)) {
                    active.status(State.REJECTED);
                    releaseActive();
                }
            }
        }
    }

    /** Coalesces high-frequency trades and keeps the range of prices received in the current batch. */
    private void handleTrade(Connection current, JsonNode frame) {
        if (active == null || !subscribed(current, active) || !active.topic.equals(frame.path("topic").asString())) return;
        JsonNode data = frame.path("data");
        BigDecimal price = new BigDecimal(data.path("price").asString());
        Instant time = OffsetDateTime.parse(data.path("timestamp").asString()).toInstant();
        String currency = data.path("currency").asString();
        if (price.signum() <= 0 || currency.isBlank() || time.toEpochMilli() < active.lastTradeAt) return;

        LocalDate date = time.atZone(active.exchangeZone).toLocalDate();
        if (active.tradeDate != null && !active.tradeDate.equals(date)) active.refreshAfter = 0;
        active.tradeDate = date;
        active.lastTradeAt = time.toEpochMilli();
        if (active.minutes > 0) {
            long duration = active.minutes * 60_000L;
            long closeAt = active.lastTradeAt - active.lastTradeAt % duration + duration;
            active.refreshAfter = Math.min(active.refreshAfter, closeAt + 1000);
        }
        active.refreshNeeded = true;
        LiveChartEvent.Trade previous = active.pendingTrade;
        boolean sameBatch = previous != null && date.equals(previous.tradeDate()) && currency.equals(previous.currency())
                && previous.timestamp() / 60_000 == active.lastTradeAt / 60_000;
        if (previous != null && !sameBatch) active.events.accept(previous);
        active.pendingTrade = new LiveChartEvent.Trade(date, active.lastTradeAt, price,
                sameBatch ? previous.high().max(price) : price,
                sameBatch ? previous.low().min(price) : price, sameBatch ? previous.open() : price, currency);
    }

    /** Fetches a small authoritative OHLCV snapshot on activation, reconnect, or after active trading. */
    private void refreshSnapshot(Watch watch, long now) {
        snapshotRunning = true;
        snapshotAfter = now + SNAPSHOT_REQUEST_GAP_MS;
        watch.refreshNeeded = false;
        watch.refreshAfter = now + SNAPSHOT_INTERVAL_MS;
        long bucketMs = watch.minutes * 60_000L;
        int count = bucketMs == 0 || watch.lastSnapshotAt <= 0 ? 3 :
                (int) Math.clamp((now - watch.lastSnapshotAt) / bucketMs + 3, 3, 360);
        io.execute(() -> {
            try {
                LiveChartEvent snapshot;
                long coveredUntil = 0;
                boolean open = false;
                if (watch.minutes == 0) {
                    snapshot = new LiveChartEvent.Snapshot(candles.findDailyCandles(watch.symbol, null, 3), now);
                } else {
                    var recent = candles.findMinuteCandles(watch.symbol, watch.minutes, count);
                    snapshot = new LiveChartEvent.MinuteSnapshot(recent, now);
                    if (!recent.isEmpty()) coveredUntil = recent.getLast().coveredUntil().toEpochMilli();
                    open = !recent.isEmpty() && recent.getLast().timestamp().toEpochMilli() + bucketMs > now;
                }
                boolean needsClose = open;
                long snapshotCoverage = coveredUntil;
                dispatch(() -> {
                    snapshotRunning = false;
                    if (active == watch) {
                        watch.lastSnapshotAt = now;
                        watch.events.accept(snapshot);
                        if (watch.minutes > 0) {
                            watch.refreshNeeded |= needsClose || watch.lastTradeAt > 0 && watch.lastTradeAt >= snapshotCoverage;
                            watch.refreshAfter = Math.min(watch.refreshAfter, now - now % bucketMs + bucketMs + 1000);
                        }
                    }
                });
            } catch (RuntimeException exception) {
                dispatch(() -> {
                    snapshotRunning = false;
                    HttpFailure failure = httpFailure(exception);
                    long failedAt = System.currentTimeMillis();
                    if (failure.status == 429 || failure.status == 503) {
                        snapshotAfter = Math.max(snapshotAfter, retryAfter(failure.retryAfter, failedAt, SNAPSHOT_INTERVAL_MS));
                    } else if (failure.status == 401 || failure.status == 403) {
                        snapshotAfter = Math.max(snapshotAfter, failedAt + COOLDOWN_MS);
                    }
                    watch.refreshNeeded = true;
                    log.debug("Toss live daily snapshot request failed. HTTP status={}", failure.status);
                });
            }
        });
    }

    /** Closes the failed socket before retrying with jitter or suspending unauthorized requests. */
    private void failed(Connection current, Throwable error) {
        if (connection != current) return;
        close(current, false);
        long now = System.currentTimeMillis();
        HttpFailure failure = httpFailure(error);
        if (failure.status == 401 || failure.status == 403) {
            authorizationRetryAfter = now + COOLDOWN_MS;
            connectAfter = Math.max(connectAfter, authorizationRetryAfter);
            if (active != null) {
                active.status(State.UNAVAILABLE);
                releaseActive();
            }
        } else {
            connectionFailures = Math.min(connectionFailures + 1, 6);
            long delay = connectionFailures >= 6 ? COOLDOWN_MS : 1_000L << (connectionFailures - 1);
            if (failure.status == 429) delay = Math.max(delay, 30_000);
            connectAfter = Math.max(connectAfter, retryAfter(failure.retryAfter, now, delay)
                    + ThreadLocalRandom.current().nextLong(250, 751));
            if (active != null) {
                active.status(State.RECONNECTING);
                active.refreshNeeded = true;
                active.refreshAfter = 0;
                active.pendingTrade = null;
            }
        }
        log.debug("Toss websocket disconnected. HTTP status={}, cause={}", failure.status, error.getClass().getSimpleName());
    }

    /** Releases the old upstream socket, allowing a short close handshake when idle. */
    private void close(Connection current, boolean graceful) {
        connection = null;
        if (current.socket == null) return;
        if (!graceful) {
            current.socket.abort();
            return;
        }
        connectAfter = Math.max(connectAfter, System.currentTimeMillis() + 1_100);
        state.schedule(current.socket::abort, 1, TimeUnit.SECONDS);
        current.socket.sendClose(WebSocket.NORMAL_CLOSURE, "dashboard idle");
    }

    /** Finds upstream HTTP status and Retry-After without exposing provider bodies or credentials. */
    private static HttpFailure httpFailure(Throwable error) {
        for (Throwable cause = error; cause != null; cause = cause.getCause()) {
            if (cause instanceof WebSocketHandshakeException handshake) {
                return new HttpFailure(handshake.getResponse().statusCode(),
                        handshake.getResponse().headers().firstValue("Retry-After").orElse(null));
            }
            if (cause instanceof RestClientResponseException response) {
                var headers = response.getResponseHeaders();
                return new HttpFailure(response.getStatusCode().value(), headers == null ? null : headers.getFirst("Retry-After"));
            }
        }
        return new HttpFailure(0, null);
    }

    /** Applies the longer of the local cooldown and the provider's HTTP Retry-After. */
    private static long retryAfter(String header, long now, long fallback) {
        if (header == null) return now + fallback;
        try {
            return Math.max(now + fallback, Math.addExact(now, Math.multiplyExact(1_000, Long.parseLong(header))));
        } catch (NumberFormatException | ArithmeticException exception) {
            try {
                return Math.max(now + fallback, ZonedDateTime.parse(header, DateTimeFormatter.RFC_1123_DATE_TIME)
                        .toInstant().toEpochMilli());
            } catch (DateTimeParseException ignored) {
                return now + fallback;
            }
        }
    }

    /** Enqueues work from HTTP and websocket threads as long as the adapter is running. */
    private void dispatch(Runnable action) {
        if (!state.isShutdown()) {
            try {
                state.execute(action);
            } catch (java.util.concurrent.RejectedExecutionException ignored) {
                // Shutdown raced with the callback.
            }
        }
    }

    /** Terminates outstanding resources during application shutdown. */
    @PreDestroy
    void shutdown() {
        dispatch(() -> {
            if (active != null) active.status(State.DISABLED);
            if (connection != null) close(connection, false);
        });
        state.shutdown();
        io.shutdownNow();
        client.shutdownNow();
    }

    private record HttpFailure(int status, String retryAfter) {}

    private static final class Watch {
        private final String symbol;
        private final ZoneId exchangeZone;
        private final String channel;
        private final String topic;
        private final int minutes;
        private long lastSnapshotAt;
        private final Consumer<LiveChartEvent> events;
        private State lastStatus;
        private LocalDate tradeDate;
        private long lastTradeAt;
        private long refreshAfter;
        private boolean refreshNeeded = true;
        private LiveChartEvent.Trade pendingTrade;

        private Watch(String symbol, ZoneId exchangeZone, String channel, String topic, int minutes, long since, Consumer<LiveChartEvent> events) {
            this.symbol = symbol;
            this.exchangeZone = exchangeZone;
            this.channel = channel;
            this.topic = topic;
            this.minutes = minutes;
            this.lastSnapshotAt = since;
            this.events = events;
        }

        /** Emits only a change of subscription state. */
        private void status(State state) {
            if (lastStatus == state) return;
            lastStatus = state;
            events.accept(new LiveChartEvent.Status(state));
        }
    }

    private final class Connection implements WebSocket.Listener {
        private final StringBuilder fragments = new StringBuilder();
        private WebSocket socket;
        private CompletableFuture<WebSocket> sent;
        private String confirmedTopic = NO_TOPIC;
        private String sentTopic = NO_TOPIC;
        private String sentId;
        private long openedAt;
        private long pingAfter;
        private long pongDeadline;
        private long ackDeadline;
        private int rateLimitRejections;

        /** Checks whether the previous text send completed on this socket. */
        private boolean canSend() {
            return sent == null || sent.isDone();
        }

        /** Starts listening and schedules the first keepalive for the opened socket. */
        @Override
        public void onOpen(WebSocket webSocket) {
            if (state.isShutdown()) {
                webSocket.abort();
                return;
            }
            dispatch(() -> {
                if (connection != this) {
                    webSocket.abort();
                    return;
                }
                socket = webSocket;
                openedAt = System.currentTimeMillis();
                pingAfter = openedAt + PING_INTERVAL_MS;
                webSocket.request(1);
            });
        }

        /** Limits frame size and waits for the state loop before requesting another complete frame. */
        @Override
        public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
            if (fragments.length() + data.length() > MAX_FRAME_CHARS) {
                dispatch(() -> failed(this, new IllegalStateException("Toss websocket frame too large")));
            } else {
                fragments.append(data);
                if (last) {
                    String frame = fragments.toString();
                    fragments.setLength(0);
                    dispatch(() -> {
                        receive(this, frame);
                        if (connection == this) webSocket.request(1);
                    });
                } else {
                    webSocket.request(1);
                }
            }
            return CompletableFuture.completedFuture(null);
        }

        /** Treats an unexpected server close like a reconnectable failure. */
        @Override
        public CompletionStage<?> onClose(WebSocket webSocket, int statusCode, String reason) {
            dispatch(() -> failed(this, new IllegalStateException("Toss websocket closed " + statusCode)));
            return CompletableFuture.completedFuture(null);
        }

        /** Serializes network errors with normal connection changes. */
        @Override
        public void onError(WebSocket webSocket, Throwable error) {
            dispatch(() -> failed(this, error instanceof CompletionException ? error.getCause() : error));
        }
    }
}
