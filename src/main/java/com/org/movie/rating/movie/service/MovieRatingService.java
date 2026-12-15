package com.org.movie.rating.movie.service;

import com.org.movie.rating.movie.dto.RatingRequest;
import com.org.movie.rating.movie.dto.RatingResponse;
import com.org.movie.rating.movie.dto.RatingSummaryResponse;
import com.org.movie.rating.movie.entity.Movie;
import com.org.movie.rating.movie.entity.MovieRating;
import com.org.movie.rating.movie.exception.DuplicateRatingException;
import com.org.movie.rating.movie.exception.MovieNotFoundException;
import com.org.movie.rating.movie.exception.RatingNotFoundException;
import com.org.movie.rating.movie.repository.MovieRatingRepository;
import com.org.movie.rating.movie.repository.MovieRepository;
import com.org.movie.rating.user.entity.AppUser;
import com.org.movie.rating.user.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Transactional
public class MovieRatingService {

    private final MovieRatingRepository ratingRepository;
    private final MovieRepository movieRepository;
    private final UserRepository userRepository;

    public MovieRatingService(
            MovieRatingRepository ratingRepository,
            MovieRepository movieRepository,
            UserRepository userRepository) {
        this.ratingRepository = ratingRepository;
        this.movieRepository = movieRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public RatingSummaryResponse findForMovie(Long movieId, Long currentUserId) {
        requireMovie(movieId);
        List<MovieRating> ratings = ratingRepository.findAllByMovieIdOrderByCreatedAtDesc(movieId);
        double averageRating = ratings.stream().mapToInt(MovieRating::getStars).average().orElse(0.0);
        MovieRating currentUserRating = ratings.stream()
                .filter(rating -> rating.getUser().getId().equals(currentUserId))
                .findFirst()
                .orElse(null);
        return new RatingSummaryResponse(averageRating, ratings.size(),
                currentUserRating == null ? null : currentUserRating.getStars(),
                currentUserRating == null ? null : currentUserRating.getId(),
                ratings.stream().map(RatingResponse::from).toList());
    }

    @Transactional(readOnly = true)
    public RatingResponse findById(Long id) {
        return RatingResponse.from(getRating(id));
    }

    public RatingResponse create(Long movieId, Long userId, RatingRequest request) {
        Movie movie = requireMovie(movieId);
        if (ratingRepository.existsByMovieIdAndUserId(movieId, userId)) {
            throw new DuplicateRatingException();
        }
        AppUser user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Authenticated user was not found"));
        return RatingResponse.from(ratingRepository.save(new MovieRating(movie, user, request.stars())));
    }

    public RatingResponse update(Long id, Long userId, RatingRequest request) {
        MovieRating rating = getOwnedRating(id, userId);
        rating.updateStars(request.stars());
        return RatingResponse.from(ratingRepository.save(rating));
    }

    public void delete(Long id, Long userId) {
        ratingRepository.delete(getOwnedRating(id, userId));
    }

    private MovieRating getRating(Long id) {
        return ratingRepository.findById(id).orElseThrow(() -> new RatingNotFoundException(id));
    }

    private MovieRating getOwnedRating(Long id, Long userId) {
        return ratingRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Rating was not found"));
    }

    private Movie requireMovie(Long movieId) {
        return movieRepository.findById(movieId).orElseThrow(() -> new MovieNotFoundException(movieId));
    }
}
