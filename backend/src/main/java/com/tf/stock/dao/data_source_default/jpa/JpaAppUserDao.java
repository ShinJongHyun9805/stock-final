package com.tf.stock.dao.data_source_default.jpa;

import com.tf.stock.dao.data_source_default.AppUserDao;
import com.tf.stock.dao.data_source_default.jpa.repository.AppUserJpaRepository;
import com.tf.stock.dao.data_source_default.model.entity.auth.AppUser;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class JpaAppUserDao implements AppUserDao {

    private final AppUserJpaRepository appUserJpaRepository;

    @Override
    public Optional<AppUser> findByUsername(String username) {
        return appUserJpaRepository.findByUsername(username);
    }

    @Override
    public boolean existsByUsername(String username) {
        return appUserJpaRepository.existsByUsername(username);
    }

    @Override
    public AppUser save(AppUser appUser) {
        return appUserJpaRepository.save(appUser);
    }
}
