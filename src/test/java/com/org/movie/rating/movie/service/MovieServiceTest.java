package com.org.movie.rating.movie.service;

import com.org.movie.rating.movie.dto.MovieRequest;
import com.org.movie.rating.movie.entity.Movie;
import com.org.movie.rating.movie.exception.MovieNotFoundException;
import com.org.movie.rating.movie.repository.MovieRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MovieServiceTest {

    @Mock
    private MovieRepository movieRepository;

    private MovieService movieService;

    @BeforeEach
    void setUp() {
        movieService = new MovieService(movieRepository);
    }

    @Test
    void findAllReturnsMoviesSortedByTitle() {
        Movie movie = new Movie("Example", "Description", 2024, "Drama");
        when(movieRepository.findAll(any(org.springframework.data.domain.Sort.class))).thenReturn(List.of(movie));

        var movies = movieService.findAll();

        assertThat(movies).hasSize(1);
        assertThat(movies.getFirst().title()).isEqualTo("Example");
    }

    @Test
    void findByIdReturnsMovieWhenItExists() {
        Movie movie = new Movie("Example", "Description", 2024, "Drama");
        when(movieRepository.findById(1L)).thenReturn(Optional.of(movie));

        var result = movieService.findById(1L);

        assertThat(result.title()).isEqualTo("Example");
    }

    @Test
    void findByIdThrowsWhenMovieDoesNotExist() {
        when(movieRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> movieService.findById(1L))
                .isInstanceOf(MovieNotFoundException.class)
                .hasMessage("Movie with id 1 was not found");
    }

    @Test
    void createPersistsAndReturnsMovie() {
        MovieRequest request = new MovieRequest("Example", "Description", 2024, "Drama");
        when(movieRepository.save(any(Movie.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var result = movieService.create(request);

        assertThat(result.title()).isEqualTo("Example");
        assertThat(result.releaseYear()).isEqualTo(2024);
    }

    @Test
    void updateChangesExistingMovie() {
        Movie movie = new Movie("Old title", "Old description", 2000, "Comedy");
        when(movieRepository.findById(1L)).thenReturn(Optional.of(movie));
        when(movieRepository.save(movie)).thenReturn(movie);

        var result = movieService.update(1L, new MovieRequest("New title", "New description", 2024, "Drama"));

        assertThat(result.title()).isEqualTo("New title");
        assertThat(result.description()).isEqualTo("New description");
        assertThat(result.releaseYear()).isEqualTo(2024);
        assertThat(result.genre()).isEqualTo("Drama");
    }

    @Test
    void deleteRemovesExistingMovie() {
        Movie movie = new Movie("Example", "Description", 2024, "Drama");
        when(movieRepository.findById(1L)).thenReturn(Optional.of(movie));

        movieService.delete(1L);

        verify(movieRepository).delete(movie);
    }
}
