package com.org.movie.rating.user.exception;

public class UsernameAlreadyRegisteredException extends RuntimeException {

    public UsernameAlreadyRegisteredException() {
        super("An account with this username already exists");
    }
}
