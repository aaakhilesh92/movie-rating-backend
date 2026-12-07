package com.org.movie.rating.user.dto;

import com.org.movie.rating.user.entity.AppUser;

public record UserResponse(Long id, String email) {

    public static UserResponse from(AppUser user) {
        return new UserResponse(user.getId(), user.getEmail());
    }
}
