package com.org.movie.rating.movie.dto;

import java.util.List;

public record RatingSummaryResponse(
        double averageRating,
        long ratingCount,
        Integer currentUserRating,
        List<RatingResponse> ratings) {
}
