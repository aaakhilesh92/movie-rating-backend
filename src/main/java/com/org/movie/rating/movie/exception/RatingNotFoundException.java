package com.org.movie.rating.movie.exception;

public class RatingNotFoundException extends RuntimeException {

    public RatingNotFoundException(Long id) {
        super("Rating with id " + id + " was not found");
    }
}
