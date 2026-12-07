package com.org.movie.rating.movie.dto;

import jakarta.validation.constraints.*;

public record MovieRequest(
        @NotBlank @Size(max = 200) String title,
        @Size(max = 2000) String description,
        @NotNull @Min(1888) @Max(9999) Integer releaseYear,
        @NotBlank @Size(max = 100) String genre) {
}
