package com.kinopoisk.kinopoisk.repository;

import com.kinopoisk.kinopoisk.model.UserFilm;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;

@Repository
public class UserFilmRepository {
    private final JdbcTemplate jdbcTemplate;

    public UserFilmRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<UserFilm> findByUserId(Integer userId) {
        String sql = """
            SELECT 
                uf.Id as id,
                uf.UserId as userId,
                uf.FilmId as filmId,
                uf.CategoryId as categoryId,
                uf.ReviewId as reviewId,
                c.Name as categoryName,
                r.Rating as reviewRating,
                r.Description as reviewDescription,
                f.Title as filmTitle,
                f.Image as filmImage,
                f.YearRelease as filmYear,
                f.Rating as filmRating,
                uf.AddedAt as addedAt
            FROM UserFilm uf 
            LEFT JOIN Category c ON uf.CategoryId = c.Id 
            LEFT JOIN Review r ON uf.ReviewId = r.Id
            LEFT JOIN Film f ON uf.FilmId = f.Id
            WHERE uf.UserId = ?
            ORDER BY f.Title
            """;
        try {
            List<UserFilm> result = jdbcTemplate.query(sql,
                    new BeanPropertyRowMapper<>(UserFilm.class), userId);
            return result != null ? result : new ArrayList<>();
        } catch (Exception e) {
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    // ДОБАВЛЕНО: Поиск по userId и categoryId
    public List<UserFilm> findByUserIdAndCategoryId(Integer userId, Integer categoryId) {
        String sql = """
            SELECT 
                uf.Id as id,
                uf.UserId as userId,
                uf.FilmId as filmId,
                uf.CategoryId as categoryId,
                uf.ReviewId as reviewId,
                c.Name as categoryName,
                r.Rating as reviewRating,
                r.Description as reviewDescription,
                f.Title as filmTitle,
                f.Image as filmImage,
                f.YearRelease as filmYear,
                f.Rating as filmRating,
                uf.AddedAt as addedAt
            FROM UserFilm uf 
            LEFT JOIN Category c ON uf.CategoryId = c.Id 
            LEFT JOIN Review r ON uf.ReviewId = r.Id
            LEFT JOIN Film f ON uf.FilmId = f.Id
            WHERE uf.UserId = ? AND uf.CategoryId = ?
            ORDER BY uf.AddedAt DESC
            """;
        try {
            List<UserFilm> result = jdbcTemplate.query(sql,
                    new BeanPropertyRowMapper<>(UserFilm.class), userId, categoryId);
            return result != null ? result : new ArrayList<>();
        } catch (Exception e) {
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    public void addFilmToUserList(Integer userId, Integer filmId, Integer categoryId) {
        // Сначала проверяем, есть ли уже этот фильм у пользователя
        String checkSql = "SELECT COUNT(*) FROM UserFilm WHERE UserId = ? AND FilmId = ?";
        Integer count = jdbcTemplate.queryForObject(checkSql, Integer.class, userId, filmId);

        if (count != null && count > 0) {
            // Если фильм уже есть, обновляем категорию
            String updateSql = "UPDATE UserFilm SET CategoryId = ?, AddedAt = GETDATE() WHERE UserId = ? AND FilmId = ?";
            jdbcTemplate.update(updateSql, categoryId, userId, filmId);
        } else {
            // Если фильма нет, добавляем новый
            String insertSql = "INSERT INTO UserFilm (UserId, FilmId, CategoryId, AddedAt) VALUES (?, ?, ?, GETDATE())";
            jdbcTemplate.update(insertSql, userId, filmId, categoryId);
        }
    }

    public void removeFilmFromUserList(Integer userId, Integer filmId) {
        String sql = "DELETE FROM UserFilm WHERE UserId = ? AND FilmId = ?";
        jdbcTemplate.update(sql, userId, filmId);
    }

    public void addReview(Integer userFilmId, Integer rating, String description) {
        // Сначала создаем отзыв
        String insertReviewSql = "INSERT INTO Review (Rating, Description) VALUES (?, ?)";
        jdbcTemplate.update(insertReviewSql, rating, description);

        // Получаем ID созданного отзыва
        String getReviewIdSql = "SELECT TOP 1 Id FROM Review ORDER BY Id DESC";
        Integer reviewId = jdbcTemplate.queryForObject(getReviewIdSql, Integer.class);

        // Обновляем UserFilm
        String updateUserFilmSql = "UPDATE UserFilm SET ReviewId = ? WHERE Id = ?";
        jdbcTemplate.update(updateUserFilmSql, reviewId, userFilmId);
    }
}