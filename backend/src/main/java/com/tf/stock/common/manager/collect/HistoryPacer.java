package com.tf.stock.common.manager.collect;

import java.util.concurrent.TimeUnit;
import org.springframework.stereotype.Component;

/** 직전 응답부터 다음 요청까지의 간격은 ETF와 실행이 바뀌어도 유지한다. */
@Component
public class HistoryPacer {
    private volatile Long lastResponse;

    public void awaitNext() throws InterruptedException {
        Long last = lastResponse;
        if (last == null) return;
        long remaining = TimeUnit.SECONDS.toNanos(5) - (System.nanoTime() - last);
        if (remaining > 0) TimeUnit.NANOSECONDS.sleep(remaining);
    }

    public void afterResponse() {
        lastResponse = System.nanoTime();
    }
}
