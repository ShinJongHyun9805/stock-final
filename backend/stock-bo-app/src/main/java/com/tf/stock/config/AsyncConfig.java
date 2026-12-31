package com.tf.stock.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

@EnableAsync
@Configuration
public class AsyncConfig {

    /**
     * ETF 일별 가격 수집 작업을 요청 스레드 밖에서 실행하는 전용 executor.
     */
    @Bean(name = "etfPriceCollectionExecutor")
    public ThreadPoolTaskExecutor etfPriceCollectionExecutor(
            @Value("${stock.collect.etf-price.concurrency}") int concurrency
    ) {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(concurrency);
        executor.setMaxPoolSize(concurrency);
        executor.setQueueCapacity(100);
        executor.setThreadNamePrefix("etf-price-collect-");
        executor.initialize();
        return executor;
    }
}
