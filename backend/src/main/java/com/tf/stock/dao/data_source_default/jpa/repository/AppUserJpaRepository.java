package com.tf.stock.dao.data_source_default.jpa.repository;

import com.tf.stock.dao.data_source_default.model.entity.auth.AppUser;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AppUserJpaRepository extends JpaRepository<AppUser, Long> {

    Optional<AppUser> findByUsername(String username);

    boolean existsByUsername(String username);
}
