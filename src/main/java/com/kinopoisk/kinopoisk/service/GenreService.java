package com.kinopoisk.kinopoisk.service;

import com.kinopoisk.kinopoisk.model.Genre;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class GenreService {
    private final JdbcTemplate jdbcTemplate;

    public GenreService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Genre> getAllGenres() {
        String sql = "SELECT * FROM Genre ORDER BY Title";
        return jdbcTemplate.query(sql, new BeanPropertyRowMapper<>(Genre.class));
    }

    public void addGenre(String title) {
        String sql = "INSERT INTO Genre (Title) VALUES (?)";
        jdbcTemplate.update(sql, title);
    }

    public void deleteGenre(Integer genreId) {
        String sql = "DELETE FROM Genre WHERE Id = ?";
        jdbcTemplate.update(sql, genreId);
    }
}