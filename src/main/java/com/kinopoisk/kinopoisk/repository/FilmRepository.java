package com.kinopoisk.kinopoisk.repository;

import com.kinopoisk.kinopoisk.model.Film;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Repository
public class FilmRepository {
    private final JdbcTemplate jdbcTemplate;

    public FilmRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    // Топ-10 фильмов по рейтингу
    public List<Film> findTop10ByRating() {
        String sql = "SELECT TOP 10 * FROM Film WHERE Rating IS NOT NULL ORDER BY Rating DESC";
        return jdbcTemplate.query(sql, new BeanPropertyRowMapper<>(Film.class));
    }

    // Случайные фильмы для рекомендаций
    public List<Film> findRandomFilms(int limit) {
        String sql = "SELECT TOP (?) * FROM Film ORDER BY NEWID()";
        return jdbcTemplate.query(sql, new BeanPropertyRowMapper<>(Film.class), limit);
    }

    // Новинки (последние добавленные)
    public List<Film> findNewestFilms(int limit) {
        String sql = "SELECT TOP (?) * FROM Film ORDER BY Id DESC";
        return jdbcTemplate.query(sql, new BeanPropertyRowMapper<>(Film.class), limit);
    }

    public List<Film> findAll() {
        String sql = "SELECT * FROM Film";
        return jdbcTemplate.query(sql, new BeanPropertyRowMapper<>(Film.class));
    }

    public Optional<Film> findById(Integer id) {
        String sql = "SELECT * FROM Film WHERE id = ?";
        try {
            Film film = jdbcTemplate.queryForObject(sql,
                    new BeanPropertyRowMapper<>(Film.class), id);
            return Optional.ofNullable(film);
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    public List<Film> findByTitle(String title) {
        String sql = "SELECT * FROM Film WHERE Title LIKE ?";
        return jdbcTemplate.query(sql,
                new BeanPropertyRowMapper<>(Film.class), "%" + title + "%");
    }

    public List<Film> findByGenre(Integer genreId) {
        String sql = """
            SELECT f.* FROM Film f 
            JOIN FilmGenre fg ON f.Id = fg.FilmId 
            WHERE fg.GenreId = ?
            """;
        return jdbcTemplate.query(sql,
                new BeanPropertyRowMapper<>(Film.class), genreId);
    }

    public List<Film> findByYear(Integer year) {
        String sql = "SELECT * FROM Film WHERE YearRelease = ?";
        return jdbcTemplate.query(sql,
                new BeanPropertyRowMapper<>(Film.class), year);
    }

    public List<Film> findTopRated(Integer limit) {
        String sql = "SELECT TOP (?) * FROM Film ORDER BY Rating DESC";
        return jdbcTemplate.query(sql,
                new BeanPropertyRowMapper<>(Film.class), limit);
    }

    // ДОБАВЛЕНО: Похожие фильмы по жанрам и актерам
    public List<Film> findSimilarFilms(Integer filmId, List<Integer> genreIds, List<Integer> actorIds, int limit) {
        // Если нет жанров и актеров, возвращаем случайные фильмы
        if ((genreIds == null || genreIds.isEmpty()) && (actorIds == null || actorIds.isEmpty())) {
            return findRandomFilms(limit);
        }

        // Строим SQL запрос динамически
        StringBuilder sql = new StringBuilder();
        List<Object> params = new ArrayList<>();

        sql.append("SELECT TOP (?) f.* FROM Film f WHERE f.Id != ?");
        params.add(limit);
        params.add(filmId);

        // Добавляем условия для жанров
        if (genreIds != null && !genreIds.isEmpty()) {
            sql.append(" AND EXISTS (SELECT 1 FROM FilmGenre fg WHERE fg.FilmId = f.Id AND fg.GenreId IN (");
            String genrePlaceholders = genreIds.stream().map(id -> "?").collect(Collectors.joining(","));
            sql.append(genrePlaceholders);
            sql.append("))");
            params.addAll(genreIds);
        }

        // Добавляем условия для актеров
        if (actorIds != null && !actorIds.isEmpty()) {
            sql.append(" AND EXISTS (SELECT 1 FROM FilmActor fa WHERE fa.FilmId = f.Id AND fa.ActorId IN (");
            String actorPlaceholders = actorIds.stream().map(id -> "?").collect(Collectors.joining(","));
            sql.append(actorPlaceholders);
            sql.append("))");
            params.addAll(actorIds);
        }

        // Сортируем по количеству совпадений и рейтингу
        sql.append(" ORDER BY ");

        // Приоритет по количеству совпадений жанров
        if (genreIds != null && !genreIds.isEmpty()) {
            sql.append("(SELECT COUNT(*) FROM FilmGenre fg WHERE fg.FilmId = f.Id AND fg.GenreId IN (");
            sql.append(genreIds.stream().map(id -> "?").collect(Collectors.joining(",")));
            sql.append(")) DESC, ");
            params.addAll(genreIds);
        }

        // Приоритет по количеству совпадений актеров
        if (actorIds != null && !actorIds.isEmpty()) {
            sql.append("(SELECT COUNT(*) FROM FilmActor fa WHERE fa.FilmId = f.Id AND fa.ActorId IN (");
            sql.append(actorIds.stream().map(id -> "?").collect(Collectors.joining(",")));
            sql.append(")) DESC, ");
            params.addAll(actorIds);
        }

        // Сортируем по рейтингу
        sql.append("f.Rating DESC");

        return jdbcTemplate.query(sql.toString(), new BeanPropertyRowMapper<>(Film.class), params.toArray());
    }

    // Альтернативный упрощенный метод для похожих фильмов
    public List<Film> findSimilarFilmsSimple(Integer filmId, int limit) {
        String sql = """
            SELECT TOP (?) f2.* 
            FROM Film f1
            JOIN FilmGenre fg1 ON f1.Id = fg1.FilmId
            JOIN FilmGenre fg2 ON fg1.GenreId = fg2.GenreId
            JOIN Film f2 ON fg2.FilmId = f2.Id
            WHERE f1.Id = ? AND f2.Id != ?
            GROUP BY f2.Id, f2.Title, f2.Age, f2.YearRelease, f2.Rating, f2.Description, f2.Image, f2.DirectorId
            ORDER BY COUNT(fg2.GenreId) DESC, f2.Rating DESC
            """;
        return jdbcTemplate.query(sql, new BeanPropertyRowMapper<>(Film.class), limit, filmId, filmId);
    }
}