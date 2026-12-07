package com.org.movie.rating.user.dto;

import com.org.movie.rating.user.entity.AppUser;
import com.org.movie.rating.user.entity.UserRole;

public record UserResponse(String username, String firstName, String lastName, String email, UserRole role) {

    public static UserResponse from(AppUser user) {
        return new UserResponse(
                user.getUsername(), user.getFirstName(), user.getLastName(), user.getEmail(), user.getRole());
    }
}
