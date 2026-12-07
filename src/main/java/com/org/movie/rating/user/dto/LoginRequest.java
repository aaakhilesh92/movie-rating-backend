package com.org.movie.rating.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank @Pattern(regexp = "(?i)[a-z0-9._-]{3,30}") String username,
        @NotBlank @Size(max = 72) String password) {
}
