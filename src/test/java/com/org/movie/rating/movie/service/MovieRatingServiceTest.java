package com.org.movie.rating.movie.service;

import com.org.movie.rating.movie.dto.RatingRequest;
import com.org.movie.rating.movie.entity.MovieRating;
import com.org.movie.rating.movie.entity.Movie;
import com.org.movie.rating.movie.exception.DuplicateRatingException;
import com.org.movie.rating.movie.exception.MovieNotFoundException;
import com.org.movie.rating.movie.exception.RatingNotFoundException;
import com.org.movie.rating.movie.repository.MovieRatingRepository;
import com.org.movie.rating.movie.repository.MovieRepository;
import com.org.movie.rating.user.entity.AppUser;
import com.org.movie.rating.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.lenient;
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

    @Test
    void findForMovieReturnsAverageCountCurrentUserRatingAndRatings() {
        Movie movie = movieWithId(1L);
        MovieRating ownRating = rating(movie, userWithId(7L), 5);
        when(ownRating.getId()).thenReturn(10L);
        MovieRating otherRating = rating(movie, userWithId(8L), 3);
        when(movieRepository.findById(1L)).thenReturn(Optional.of(movie));
        when(ratingRepository.findAllByMovieIdOrderByCreatedAtDesc(1L))
                .thenReturn(List.of(ownRating, otherRating));

        var result = ratingService.findForMovie(1L, 7L);

        assertThat(result.averageRating()).isEqualTo(4.0);
        assertThat(result.ratingCount()).isEqualTo(2);
        assertThat(result.currentUserRating()).isEqualTo(5);
        assertThat(result.currentUserRatingId()).isEqualTo(10L);
        assertThat(result.ratings()).hasSize(2);
        assertThat(result.ratings().getFirst().movieId()).isEqualTo(1L);
    }

    @Test
    void findForMovieReturnsEmptySummaryWhenMovieHasNoRatings() {
        Movie movie = movieWithId(1L);
        when(movieRepository.findById(1L)).thenReturn(Optional.of(movie));
        when(ratingRepository.findAllByMovieIdOrderByCreatedAtDesc(1L)).thenReturn(List.of());

        var result = ratingService.findForMovie(1L, 7L);

        assertThat(result.averageRating()).isZero();
        assertThat(result.ratingCount()).isZero();
        assertThat(result.currentUserRating()).isNull();
        assertThat(result.currentUserRatingId()).isNull();
        assertThat(result.ratings()).isEmpty();
    }

    @Test
    void findForMovieThrowsWhenMovieDoesNotExist() {
        when(movieRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> ratingService.findForMovie(1L, 7L))
                .isInstanceOf(MovieNotFoundException.class);
        verifyNoInteractions(ratingRepository);
    }

    @Test
    void findByIdReturnsRatingWhenItExists() {
        MovieRating rating = rating(movieWithId(1L), userWithId(7L), 4);
        when(ratingRepository.findById(2L)).thenReturn(Optional.of(rating));

        var result = ratingService.findById(2L);

        assertThat(result.movieId()).isEqualTo(1L);
        assertThat(result.stars()).isEqualTo(4);
    }

    @Test
    void findByIdThrowsWhenRatingDoesNotExist() {
        when(ratingRepository.findById(2L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> ratingService.findById(2L))
                .isInstanceOf(RatingNotFoundException.class)
                .hasMessage("Rating with id 2 was not found");
    }

    @Test
    void createSavesRatingForExistingMovieAndUser() {
        Movie movie = movieWithId(1L);
        AppUser user = userWithId(7L);
        when(movieRepository.findById(1L)).thenReturn(Optional.of(movie));
        when(ratingRepository.existsByMovieIdAndUserId(1L, 7L)).thenReturn(false);
        when(userRepository.findById(7L)).thenReturn(Optional.of(user));
        when(ratingRepository.save(any(MovieRating.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var result = ratingService.create(1L, 7L, new RatingRequest(4));

        assertThat(result.movieId()).isEqualTo(1L);
        assertThat(result.stars()).isEqualTo(4);
        verify(ratingRepository).save(any(MovieRating.class));
    }

    @Test
    void createRejectsWhenAuthenticatedUserIsMissingFromDatabase() {
        Movie movie = movieWithId(1L);
        when(movieRepository.findById(1L)).thenReturn(Optional.of(movie));
        when(ratingRepository.existsByMovieIdAndUserId(1L, 7L)).thenReturn(false);
        when(userRepository.findById(7L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> ratingService.create(1L, 7L, new RatingRequest(4)))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(exception -> ((ResponseStatusException) exception).getStatusCode().value())
                .isEqualTo(401);
        verify(ratingRepository, never()).save(any(MovieRating.class));
    }

    @Test
    void updateChangesStarsForOwnedRating() {
        MovieRating rating = new MovieRating(
                movieWithId(1L), userWithId(7L), 2);
        when(ratingRepository.findByIdAndUserId(3L, 7L)).thenReturn(Optional.of(rating));
        when(ratingRepository.save(rating)).thenReturn(rating);

        var result = ratingService.update(3L, 7L, new RatingRequest(5));

        assertThat(result.stars()).isEqualTo(5);
        verify(ratingRepository).save(rating);
    }

    @Test
    void deleteRemovesOwnedRating() {
        MovieRating rating = rating(movieWithId(1L), userWithId(7L), 3);
        when(ratingRepository.findByIdAndUserId(3L, 7L)).thenReturn(Optional.of(rating));

        ratingService.delete(3L, 7L);

        verify(ratingRepository).delete(rating);
    }

    private Movie movieWithId(Long id) {
        Movie movie = mock(Movie.class);
        lenient().when(movie.getId()).thenReturn(id);
        return movie;
    }

    private AppUser userWithId(Long id) {
        AppUser user = mock(AppUser.class);
        lenient().when(user.getId()).thenReturn(id);
        return user;
    }

    private MovieRating rating(Movie movie, AppUser user, int stars) {
        MovieRating rating = mock(MovieRating.class);
        lenient().when(rating.getMovie()).thenReturn(movie);
        lenient().when(rating.getUser()).thenReturn(user);
        lenient().when(rating.getStars()).thenReturn(stars);
        return rating;
    }
}
