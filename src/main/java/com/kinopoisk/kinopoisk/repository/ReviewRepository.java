package com.kinopoisk.kinopoisk.repository;

import com.kinopoisk.kinopoisk.model.Review;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Collections;
import java.util.List;
import java.util.Map;

@Repository
public class ReviewRepository {

    private final JdbcTemplate jdbcTemplate;

    public ReviewRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    // Получить отзывы на модерации
    public List<Review> findPendingReviews() {
        String sql = """
            SELECT 
                r.Id AS id,
                r.Rating AS rating,
                r.Description AS description,
                r.UserId AS userId,
                r.FilmId AS filmId,
                r.CreatedAt AS createdAt,
                r.Status AS status,
                ISNULL(u.Login, 'Пользователь удалён') AS userLogin,
                ISNULL(f.Title, 'Фильм удалён') AS filmTitle
            FROM Review r
            LEFT JOIN [User] u ON r.UserId = u.Id
            LEFT JOIN Film f ON r.FilmId = f.Id
            WHERE r.Status = 'PENDING'
            ORDER BY r.CreatedAt DESC
            """;

        return jdbcTemplate.query(sql, new BeanPropertyRowMapper<>(Review.class));
    }

    // Все отзывы
    public List<Review> getAllReviews() {
        String sql = """
            SELECT 
                r.Id AS id,
                r.Rating AS rating,
                r.Description AS description,
                r.UserId AS userId,
                r.FilmId AS filmId,
                r.CreatedAt AS createdAt,
                r.Status AS status,
                ISNULL(u.Login, 'Пользователь удалён') AS userLogin,
                ISNULL(f.Title, 'Фильм удалён') AS filmTitle
            FROM Review r
            LEFT JOIN [User] u ON r.UserId = u.Id
            LEFT JOIN Film f ON r.FilmId = f.Id
            ORDER BY r.CreatedAt DESC
            """;

        return jdbcTemplate.query(sql, new BeanPropertyRowMapper<>(Review.class));
    }

    // По ID
    public Review findById(Integer reviewId) {
        String sql = """
            SELECT 
                r.Id AS id,
                r.Rating AS rating,
                r.Description AS description,
                r.UserId AS userId,
                r.FilmId AS filmId,
                r.CreatedAt AS createdAt,
                r.Status AS status,
                ISNULL(u.Login, 'Пользователь удалён') AS userLogin,
                ISNULL(f.Title, 'Фильм удалён') AS filmTitle
            FROM Review r
            LEFT JOIN [User] u ON r.UserId = u.Id
            LEFT JOIN Film f ON r.FilmId = f.Id
            WHERE r.Id = ?
            """;

        try {
            return jdbcTemplate.queryForObject(sql, new BeanPropertyRowMapper<>(Review.class), reviewId);
        } catch (Exception e) {
            return null;
        }
    }

    // Одобрить
    public boolean approveReview(Integer reviewId) {
        String sql = "UPDATE Review SET Status = 'APPROVED' WHERE Id = ?";
        return jdbcTemplate.update(sql, reviewId) > 0;
    }

    // Отклонить
    public boolean rejectReview(Integer reviewId) {
        String sql = "UPDATE Review SET Status = 'REJECTED' WHERE Id = ?";
        return jdbcTemplate.update(sql, reviewId) > 0;
    }

    // Удалить
    public boolean deleteReview(Integer reviewId) {
        String sql = "DELETE FROM Review WHERE Id = ?";
        return jdbcTemplate.update(sql, reviewId) > 0;
    }

    // Создать новый отзыв
    public void createReview(Integer userId, Integer filmId, Integer rating, String description) {
        String sql = "INSERT INTO Review (Rating, Description, UserId, FilmId, CreatedAt, Status) " +
                "VALUES (?, ?, ?, ?, GETDATE(), 'PENDING')";
        jdbcTemplate.update(sql, rating, description, userId, filmId);
    }

    // Одобренные отзывы для фильма
    public List<Review> findApprovedByFilmId(Integer filmId) {
        String sql = """
            SELECT 
                r.Id AS id,
                r.Rating AS rating,
                r.Description AS description,
                r.UserId AS userId,
                r.FilmId AS filmId,
                r.CreatedAt AS createdAt,
                r.Status AS status,
                ISNULL(u.Login, 'Пользователь удалён') AS userLogin,
                ISNULL(f.Title, 'Фильм удалён') AS filmTitle
            FROM Review r
            LEFT JOIN [User] u ON r.UserId = u.Id
            LEFT JOIN Film f ON r.FilmId = f.Id
            WHERE r.FilmId = ? AND r.Status = 'APPROVED'
            ORDER BY r.CreatedAt DESC
            """;

        return jdbcTemplate.query(sql, new BeanPropertyRowMapper<>(Review.class), filmId);
    }

