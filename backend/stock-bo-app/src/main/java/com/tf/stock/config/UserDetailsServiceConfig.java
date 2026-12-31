package com.tf.stock.config;

import com.tf.stock.dao.data_source_default.AppUserDao;
import com.tf.stock.dao.data_source_default.model.entity.auth.AppUser;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

@Configuration
@RequiredArgsConstructor
public class UserDetailsServiceConfig {

    private final AppUserDao appUserDao;

    @Bean
    public UserDetailsService userDetailsService() {
        return username -> appUserDao.findByUsername(normalizeUsername(username))
                .filter(AppUser::isActive)
                .map(user -> User.withUsername(user.getUsername())
                        .password(user.getPassword())
                        .roles(user.getRole().name())
                        .build())
                .orElseThrow(() -> new UsernameNotFoundException("사용자를 찾을 수 없습니다."));
    }

    private String normalizeUsername(String username) {
        return username == null ? null : username.trim().toLowerCase();
    }
}
