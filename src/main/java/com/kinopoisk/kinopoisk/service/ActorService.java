package com.kinopoisk.kinopoisk.service;

import com.kinopoisk.kinopoisk.model.Actor;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ActorService {
    private final JdbcTemplate jdbcTemplate;

    public ActorService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Actor> getAllActors() {
        String sql = "SELECT * FROM Actor ORDER BY FullName";
        return jdbcTemplate.query(sql, new BeanPropertyRowMapper<>(Actor.class));
    }

    public void addActor(String fullName) {
        String sql = "INSERT INTO Actor (FullName) VALUES (?)";
        jdbcTemplate.update(sql, fullName);
    }

    public void deleteActor(Integer actorId) {
        String sql = "DELETE FROM Actor WHERE Id = ?";
        jdbcTemplate.update(sql, actorId);
    }
}