package com.tf.stock.common.model.auth;

import com.tf.stock.dao.data_source_default.model.entity.auth.AppUser;

public record ResAuthUser(
        Long id,
        String username,
        String displayName,
        String role
) {
    public static ResAuthUser from(AppUser appUser) {
        return new ResAuthUser(
                appUser.getId(),
                appUser.getUsername(),
                appUser.getDisplayName(),
                appUser.getRole().name()
        );
    }
}