    // Проверка: оставлял ли пользователь отзыв
    public boolean hasUserReviewedFilm(Integer userId, Integer filmId) {
        String sql = "SELECT COUNT(*) FROM Review WHERE UserId = ? AND FilmId = ?";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, userId, filmId);
        return count != null && count > 0;
    }

    // Отзывы пользователя
    public List<Review> findByUserId(Integer userId) {
        String sql = """
            SELECT 
                r.Id AS id,
                r.Rating AS rating,
                r.Description AS description,
                r.UserId AS userId,
                r.FilmId AS filmId,
                r.CreatedAt AS createdAt,
                r.Status AS status,
                ISNULL(u.Login, 'Пользователь удалён') AS userLogin,
                ISNULL(f.Title, 'Фильм удалён') AS filmTitle
            FROM Review r
            LEFT JOIN [User] u ON r.UserId = u.Id
            LEFT JOIN Film f ON r.FilmId = f.Id
            WHERE r.UserId = ?
            ORDER BY r.CreatedAt DESC
            """;

        return jdbcTemplate.query(sql, new BeanPropertyRowMapper<>(Review.class), userId);
    }

    // Обновить отзыв (при редактировании)
    public boolean updateReview(Integer reviewId, Integer rating, String description) {
        String sql = "UPDATE Review SET Rating = ?, Description = ?, Status = 'PENDING' WHERE Id = ?";
        return jdbcTemplate.update(sql, rating, description, reviewId) > 0;
    }

    // Отзыв пользователя на конкретный фильм
    public Review findByUserIdAndFilmId(Integer userId, Integer filmId) {
        String sql = """
            SELECT 
                r.Id AS id,
                r.Rating AS rating,
                r.Description AS description,
                r.UserId AS userId,
                r.FilmId AS filmId,
                r.CreatedAt AS createdAt,
                r.Status AS status,
                ISNULL(u.Login, 'Пользователь удалён') AS userLogin,
                ISNULL(f.Title, 'Фильм удалён') AS filmTitle
            FROM Review r
            LEFT JOIN [User] u ON r.UserId = u.Id
            LEFT JOIN Film f ON r.FilmId = f.Id
            WHERE r.UserId = ? AND r.FilmId = ?
            """;

        try {
            return jdbcTemplate.queryForObject(sql, new BeanPropertyRowMapper<>(Review.class), userId, filmId);
        } catch (Exception e) {
            return null;
        }
    }

    // По статусу
    public List<Review> findByStatus(String status) {
        String sql = """
            SELECT 
                r.Id AS id,
                r.Rating AS rating,
                r.Description AS description,
                r.UserId AS userId,
                r.FilmId AS filmId,
                r.CreatedAt AS createdAt,
                r.Status AS status,
                ISNULL(u.Login, 'Пользователь удалён') AS userLogin,
                ISNULL(f.Title, 'Фильм удалён') AS filmTitle
            FROM Review r
            LEFT JOIN [User] u ON r.UserId = u.Id
            LEFT JOIN Film f ON r.FilmId = f.Id
            WHERE r.Status = ?
            ORDER BY r.CreatedAt DESC
            """;

        return jdbcTemplate.query(sql, new BeanPropertyRowMapper<>(Review.class), status);
    }

    // Статистика
    public Map<String, Object> getReviewsStatistics() {
        String sql = """
            SELECT 
                COUNT(*) AS total,
                SUM(CASE WHEN Status = 'APPROVED' THEN 1 ELSE 0 END) AS approved,
                SUM(CASE WHEN Status = 'PENDING' THEN 1 ELSE 0 END) AS pending,
                SUM(CASE WHEN Status = 'REJECTED' THEN 1 ELSE 0 END) AS rejected,
                AVG(CAST(Rating AS FLOAT)) AS average_rating
            FROM Review
            """;

        try {
            return jdbcTemplate.queryForMap(sql);
        } catch (Exception e) {
            return Map.of("total", 0, "approved", 0, "pending", 0, "rejected", 0, "average_rating", 0.0);
        }
    }

    // Тестовый сырой запрос (можно удалить после проверки)
    public List<Map<String, Object>> testRawQuery() {
        String sql = """
            SELECT 
                r.Id,
                r.Rating,
                r.Description,
                r.UserId,
                r.FilmId,
                r.Status,
                u.Login,
                f.Title
            FROM Review r
            LEFT JOIN [User] u ON r.UserId = u.Id
            LEFT JOIN Film f ON r.FilmId = f.Id
            WHERE r.Status = 'PENDING'
            """;

        return jdbcTemplate.queryForList(sql);
    }
}