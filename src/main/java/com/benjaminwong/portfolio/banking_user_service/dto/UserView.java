package com.benjaminwong.portfolio.banking_user_service.dto;

import com.benjaminwong.portfolio.entity.UserEntity;

public record UserView(Long id, String name, String email) {
    public static UserView from(UserEntity user) {
        return new UserView(user.id(), user.username(), user.email());
    }
}
