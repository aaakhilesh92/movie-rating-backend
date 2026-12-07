package com.org.movie.rating.movie.dto;

import com.org.movie.rating.movie.entity.MovieRating;

import java.time.Instant;

public record RatingResponse(Long id, Long movieId, Integer stars, Instant createdAt, Instant updatedAt) {

    public static RatingResponse from(MovieRating rating) {
        return new RatingResponse(rating.getId(), rating.getMovie().getId(), rating.getStars(),
                rating.getCreatedAt(), rating.getUpdatedAt());
    }
}
