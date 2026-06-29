package com.kinopoisk.kinopoisk.service;

import com.kinopoisk.kinopoisk.model.Film;
import com.kinopoisk.kinopoisk.model.Genre;
import com.kinopoisk.kinopoisk.model.Actor;
import com.kinopoisk.kinopoisk.model.Director;
import com.kinopoisk.kinopoisk.repository.FilmRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class FilmService {
    private final FilmRepository filmRepository;
    private final JdbcTemplate jdbcTemplate;

    public FilmService(FilmRepository filmRepository, JdbcTemplate jdbcTemplate) {
        this.filmRepository = filmRepository;
        this.jdbcTemplate = jdbcTemplate;
    }

    // Топ-10 фильмов по рейтингу для карусели
    public List<Film> getTop10Films() {
        try {
            List<Film> films = filmRepository.findTop10ByRating();
            for (Film film : films) {
                loadFilmRelations(film);
            }
            return films;
        } catch (Exception e) {
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    // Случайные фильмы для рекомендаций
    public List<Film> getRandomFilms(int limit) {
        try {
            List<Film> films = filmRepository.findRandomFilms(limit);
            for (Film film : films) {
                loadFilmRelations(film);
            }
            return films;
        } catch (Exception e) {
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    // Новинки (последние добавленные)
    public List<Film> getNewestFilms(int limit) {
        try {
            List<Film> films = filmRepository.findNewestFilms(limit);
            for (Film film : films) {
                loadFilmRelations(film);
            }
            return films;
        } catch (Exception e) {
            e.printStackTrace();
            return new ArrayList<>();
        }
    }
    public List<Film> findSimilarFilms(Integer filmId, int limit) {
        try {
            Film currentFilm = getFilmById(filmId);
            if (currentFilm == null) {
                return filmRepository.findRandomFilms(limit);
            }

            // Получаем ID жанров текущего фильма
            List<Integer> genreIds = currentFilm.getGenres().stream()
                    .map(Genre::getId)
                    .collect(Collectors.toList());

            // Получаем ID актеров текущего фильма
            List<Integer> actorIds = currentFilm.getActors().stream()
                    .map(Actor::getId)
                    .collect(Collectors.toList());

            // Ищем похожие фильмы
            List<Film> similarFilms = filmRepository.findSimilarFilms(filmId, genreIds, actorIds, limit);

            // Загружаем связанные данные для похожих фильмов
            for (Film film : similarFilms) {
                loadFilmRelations(film);
            }

            return similarFilms;

        } catch (Exception e) {
            e.printStackTrace();
            // В случае ошибки возвращаем случайные фильмы
            return filmRepository.findRandomFilms(limit);
        }
    }

    // ДОБАВЛЕНО: Упрощенный метод для похожих фильмов (альтернатива)
    public List<Film> findSimilarFilmsSimple(Integer filmId, int limit) {
        try {
            List<Film> similarFilms = filmRepository.findSimilarFilmsSimple(filmId, limit);

            // Загружаем связанные данные для похожих фильмов
            for (Film film : similarFilms) {
                loadFilmRelations(film);
            }

            return similarFilms;

        } catch (Exception e) {
            e.printStackTrace();
            return filmRepository.findRandomFilms(limit);
        }
    }
    public List<Film> getAllFilms() {
        try {
            List<Film> films = filmRepository.findAll();
            // Загружаем связанные данные для каждого фильма
            for (Film film : films) {
                loadFilmRelations(film);
            }
            return films;
        } catch (Exception e) {
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    public Film getFilmById(Integer id) {
        try {
            Film film = filmRepository.findById(id).orElse(null);
            if (film != null) {
                loadFilmRelations(film);
            }
            return film;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public List<Film> searchFilms(String title) {
        try {
            List<Film> films = filmRepository.findByTitle(title);
            for (Film film : films) {
                loadFilmRelations(film);
            }
            return films;
        } catch (Exception e) {
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    public List<Film> getFilmsByGenre(Integer genreId) {
        try {
            List<Film> films = filmRepository.findByGenre(genreId);
            for (Film film : films) {
                loadFilmRelations(film);
            }
            return films;
        } catch (Exception e) {
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    public List<Film> getFilmsByYear(Integer year) {
        try {
            List<Film> films = filmRepository.findByYear(year);
            for (Film film : films) {
                loadFilmRelations(film);
            }
            return films;
        } catch (Exception e) {
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    public List<Film> getTopRatedFilms() {
        try {
            List<Film> films = filmRepository.findTopRated(10);
            for (Film film : films) {
                loadFilmRelations(film);
            }
            return films;
        } catch (Exception e) {
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    // ДОБАВЛЕНО: Новые методы

    public List<Film> getPopularFilms() {
        try {
            List<Film> allFilms = getAllFilms();
            return allFilms.stream()
                    .filter(film -> film.getRating() != null && film.getRating() >= 8.0)
                    .sorted((f1, f2) -> Double.compare(f2.getRating(), f1.getRating()))
                    .limit(8)
                    .collect(Collectors.toList());
        } catch (Exception e) {
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    public List<Film> getNewFilms() {
        try {
            List<Film> allFilms = getAllFilms();
            return allFilms.stream()
                    .filter(film -> film.getYearRelease() != null && film.getYearRelease() >= 2020)
                    .sorted((f1, f2) -> Integer.compare(f2.getYearRelease(), f1.getYearRelease()))
                    .limit(6)
                    .collect(Collectors.toList());
        } catch (Exception e) {
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    public List<Film> searchFilmsWithFilters(String title, Integer genreId, Integer year,
                                             String director, String actor, String sortBy) {
        try {
            // Получаем все фильмы с загруженными связями
            List<Film> films = getAllFilms();

            // Применяем фильтры
            if (title != null && !title.trim().isEmpty()) {
                films = films.stream()
                        .filter(film -> film.getTitle() != null &&
                                film.getTitle().toLowerCase().contains(title.toLowerCase()))
                        .collect(Collectors.toList());
            }

            if (genreId != null) {
                films = films.stream()
                        .filter(film -> film.getGenres() != null &&
                                film.getGenres().stream()
                                        .anyMatch(genre -> genre != null && genreId.equals(genre.getId())))
                        .collect(Collectors.toList());
            }

            if (year != null) {
                films = films.stream()
                        .filter(film -> film.getYearRelease() != null && year.equals(film.getYearRelease()))
                        .collect(Collectors.toList());
            }

            if (director != null && !director.trim().isEmpty()) {
                films = films.stream()
                        .filter(film -> film.getDirector() != null &&
                                film.getDirector().getFullName() != null &&
                                film.getDirector().getFullName().toLowerCase().contains(director.toLowerCase()))
                        .collect(Collectors.toList());
            }

            if (actor != null && !actor.trim().isEmpty()) {
                films = films.stream()
                        .filter(film -> film.getActors() != null &&
                                film.getActors().stream()
                                        .anyMatch(a -> a != null &&
                                                a.getFullName() != null &&
                                                a.getFullName().toLowerCase().contains(actor.toLowerCase())))
                        .collect(Collectors.toList());
            }

            // Сортировка
            if (sortBy != null) {
                switch (sortBy) {
                    case "rating":
                        films.sort((f1, f2) -> {
                            Double r1 = f1.getRating() != null ? f1.getRating() : 0.0;
                            Double r2 = f2.getRating() != null ? f2.getRating() : 0.0;
                            return Double.compare(r2, r1);
                        });
                        break;
                    case "year":
                        films.sort((f1, f2) -> {
                            Integer y1 = f1.getYearRelease() != null ? f1.getYearRelease() : 0;
                            Integer y2 = f2.getYearRelease() != null ? f2.getYearRelease() : 0;
                            return Integer.compare(y2, y1);
                        });
                        break;
                    case "title":
                        films.sort((f1, f2) -> {
                            String t1 = f1.getTitle() != null ? f1.getTitle() : "";
                            String t2 = f2.getTitle() != null ? f2.getTitle() : "";
                            return t1.compareToIgnoreCase(t2);
                        });
                        break;
                }
            }

            return films;
        } catch (Exception e) {
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    public List<Integer> getAvailableYears() {
        try {
            List<Film> films = filmRepository.findAll();
            return films.stream()
                    .map(Film::getYearRelease)
                    .filter(year -> year != null)
                    .distinct()
                    .sorted((y1, y2) -> Integer.compare(y2, y1))
                    .collect(Collectors.toList());
        } catch (Exception e) {
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    // УЛУЧШЕННЫЙ метод для загрузки связанных данных фильма
    private void loadFilmRelations(Film film) {
        if (film == null || film.getId() == null) return;

        try {
            // Загружаем режиссера
            String directorSql = "SELECT d.* FROM Director d WHERE d.Id = (SELECT DirectorId FROM Film WHERE Id = ?)";
            List<Director> directors = jdbcTemplate.query(directorSql,
                    new org.springframework.jdbc.core.BeanPropertyRowMapper<>(Director.class), film.getId());
            if (!directors.isEmpty()) {
                film.setDirector(directors.get(0));
            }

            // Загружаем актеров
            String actorsSql = "SELECT a.* FROM Actor a JOIN FilmActor fa ON a.Id = fa.ActorId WHERE fa.FilmId = ?";
            List<Actor> actors = jdbcTemplate.query(actorsSql,
                    new org.springframework.jdbc.core.BeanPropertyRowMapper<>(Actor.class), film.getId());
            film.setActors(actors != null ? actors : new ArrayList<>());

            // Загружаем жанры
            String genresSql = "SELECT g.* FROM Genre g JOIN FilmGenre fg ON g.Id = fg.GenreId WHERE fg.FilmId = ?";
            List<Genre> genres = jdbcTemplate.query(genresSql,
                    new org.springframework.jdbc.core.BeanPropertyRowMapper<>(Genre.class), film.getId());
            film.setGenres(genres != null ? genres : new ArrayList<>());

        } catch (Exception e) {
            System.err.println("Ошибка загрузки связанных данных для фильма ID: " + film.getId());
            e.printStackTrace();
            // Устанавливаем пустые списки в случае ошибки
            film.setActors(new ArrayList<>());
            film.setGenres(new ArrayList<>());
        }
    }

    // ДОБАВЛЕНО: Методы для работы с жанрами, актерами и режиссерами
    public List<Genre> getAllGenres() {
        String sql = "SELECT * FROM Genre ORDER BY Title";
        try {
            return jdbcTemplate.query(sql, new org.springframework.jdbc.core.BeanPropertyRowMapper<>(Genre.class));
        } catch (Exception e) {
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    public List<Actor> getAllActors() {
        String sql = "SELECT * FROM Actor ORDER BY FullName";
        try {
            return jdbcTemplate.query(sql, new org.springframework.jdbc.core.BeanPropertyRowMapper<>(Actor.class));
        } catch (Exception e) {
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    public List<Director> getAllDirectors() {
        String sql = "SELECT * FROM Director ORDER BY FullName";
        try {
            return jdbcTemplate.query(sql, new org.springframework.jdbc.core.BeanPropertyRowMapper<>(Director.class));
        } catch (Exception e) {
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    public void addGenre(String title) {
        String sql = "INSERT INTO Genre (Title) VALUES (?)";
        jdbcTemplate.update(sql, title);
    }

    public void addActor(String fullName) {
        String sql = "INSERT INTO Actor (FullName) VALUES (?)";
        jdbcTemplate.update(sql, fullName);
    }

    public void addDirector(String fullName) {
        String sql = "INSERT INTO Director (FullName) VALUES (?)";
        jdbcTemplate.update(sql, fullName);
    }

    // ДОБАВЛЕНО: CRUD операции для фильмов
    public void saveFilm(Film film) {
        String sql = "INSERT INTO Film (Title, Age, YearRelease, Rating, Description, Image, DirectorId) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?)";
        jdbcTemplate.update(sql, film.getTitle(), film.getAge(), film.getYearRelease(),
                film.getRating(), film.getDescription(), film.getImage(), film.getDirector().getId());
    }

    public void updateFilm(Film film) {
        String sql = "UPDATE Film SET Title=?, Age=?, YearRelease=?, Rating=?, Description=?, Image=?, DirectorId=? WHERE Id=?";
        jdbcTemplate.update(sql, film.getTitle(), film.getAge(), film.getYearRelease(),
                film.getRating(), film.getDescription(), film.getImage(),
                film.getDirector().getId(), film.getId());
    }

    // ДОБАВЛЕНО: Перегруженный метод для обновления с жанрами и актерами
    public void updateFilm(Film film, List<Integer> genreIds, List<Integer> actorIds) {
        // Обновление фильма
        String sql = "UPDATE Film SET Title=?, Age=?, YearRelease=?, Rating=?, Description=?, Image=?, DirectorId=? WHERE Id=?";
        jdbcTemplate.update(sql, film.getTitle(), film.getAge(), film.getYearRelease(),
                film.getRating(), film.getDescription(), film.getImage(),
                film.getDirector().getId(), film.getId());

        // Обновляем жанры
        jdbcTemplate.update("DELETE FROM FilmGenre WHERE FilmId = ?", film.getId());
        if (genreIds != null && !genreIds.isEmpty()) {
            for (Integer genreId : genreIds) {
                jdbcTemplate.update("INSERT INTO FilmGenre (FilmId, GenreId) VALUES (?, ?)", film.getId(), genreId);
            }
        }

        // Обновляем актеров
        jdbcTemplate.update("DELETE FROM FilmActor WHERE FilmId = ?", film.getId());
        if (actorIds != null && !actorIds.isEmpty()) {
            for (Integer actorId : actorIds) {
                jdbcTemplate.update("INSERT INTO FilmActor (FilmId, ActorId) VALUES (?, ?)", film.getId(), actorId);
            }
        }
    }

    // ДОБАВЛЕНО: Метод для добавления фильма с жанрами и актерами
    public void addFilm(Film film, List<Integer> genreIds, List<Integer> actorIds) {
        // Добавление фильма
        String sql = "INSERT INTO Film (Title, Age, YearRelease, Rating, Description, Image, DirectorId) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?)";
        jdbcTemplate.update(sql, film.getTitle(), film.getAge(), film.getYearRelease(),
                film.getRating(), film.getDescription(), film.getImage(), film.getDirector().getId());

        // Получаем ID добавленного фильма
        Integer filmId = jdbcTemplate.queryForObject("SELECT MAX(Id) FROM Film", Integer.class);

        // Привязываем жанры
        if (genreIds != null && !genreIds.isEmpty()) {
            for (Integer genreId : genreIds) {
                jdbcTemplate.update("INSERT INTO FilmGenre (FilmId, GenreId) VALUES (?, ?)", filmId, genreId);
            }
        }

        // Привязываем актеров
        if (actorIds != null && !actorIds.isEmpty()) {
            for (Integer actorId : actorIds) {
                jdbcTemplate.update("INSERT INTO FilmActor (FilmId, ActorId) VALUES (?, ?)", filmId, actorId);
            }
        }
    }

    public void deleteFilm(Integer filmId) {
        // Удаляем связи
        jdbcTemplate.update("DELETE FROM FilmGenre WHERE FilmId = ?", filmId);
        jdbcTemplate.update("DELETE FROM FilmActor WHERE FilmId = ?", filmId);
        jdbcTemplate.update("DELETE FROM UserFilm WHERE FilmId = ?", filmId);
        jdbcTemplate.update("DELETE FROM Review WHERE FilmId = ?", filmId);

        // Удаляем фильм
        jdbcTemplate.update("DELETE FROM Film WHERE Id = ?", filmId);
    }
    /**
     * Получить название фильма по ID - УЛУЧШЕННЫЙ МЕТОД
     */
    public String getFilmTitleById(Integer filmId) {
        if (filmId == null) {
            return "Фильм";
        }

        try {
            // Сначала пробуем прямой запрос
            String sql = "SELECT Title FROM Film WHERE Id = ?";
            String title = jdbcTemplate.queryForObject(sql, String.class, filmId);

            if (title != null && !title.trim().isEmpty()) {
                return title;
            }

            // Если не нашли, пробуем через getFilmById
            Film film = getFilmById(filmId);
            if (film != null && film.getTitle() != null && !film.getTitle().trim().isEmpty()) {
                return film.getTitle();
            }

            return "Фильм #" + filmId;

        } catch (Exception e) {
            // В случае ошибки пробуем альтернативный путь
            try {
                Film film = getFilmById(filmId);
                if (film != null && film.getTitle() != null) {
                    return film.getTitle();
                }
            } catch (Exception e2) {
                // Игнорируем вторую ошибку
            }

            return "Фильм #" + filmId;
        }
    }
}