package com.org.movie.rating.movie.controller;

import com.org.movie.rating.movie.dto.MovieRequest;
import com.org.movie.rating.movie.dto.MovieResponse;
import com.org.movie.rating.movie.service.MovieService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/movies")
public class MovieController {

    private static final Logger logger = LoggerFactory.getLogger(MovieController.class);

    private final MovieService movieService;

    public MovieController(MovieService movieService) {
        this.movieService = movieService;
    }

    @GetMapping
    public List<MovieResponse> findAll() {
        List<MovieResponse> movies = movieService.findAll();
        logger.info("Listed {} movies", movies.size());
        return movies;
    }

    @GetMapping("/{id}")
    public MovieResponse findById(@PathVariable Long id) {
        logger.info("Fetching movie id={}", id);
        return movieService.findById(id);
    }

    @PostMapping
    public ResponseEntity<MovieResponse> create(@Valid @RequestBody MovieRequest request) {
        MovieResponse createdMovie = movieService.create(request);
        logger.info("Created movie id={}", createdMovie.id());
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(createdMovie.id())
                .toUri();
        return ResponseEntity.created(location).body(createdMovie);
    }

    @PutMapping("/{id}")
    public MovieResponse update(@PathVariable Long id, @Valid @RequestBody MovieRequest request) {
        logger.info("Updating movie id={}", id);
        return movieService.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        movieService.delete(id);
        logger.info("Deleted movie id={}", id);
        return ResponseEntity.noContent().build();
    }
}
