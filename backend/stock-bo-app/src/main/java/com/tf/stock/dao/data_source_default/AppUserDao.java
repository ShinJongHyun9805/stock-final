package com.tf.stock.dao.data_source_default;

import com.tf.stock.dao.data_source_default.model.entity.auth.AppUser;
import java.util.Optional;

public interface AppUserDao {

    Optional<AppUser> findByUsername(String username);

    boolean existsByUsername(String username);

    AppUser save(AppUser appUser);
}
