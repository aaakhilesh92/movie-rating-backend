package com.org.movie.rating.movie.dto;

import com.org.movie.rating.movie.entity.Movie;

public record MovieResponse(Long id, String title, String description, Integer releaseYear, String genre) {

    public static MovieResponse from(Movie movie) {
        return new MovieResponse(movie.getId(), movie.getTitle(), movie.getDescription(), movie.getReleaseYear(),
                movie.getGenre());
    }
}
