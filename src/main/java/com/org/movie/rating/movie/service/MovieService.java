package com.org.movie.rating.movie.service;

import com.org.movie.rating.movie.dto.MovieRequest;
import com.org.movie.rating.movie.dto.MovieResponse;
import com.org.movie.rating.movie.entity.Movie;
import com.org.movie.rating.movie.exception.MovieNotFoundException;
import com.org.movie.rating.movie.repository.MovieRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class MovieService {

    private final MovieRepository movieRepository;

    public MovieService(MovieRepository movieRepository) {
        this.movieRepository = movieRepository;
    }

    @Transactional(readOnly = true)
    public List<MovieResponse> findAll() {
        return movieRepository.findAll(Sort.by(Sort.Direction.ASC, "title")).stream()
                .map(MovieResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public MovieResponse findById(Long id) {
        return MovieResponse.from(getMovie(id));
    }

    public MovieResponse create(MovieRequest request) {
        Movie movie = new Movie(request.title(), request.description(), request.releaseYear(), request.genre());
        return MovieResponse.from(movieRepository.save(movie));
    }

    public MovieResponse update(Long id, MovieRequest request) {
        Movie movie = getMovie(id);
        movie.update(request.title(), request.description(), request.releaseYear(), request.genre());
        return MovieResponse.from(movieRepository.save(movie));
    }

    public void delete(Long id) {
        movieRepository.delete(getMovie(id));
    }

    private Movie getMovie(Long id) {
        return movieRepository.findById(id).orElseThrow(() -> new MovieNotFoundException(id));
    }
}
