package com.kinopoisk.kinopoisk.controller;

import java.util.stream.Collectors;
import com.kinopoisk.kinopoisk.model.Film;
import com.kinopoisk.kinopoisk.model.Review;
import com.kinopoisk.kinopoisk.model.User;
import com.kinopoisk.kinopoisk.service.FilmService;
import com.kinopoisk.kinopoisk.service.ReviewService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.servlet.http.HttpSession;
import java.util.List;

@Controller
@RequestMapping("/films")
public class FilmController {
    private final FilmService filmService;
    private final ReviewService reviewService;

    public FilmController(FilmService filmService, ReviewService reviewService) {
        this.filmService = filmService;
        this.reviewService = reviewService;
    }

    // Добавляем доступные годы как атрибут модели для всех методов
    @ModelAttribute("availableYears")
    public List<Integer> getAvailableYears() {
        return filmService.getAvailableYears();
    }

    @GetMapping
    public String getFilms(
            @RequestParam(required = false) String title,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) String director,
            @RequestParam(required = false) String actor,
            @RequestParam(required = false) String sortBy,
            Model model) {

        try {
            List<Film> films;

            // Если есть параметры фильтрации
            if (title != null || year != null || director != null || actor != null || sortBy != null) {
                // Простая фильтрация на стороне Java
                films = filmService.getAllFilms();

                // Фильтрация по названию
                if (title != null && !title.isEmpty()) {
                    films = films.stream()
                            .filter(f -> f.getTitle() != null &&
                                    f.getTitle().toLowerCase().contains(title.toLowerCase()))
                            .collect(Collectors.toList());
                }

                // Фильтрация по году
                if (year != null) {
                    films = films.stream()
                            .filter(f -> f.getYearRelease() != null && f.getYearRelease().equals(year))
                            .collect(Collectors.toList());
                }

                // Фильтрация по режиссеру
                if (director != null && !director.isEmpty()) {
                    films = films.stream()
                            .filter(f -> f.getDirector() != null &&
                                    f.getDirector().getFullName() != null &&
                                    f.getDirector().getFullName().toLowerCase().contains(director.toLowerCase()))
                            .collect(Collectors.toList());
                }

                // Фильтрация по актеру
                if (actor != null && !actor.isEmpty()) {
                    films = films.stream()
                            .filter(f -> f.getActors() != null &&
                                    f.getActors().stream()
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

                model.addAttribute("title", "Результаты поиска");
            } else {
                // Иначе показываем все фильмы
                films = filmService.getAllFilms();
                model.addAttribute("title", "Все фильмы");
            }

            // ВАЖНО: Добавляем атрибут для показа фильтров
            model.addAttribute("showFilters", true);
            model.addAttribute("films", films);
            return "films";
        } catch (Exception e) {
            e.printStackTrace();
            model.addAttribute("error", "Ошибка загрузки фильмов");
            model.addAttribute("showFilters", true); // Даже при ошибке показываем фильтры
            return "films";
        }
    }

    // Страница поиска фильмов
    @GetMapping("/search")
    public String searchFilms(@RequestParam String query, Model model) {
        try {
            List<Film> films = filmService.searchFilms(query);
            model.addAttribute("films", films);
            model.addAttribute("searchQuery", query);
            model.addAttribute("title", "Поиск: " + query);
            model.addAttribute("showFilters", true); // Показываем фильтры на странице поиска
            return "films";
        } catch (Exception e) {
            e.printStackTrace();
            model.addAttribute("error", "Ошибка поиска");
            model.addAttribute("showFilters", true);
            return "films";
        }
    }

    // Топ фильмов по рейтингу
    @GetMapping("/top")
    public String getTopRatedFilms(Model model) {
        try {
            List<Film> films = filmService.getTopRatedFilms();
            model.addAttribute("films", films);
            model.addAttribute("title", "Топ фильмов по рейтингу");
            model.addAttribute("showFilters", true); // Показываем фильтры на странице топа
            return "films";
        } catch (Exception e) {
            e.printStackTrace();
            model.addAttribute("error", "Ошибка загрузки топ фильмов");
            model.addAttribute("showFilters", true);
            return "films";
        }
    }

    // Фильмы по жанру
    @GetMapping("/genre/{genreId}")
    public String getFilmsByGenre(@PathVariable Integer genreId, Model model) {
        try {
            List<Film> films = filmService.getFilmsByGenre(genreId);
            model.addAttribute("films", films);
            model.addAttribute("title", "Фильмы по жанру");
            model.addAttribute("showFilters", true);
            return "films";
        } catch (Exception e) {
            e.printStackTrace();
            model.addAttribute("error", "Ошибка загрузки фильмов по жанру");
            model.addAttribute("showFilters", true);
            return "films";
        }
    }

    // Фильмы по году
    @GetMapping("/year/{year}")
    public String getFilmsByYear(@PathVariable Integer year, Model model) {
        try {
            List<Film> films = filmService.getFilmsByYear(year);
            model.addAttribute("films", films);
            model.addAttribute("title", "Фильмы " + year + " года");
            model.addAttribute("showFilters", true);
            return "films";
        } catch (Exception e) {
            e.printStackTrace();
            model.addAttribute("error", "Ошибка загрузки фильмов по году");
            model.addAttribute("showFilters", true);
            return "films";
        }
    }

    // Детальная страница фильма
    @GetMapping("/{id}")
    public String getFilmDetails(@PathVariable Integer id, Model model, HttpSession session) {
        try {
            Film film = filmService.getFilmById(id);
            if (film == null) {
                return "redirect:/films";
            }

            // Получаем отзывы
            List<Review> reviews = reviewService.getApprovedReviewsForFilm(id);
            model.addAttribute("reviews", reviews);
            model.addAttribute("film", film);
            model.addAttribute("title", film.getTitle() + " - КиноPro");

            // Проверяем отзывы пользователя
            User user = (User) session.getAttribute("user");
            if (user != null && !user.isAdmin()) {
                boolean hasReviewed = reviewService.hasUserReviewedFilm(user.getId(), id);
                model.addAttribute("hasReviewed", hasReviewed);
            }

            // Статистика отзывов
            if (!reviews.isEmpty()) {
                double averageRating = reviews.stream()
                        .mapToInt(Review::getRating)
                        .average()
                        .orElse(0.0);
                model.addAttribute("averageRating", String.format("%.1f", averageRating));
                model.addAttribute("reviewsCount", reviews.size());

                // Распределение оценок
                long rating5 = reviews.stream().filter(r -> r.getRating() >= 9).count();
                long rating4 = reviews.stream().filter(r -> r.getRating() >= 7 && r.getRating() < 9).count();
                long rating3 = reviews.stream().filter(r -> r.getRating() >= 5 && r.getRating() < 7).count();
                long rating2 = reviews.stream().filter(r -> r.getRating() >= 3 && r.getRating() < 5).count();
                long rating1 = reviews.stream().filter(r -> r.getRating() < 3).count();

                model.addAttribute("rating5", rating5);
                model.addAttribute("rating4", rating4);
                model.addAttribute("rating3", rating3);
                model.addAttribute("rating2", rating2);
                model.addAttribute("rating1", rating1);
            } else {
                model.addAttribute("averageRating", "0.0");
                model.addAttribute("reviewsCount", 0);
                model.addAttribute("rating5", 0);
                model.addAttribute("rating4", 0);
                model.addAttribute("rating3", 0);
                model.addAttribute("rating2", 0);
                model.addAttribute("rating1", 0);
            }

            // ДОБАВЛЕНО: Получаем похожие фильмы
            List<Film> similarFilms = filmService.findSimilarFilms(id, 6);
            model.addAttribute("similarFilms", similarFilms);

            return "film-details";
        } catch (Exception e) {
            e.printStackTrace();
            return "redirect:/films";
        }
    }

    // Добавление отзыва к фильму
    @PostMapping("/{id}/review")
    public String addReview(@PathVariable Integer id,
                            @RequestParam Integer rating,
                            @RequestParam String description,
                            HttpSession session,
                            RedirectAttributes redirectAttributes) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/user/login";
        }

        try {
            reviewService.createReview(user.getId(), id, rating, description);
            redirectAttributes.addFlashAttribute("success", "Отзыв отправлен на модерацию");
        } catch (Exception e) {
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("error", "Ошибка добавления отзыва");
        }

        return "redirect:/films/" + id;
    }

    // ДОБАВЛЕНО: Популярные фильмы
    @GetMapping("/popular")
    public String getPopularFilms(Model model) {
        try {
            List<Film> films = filmService.getPopularFilms();
            model.addAttribute("films", films);
            model.addAttribute("title", "Популярные фильмы");
            model.addAttribute("showFilters", true);
            return "films";
        } catch (Exception e) {
            e.printStackTrace();
            model.addAttribute("error", "Ошибка загрузки популярных фильмов");
            model.addAttribute("showFilters", true);
            return "films";
        }
    }

    // ДОБАВЛЕНО: Новинки
    @GetMapping("/new")
    public String getNewFilms(Model model) {
        try {
            List<Film> films = filmService.getNewFilms();
            model.addAttribute("films", films);
            model.addAttribute("title", "Новинки");
            model.addAttribute("showFilters", true);
            return "films";
        } catch (Exception e) {
            e.printStackTrace();
            model.addAttribute("error", "Ошибка загрузки новинок");
            model.addAttribute("showFilters", true);
            return "films";
        }
    }

    // ДОБАВЛЕНО: Исправленный метод расширенного поиска с фильтрами
    @GetMapping("/filter")
    public String filterFilms(
            @RequestParam(required = false) String title,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) String director,
            @RequestParam(required = false) String actor,
            @RequestParam(required = false) String sortBy,
            Model model) {

        try {
            // ИСПРАВЛЕНО: Передаем правильное количество параметров
            List<Film> films = filmService.searchFilmsWithFilters(
                    title,
                    null, // genreId - передаем null, так как у нас нет этого параметра в запросе
                    year,
                    director,
                    actor,
                    sortBy
            );

            model.addAttribute("films", films);
            model.addAttribute("title", "Результаты фильтрации");
            model.addAttribute("showFilters", true);

            // Сохраняем параметры фильтрации для отображения в форме
            model.addAttribute("filterTitle", title);
            model.addAttribute("filterYear", year);
            model.addAttribute("filterDirector", director);
            model.addAttribute("filterActor", actor);
            model.addAttribute("filterSortBy", sortBy);

            return "films";
        } catch (Exception e) {
            e.printStackTrace();
            model.addAttribute("error", "Ошибка фильтрации");
            model.addAttribute("showFilters", true);
            return "films";
        }
    }

    // ДОБАВЛЕНО: Альтернативный метод фильтрации без genreId
    @GetMapping("/filter-simple")
    public String filterFilmsSimple(
            @RequestParam(required = false) String title,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) String director,
            @RequestParam(required = false) String actor,
            @RequestParam(required = false) String sortBy,
            Model model) {

        try {
            // Используем существующий метод getAllFilms и фильтруем на стороне Java
            List<Film> films = filmService.getAllFilms();

            // Фильтрация по названию
            if (title != null && !title.isEmpty()) {
                films = films.stream()
                        .filter(f -> f.getTitle() != null &&
                                f.getTitle().toLowerCase().contains(title.toLowerCase()))
                        .collect(Collectors.toList());
            }

            // Фильтрация по году
            if (year != null) {
                films = films.stream()
                        .filter(f -> f.getYearRelease() != null && f.getYearRelease().equals(year))
                        .collect(Collectors.toList());
            }

            // Фильтрация по режиссеру
            if (director != null && !director.isEmpty()) {
                films = films.stream()
                        .filter(f -> f.getDirector() != null &&
                                f.getDirector().getFullName() != null &&
                                f.getDirector().getFullName().toLowerCase().contains(director.toLowerCase()))
                        .collect(Collectors.toList());
            }

            // Фильтрация по актеру
            if (actor != null && !actor.isEmpty()) {
                films = films.stream()
                        .filter(f -> f.getActors() != null &&
                                f.getActors().stream()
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

            model.addAttribute("films", films);
            model.addAttribute("title", "Результаты фильтрации");
            model.addAttribute("showFilters", true);

            // Сохраняем параметры фильтрации для отображения в форме
            model.addAttribute("filterTitle", title);
            model.addAttribute("filterYear", year);
            model.addAttribute("filterDirector", director);
            model.addAttribute("filterActor", actor);
            model.addAttribute("filterSortBy", sortBy);

            return "films";
        } catch (Exception e) {
            e.printStackTrace();
            model.addAttribute("error", "Ошибка фильтрации");
            model.addAttribute("showFilters", true);
            return "films";
        }
    }

    // ДОБАВЛЕНО: Обработка ошибок
    @ExceptionHandler(Exception.class)
    public String handleException(Exception e, Model model) {
        e.printStackTrace();
        model.addAttribute("error", "Произошла ошибка: " + e.getMessage());
        return "error";
    }
}