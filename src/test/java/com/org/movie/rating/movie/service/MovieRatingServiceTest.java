package com.org.movie.rating.movie.service;

import com.org.movie.rating.movie.dto.RatingRequest;
import com.org.movie.rating.movie.entity.Movie;
import com.org.movie.rating.movie.exception.DuplicateRatingException;
import com.org.movie.rating.movie.exception.MovieNotFoundException;
import com.org.movie.rating.movie.repository.MovieRatingRepository;
import com.org.movie.rating.movie.repository.MovieRepository;
import com.org.movie.rating.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MovieRatingServiceTest {

    @Mock
    private MovieRatingRepository ratingRepository;

    @Mock
    private MovieRepository movieRepository;

    @Mock
    private UserRepository userRepository;

    private MovieRatingService ratingService;

    @BeforeEach
    void setUp() {
        ratingService = new MovieRatingService(ratingRepository, movieRepository, userRepository);
    }

    @Test
    void createRejectsASecondRatingFromTheSameUser() {
        when(movieRepository.findById(1L))
                .thenReturn(Optional.of(new Movie("Example", "Description", 2024, "Drama")));
        when(ratingRepository.existsByMovieIdAndUserId(1L, 7L)).thenReturn(true);

        assertThatThrownBy(() -> ratingService.create(1L, 7L, new RatingRequest(4)))
                .isInstanceOf(DuplicateRatingException.class);

        verifyNoInteractions(userRepository);
    }

    @Test
    void createRejectsRatingsForUnknownMovies() {
        when(movieRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> ratingService.create(1L, 7L, new RatingRequest(4)))
                .isInstanceOf(MovieNotFoundException.class)
                .hasMessage("Movie with id 1 was not found");

        verify(ratingRepository, never()).existsByMovieIdAndUserId(1L, 7L);
    }

    @Test
    void updateDoesNotAllowEditingAnotherUsersRating() {
        when(ratingRepository.findByIdAndUserId(3L, 7L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> ratingService.update(3L, 7L, new RatingRequest(2)))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(exception -> ((ResponseStatusException) exception).getStatusCode().value())
                .isEqualTo(404);

        verify(ratingRepository).findByIdAndUserId(3L, 7L);
    }
}
