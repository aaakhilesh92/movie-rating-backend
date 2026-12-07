package com.org.movie.rating.movie.controller;

import com.org.movie.rating.movie.dto.RatingRequest;
import com.org.movie.rating.movie.dto.RatingResponse;
import com.org.movie.rating.movie.dto.RatingSummaryResponse;
import com.org.movie.rating.movie.service.MovieRatingService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
public class MovieRatingController {

    private static final Logger logger = LoggerFactory.getLogger(MovieRatingController.class);

    private final MovieRatingService ratingService;

    public MovieRatingController(MovieRatingService ratingService) {
        this.ratingService = ratingService;
    }

    @GetMapping("/api/movies/{movieId}/ratings")
    public RatingSummaryResponse findForMovie(
            @PathVariable Long movieId,
            @AuthenticationPrincipal Jwt jwt) {
        logger.info("Fetching ratings for movie id={}", movieId);
        return ratingService.findForMovie(movieId, currentUserId(jwt));
    }

    @PostMapping("/api/movies/{movieId}/ratings")
    public ResponseEntity<RatingResponse> create(
            @PathVariable Long movieId,
            @Valid @RequestBody RatingRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        RatingResponse created = ratingService.create(movieId, currentUserId(jwt), request);
        logger.info("Created rating id={} for movie id={}", created.id(), movieId);
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/ratings/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping("/api/ratings/{id}")
    public RatingResponse findById(@PathVariable Long id) {
        logger.info("Fetching rating id={}", id);
        return ratingService.findById(id);
    }

    @PutMapping("/api/ratings/{id}")
    public RatingResponse update(
            @PathVariable Long id,
            @Valid @RequestBody RatingRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        logger.info("Updating rating id={}", id);
        return ratingService.update(id, currentUserId(jwt), request);
    }

    @DeleteMapping("/api/ratings/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        ratingService.delete(id, currentUserId(jwt));
        logger.info("Deleted rating id={}", id);
        return ResponseEntity.noContent().build();
    }

    private Long currentUserId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}
