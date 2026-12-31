package com.tf.stock.common.manager.collect;

import java.time.Duration;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/** API 앱과 배치 앱의 과거 시세 요청을 하나씩 처리한다. */
@Component
public class HistoryPacer {
    private final JdbcTemplate db;

    public HistoryPacer(JdbcTemplate db) {
        this.db = db;
    }

    public <T> T request(Supplier<T> fetch) throws InterruptedException {
        return request(Duration.ofSeconds(5), fetch);
    }

    public <T> T request(Duration delay, Supplier<T> fetch) throws InterruptedException {
        if (delay.compareTo(Duration.ofSeconds(5)) < 0) throw new IllegalArgumentException("최소 대기 시간은 5초입니다.");
        try {
            return db.execute((ConnectionCallback<T>) connection -> {
                try (var statement = connection.createStatement()) {
                    statement.execute("select pg_advisory_lock(73493, 5)");
                    try {
                        if (Thread.currentThread().isInterrupted()) throw new InterruptedWait();
                        try {
                            return fetch.get();
                        } finally {
                            // 오류 응답에도 대기하고 다른 프로세스가 다음 호출을 시작하기 전에 잠금을 해제한다.
                            afterResponse(delay);
                        }
                    } finally {
                        statement.execute("select pg_advisory_unlock(73493, 5)");
                    }
                }
            });
        } catch (InterruptedWait stop) {
            throw new InterruptedException();
        }
    }

    private static void afterResponse(Duration delay) {
        long until = System.nanoTime() + delay.toNanos();
        boolean interrupted = false;
        long left;
        while ((left = until - System.nanoTime()) > 0) {
            try {
                TimeUnit.NANOSECONDS.sleep(left);
            } catch (InterruptedException stop) {
                interrupted = true;
            }
        }
        if (interrupted) Thread.currentThread().interrupt();
    }

    private static class InterruptedWait extends RuntimeException {}
}
