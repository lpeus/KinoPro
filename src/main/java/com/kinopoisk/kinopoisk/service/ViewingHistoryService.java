package com.kinopoisk.kinopoisk.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class ViewingHistoryService {
    private final JdbcTemplate jdbcTemplate;

    public ViewingHistoryService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    // Добавить запись в историю просмотров
    public void addToViewingHistory(Integer userId, Integer filmId) {
        String sql = """
            INSERT INTO ViewingHistory (UserId, FilmId, ViewedAt, Duration) 
            VALUES (?, ?, GETDATE(), 0)
            """;
        try {
            jdbcTemplate.update(sql, userId, filmId);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // Получить историю просмотров пользователя
    public java.util.List<java.util.Map<String, Object>> getViewingHistory(Integer userId) {
        String sql = """
            SELECT 
                vh.Id,
                vh.UserId,
                vh.FilmId,
                vh.ViewedAt,
                vh.Duration,
                f.Title,
                f.Image,
                f.YearRelease,
                f.Rating
            FROM ViewingHistory vh 
            JOIN Film f ON vh.FilmId = f.Id 
            WHERE vh.UserId = ? 
            ORDER BY vh.ViewedAt DESC
            """;
        try {
            return jdbcTemplate.queryForList(sql, userId);
        } catch (Exception e) {
            e.printStackTrace();
            return java.util.Collections.emptyList();
        }
    }

    // Проверить, смотрел ли пользователь фильм
    public boolean hasUserWatchedFilm(Integer userId, Integer filmId) {
        String sql = "SELECT COUNT(*) FROM ViewingHistory WHERE UserId = ? AND FilmId = ?";
        try {
            Integer count = jdbcTemplate.queryForObject(sql, Integer.class, userId, filmId);
            return count != null && count > 0;
        } catch (Exception e) {
            return false;
        }
    }
}
