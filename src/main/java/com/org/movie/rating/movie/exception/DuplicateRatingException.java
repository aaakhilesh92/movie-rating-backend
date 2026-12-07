package com.org.movie.rating.movie.exception;

public class DuplicateRatingException extends RuntimeException {

    public DuplicateRatingException() {
        super("You have already rated this movie");
    }
}
