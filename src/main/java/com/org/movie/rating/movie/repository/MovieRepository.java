package com.org.movie.rating.movie.repository;

import com.org.movie.rating.movie.entity.Movie;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MovieRepository extends JpaRepository<Movie, Long> {
}
