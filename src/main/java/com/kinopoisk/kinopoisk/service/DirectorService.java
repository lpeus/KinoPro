package com.kinopoisk.kinopoisk.service;

import com.kinopoisk.kinopoisk.model.Director;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DirectorService {
    private final JdbcTemplate jdbcTemplate;

    public DirectorService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Director> getAllDirectors() {
        String sql = "SELECT * FROM Director ORDER BY FullName";
        return jdbcTemplate.query(sql, new BeanPropertyRowMapper<>(Director.class));
    }

    public void addDirector(String fullName) {
        String sql = "INSERT INTO Director (FullName) VALUES (?)";
        jdbcTemplate.update(sql, fullName);
    }

    public void deleteDirector(Integer directorId) {
        String sql = "DELETE FROM Director WHERE Id = ?";
        jdbcTemplate.update(sql, directorId);
    }
}
