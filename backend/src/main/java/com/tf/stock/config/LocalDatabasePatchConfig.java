package com.tf.stock.config;

import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;

@Configuration
@Profile("local")
public class LocalDatabasePatchConfig {

    @Bean
    public ApplicationRunner localEtfProviderPatch(JdbcTemplate jdbcTemplate) {
        return args -> {
            jdbcTemplate.execute("""
                    update etf
                    set
                        provider = 'TOSSINVEST',
                        provider_symbol = ticker,
                        updated_at = now()
                    where provider <> 'TOSSINVEST'
                       or provider_symbol <> ticker
                    """);
        };
    }
}
