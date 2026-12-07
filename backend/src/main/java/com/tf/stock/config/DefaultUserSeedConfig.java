package com.tf.stock.config;

import com.tf.stock.dao.data_source_default.AppUserDao;
import com.tf.stock.dao.data_source_default.model.entity.auth.AppUser;
import com.tf.stock.dao.data_source_default.model.entity.auth.UserRole;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
@Profile("local")
@RequiredArgsConstructor
public class DefaultUserSeedConfig {

    private final AppUserDao appUserDao;
    private final PasswordEncoder passwordEncoder;

    @Bean
    public ApplicationRunner defaultUserSeeder(
            @Value("${STOCK_SEED_ADMIN_PASSWORD:}") String adminPassword,
            @Value("${STOCK_SEED_USER_PASSWORD:}") String userPassword
    ) {
        return args -> {
            seedUser("admin", adminPassword, "관리자", UserRole.ADMIN);
            seedUser("user", userPassword, "일반 사용자", UserRole.USER);
        };
    }

    private void seedUser(String username, String rawPassword, String displayName, UserRole role) {
        if (rawPassword.isBlank() || appUserDao.existsByUsername(username)) {
            return;
        }

        appUserDao.save(AppUser.builder()
                .username(username)
                .password(passwordEncoder.encode(rawPassword))
                .displayName(displayName)
                .role(role)
                .build());
    }
}
