package com.org.movie.rating.movie.repository;

import com.org.movie.rating.movie.entity.MovieRating;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MovieRatingRepository extends JpaRepository<MovieRating, Long> {
    List<MovieRating> findAllByMovieIdOrderByCreatedAtDesc(Long movieId);

    Optional<MovieRating> findByIdAndUserId(Long id, Long userId);

    boolean existsByMovieIdAndUserId(Long movieId, Long userId);
}
