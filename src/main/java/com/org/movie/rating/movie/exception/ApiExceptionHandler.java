package com.org.movie.rating.movie.exception;

import com.org.movie.rating.user.exception.EmailAlreadyRegisteredException;
import com.org.movie.rating.user.exception.UsernameAlreadyRegisteredException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger logger = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(MovieNotFoundException.class)
    public ResponseEntity<ApiError> handleMovieNotFound(MovieNotFoundException exception) {
        logger.warn("Movie request failed: {}", exception.getMessage());
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ApiError(exception.getMessage(), Map.of()));
    }

    @ExceptionHandler(RatingNotFoundException.class)
    public ResponseEntity<ApiError> handleRatingNotFound(RatingNotFoundException exception) {
        logger.warn("Rating request failed: {}", exception.getMessage());
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ApiError(exception.getMessage(), Map.of()));
    }

    @ExceptionHandler({DuplicateRatingException.class, EmailAlreadyRegisteredException.class,
            UsernameAlreadyRegisteredException.class, DataIntegrityViolationException.class})
    public ResponseEntity<ApiError> handleConflict(RuntimeException exception) {
        String message = exception instanceof DataIntegrityViolationException
                ? "The request conflicts with an existing record"
                : exception.getMessage();
        logger.warn("Request conflict: {}", message);
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new ApiError(message, Map.of()));
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ApiError> handleBadCredentials() {
        logger.warn("Authentication failed: invalid username or password");
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(new ApiError("Invalid username or password", Map.of()));
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ApiError> handleResponseStatus(ResponseStatusException exception) {
        logger.warn("Request failed with status {}: {}", exception.getStatusCode().value(), exception.getReason());
        return ResponseEntity.status(exception.getStatusCode())
                .body(new ApiError(exception.getReason(), Map.of()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException exception) {
        Map<String, String> errors = new LinkedHashMap<>();
        exception.getBindingResult().getFieldErrors()
                .forEach(error -> errors.putIfAbsent(error.getField(), error.getDefaultMessage()));
        logger.warn("Request validation failed for fields: {}", errors.keySet());
        return ResponseEntity.badRequest().body(new ApiError("Request validation failed", errors));
    }

    public record ApiError(String message, Map<String, String> errors) {
    }
}
