package com.org.movie.rating.user.dto;

public record AuthResponse(String accessToken, String tokenType, long expiresIn, UserResponse user) {
}
