package com.kinopoisk.kinopoisk.service;

import com.kinopoisk.kinopoisk.model.Review;
import com.kinopoisk.kinopoisk.repository.ReviewRepository;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ReviewService {
    private final ReviewRepository reviewRepository;
    private final JdbcTemplate jdbcTemplate;

    public ReviewService(ReviewRepository reviewRepository, JdbcTemplate jdbcTemplate) {
        this.reviewRepository = reviewRepository;
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Review> getApprovedReviewsForFilm(Integer filmId) {
        return reviewRepository.findApprovedByFilmId(filmId);
    }

    public List<Review> getPendingReviews() {
        return reviewRepository.findPendingReviews();
    }

    public void createReview(Integer userId, Integer filmId, Integer rating, String description) {
        reviewRepository.createReview(userId, filmId, rating, description);
    }

    public boolean approveReview(Integer reviewId) {
        try {
            return reviewRepository.approveReview(reviewId);
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean rejectReview(Integer reviewId) {
        try {
            return reviewRepository.rejectReview(reviewId);
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean hasUserReviewedFilm(Integer userId, Integer filmId) {
        return reviewRepository.hasUserReviewedFilm(userId, filmId);
    }

    public Review getReviewById(Integer reviewId) {
        return reviewRepository.findById(reviewId);
    }

    // ДОБАВЛЕНО: Получить отзывы пользователя
    public List<Review> getUserReviews(Integer userId) {
        return reviewRepository.findByUserId(userId);
    }

    // ДОБАВЛЕНО: Обновить отзыв
    public boolean updateReview(Integer reviewId, Integer rating, String description) {
        return reviewRepository.updateReview(reviewId, rating, description);
    }

    // ДОБАВЛЕНО: Удалить отзыв
    public boolean deleteReview(Integer reviewId) {
        return reviewRepository.deleteReview(reviewId);
    }

    // ДОБАВЛЕНО: Получить отзыв пользователя на фильм
    public Review getUserReviewForFilm(Integer userId, Integer filmId) {
        return reviewRepository.findByUserIdAndFilmId(userId, filmId);
    }

    // ДОБАВЛЕНО: Получить все отзывы
    public List<Review> getAllReviews() {
        return reviewRepository.getAllReviews();
    }

    // ДОБАВЛЕНО: Получить количество отзывов
    public long getTotalReviewsCount() {
        String sql = "SELECT COUNT(*) FROM Review";
        try {
            Long count = jdbcTemplate.queryForObject(sql, Long.class);
            return count != null ? count : 0L;
        } catch (Exception e) {
            e.printStackTrace();
            return 0L;
        }
    }
}