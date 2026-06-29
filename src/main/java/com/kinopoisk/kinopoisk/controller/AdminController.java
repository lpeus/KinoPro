package com.kinopoisk.kinopoisk.controller;

import com.kinopoisk.kinopoisk.model.*;
import com.kinopoisk.kinopoisk.service.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import jakarta.servlet.http.HttpSession;

import java.util.List;
import java.util.ArrayList;
import java.util.Optional;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/admin")
public class AdminController {
    private final UserService userService;
    private final FilmService filmService;
    private final ReviewService reviewService;
    private final ViewingHistoryService viewingHistoryService;
    private final GenreService genreService;
    private final ActorService actorService;
    private final DirectorService directorService;

    public AdminController(UserService userService,
                           FilmService filmService,
                           ReviewService reviewService,
                           ViewingHistoryService viewingHistoryService,
                           GenreService genreService,
                           ActorService actorService,
                           DirectorService directorService) {
        this.userService = userService;
        this.filmService = filmService;
        this.reviewService = reviewService;
        this.viewingHistoryService = viewingHistoryService;
        this.genreService = genreService;
        this.actorService = actorService;
        this.directorService = directorService;
    }

    /**
     * Проверка прав администратора
     */
    private boolean isAdmin(HttpSession session) {
        User user = (User) session.getAttribute("user");
        return user != null && user.isAdmin();
    }

    /**
     * Панель администратора - дашборд
     */
    @GetMapping("/dashboard")
    public String adminDashboard(HttpSession session, Model model) {
        if (!isAdmin(session)) {
            return "redirect:/user/login";
        }

        try {
            // Статистика
            List<User> allUsers = userService.getAllUsers();
            List<Film> allFilms = filmService.getAllFilms();
            List<Review> pendingReviews = reviewService.getPendingReviews();
            List<Review> allReviews = reviewService.getAllReviews();

            long activeSubscriptions = allUsers.stream()
                    .filter(User::isSubscriptionActive)
                    .count();

            long totalReviews = allReviews != null ? allReviews.size() : 0;

            model.addAttribute("totalUsers", allUsers != null ? allUsers.size() : 0);
            model.addAttribute("totalFilms", allFilms != null ? allFilms.size() : 0);
            model.addAttribute("activeSubscriptions", activeSubscriptions);
            model.addAttribute("pendingReviews", pendingReviews != null ? pendingReviews.size() : 0);
            model.addAttribute("totalReviews", totalReviews);
            model.addAttribute("title", "Панель администратора");

        } catch (Exception e) {
            e.printStackTrace();
            model.addAttribute("error", "Ошибка загрузки статистики");
        }

        return "admin/dashboard";
    }

    /**
     * Управление фильмами
     */
    @GetMapping("/films")
    public String manageFilms(HttpSession session, Model model) {
        if (!isAdmin(session)) {
            return "redirect:/user/login";
        }

        try {
            List<Film> films = filmService.getAllFilms();
            model.addAttribute("films", films);
            model.addAttribute("title", "Управление фильмами");
        } catch (Exception e) {
            e.printStackTrace();
            model.addAttribute("error", "Ошибка загрузки фильмов");
        }

        return "admin/films";
    }

    /**
     * Форма добавления фильма
     */
    @GetMapping("/films/add")
    public String showAddFilmForm(HttpSession session, Model model) {
        if (!isAdmin(session)) {
            return "redirect:/user/login";
        }

        try {
            model.addAttribute("film", new Film());
            model.addAttribute("genres", filmService.getAllGenres());
            model.addAttribute("actors", filmService.getAllActors());
            model.addAttribute("directors", filmService.getAllDirectors());
            model.addAttribute("selectedGenreIds", new ArrayList<Integer>());
            model.addAttribute("selectedActorIds", new ArrayList<Integer>());
            model.addAttribute("title", "Добавить фильм");
            model.addAttribute("isEdit", false);
            return "admin/film-form";
        } catch (Exception e) {
            e.printStackTrace();
            return "redirect:/admin/films";
        }
    }

    /**
     * Сохранение фильма (добавление и редактирование)
     */
    @PostMapping("/films/save")
    public String saveFilm(@RequestParam(value = "id", required = false) Integer filmId,
                           @RequestParam String title,
                           @RequestParam(required = false) Integer yearRelease,
                           @RequestParam(required = false) Integer age,
                           @RequestParam(required = false) Double rating,
                           @RequestParam(required = false) String description,
                           @RequestParam(required = false) String image,
                           @RequestParam(required = false) String time,
                           @RequestParam(value = "genreIds", required = false) List<Integer> genreIds,
                           @RequestParam(value = "actorIds", required = false) List<Integer> actorIds,
                           @RequestParam(value = "directorId", required = false) Integer directorId,
                           HttpSession session,
                           RedirectAttributes redirectAttributes) {
        if (!isAdmin(session)) {
            return "redirect:/user/login";
        }

        try {
            Film film;
            if (filmId != null && filmId > 0) {
                // Редактирование существующего фильма
                film = filmService.getFilmById(filmId);
                if (film == null) {
                    redirectAttributes.addFlashAttribute("error", "Фильм не найден");
                    return "redirect:/admin/films";
                }
                // Обновляем поля
                film.setTitle(title);
                if (yearRelease != null) film.setYearRelease(yearRelease);
                if (age != null) film.setAge(age);
                if (rating != null) film.setRating(rating);
                if (description != null) film.setDescription(description);
                if (image != null && !image.trim().isEmpty()) film.setImage(image);
                // Время обрабатываем как строку, не конвертируем в Time
            } else {
                // Создание нового фильма
                film = new Film();
                film.setTitle(title);
                film.setYearRelease(yearRelease);
                film.setAge(age);
                film.setRating(rating);
                film.setDescription(description);
                if (image != null && !image.trim().isEmpty()) film.setImage(image);
                // Время обрабатываем как строку, не конвертируем в Time
            }

            // Находим режиссера по ID
            if (directorId != null) {
                List<Director> allDirectors = filmService.getAllDirectors();
                Optional<Director> directorOpt = allDirectors.stream()
                        .filter(d -> d.getId().equals(directorId))
                        .findFirst();

                if (directorOpt.isPresent()) {
                    film.setDirector(directorOpt.get());
                } else {
                    redirectAttributes.addFlashAttribute("error", "Режиссер не найден");
                    return "redirect:/admin/films";
                }
            }

            if (filmId == null || filmId == 0) {
                // Добавление нового фильма
                filmService.addFilm(film, genreIds, actorIds);
                redirectAttributes.addFlashAttribute("success", "Фильм успешно добавлен");
            } else {
                // Редактирование существующего фильма
                filmService.updateFilm(film, genreIds, actorIds);
                redirectAttributes.addFlashAttribute("success", "Фильм успешно обновлен");
            }
        } catch (Exception e) {
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("error", "Ошибка при сохранении фильма: " + e.getMessage());
        }

        return "redirect:/admin/films";
    }

    /**
     * Форма редактирования фильма
     */
    @GetMapping("/films/edit/{id}")
    public String showEditFilmForm(@PathVariable Integer id,
                                   HttpSession session,
                                   Model model,
                                   RedirectAttributes redirectAttributes) {
        if (!isAdmin(session)) {
            return "redirect:/user/login";
        }

        try {
            Film film = filmService.getFilmById(id);
            if (film == null) {
                redirectAttributes.addFlashAttribute("error", "Фильм не найден");
                return "redirect:/admin/films";
            }

            // Получаем ID выбранных жанров и актеров
            List<Integer> selectedGenreIds = film.getGenres() != null ?
                    film.getGenres().stream().map(Genre::getId).collect(Collectors.toList()) :
                    new ArrayList<>();
            List<Integer> selectedActorIds = film.getActors() != null ?
                    film.getActors().stream().map(Actor::getId).collect(Collectors.toList()) :
                    new ArrayList<>();

            model.addAttribute("film", film);
            model.addAttribute("genres", filmService.getAllGenres());
            model.addAttribute("actors", filmService.getAllActors());
            model.addAttribute("directors", filmService.getAllDirectors());
            model.addAttribute("selectedGenreIds", selectedGenreIds);
            model.addAttribute("selectedActorIds", selectedActorIds);
            model.addAttribute("title", "Редактировать фильм");
            model.addAttribute("isEdit", true);
            return "admin/film-form";
        } catch (Exception e) {
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("error", "Ошибка при загрузке фильма");
            return "redirect:/admin/films";
        }
    }

    /**
     * Удаление фильма
     */
    @PostMapping("/films/delete")
    public String deleteFilm(@RequestParam Integer filmId,
                             HttpSession session,
                             RedirectAttributes redirectAttributes) {
        if (!isAdmin(session)) {
            return "redirect:/user/login";
        }

        try {
            filmService.deleteFilm(filmId);
            redirectAttributes.addFlashAttribute("success", "Фильм успешно удален");
        } catch (Exception e) {
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("error", "Ошибка при удалении фильма: " + e.getMessage());
        }

        return "redirect:/admin/films";
    }

    /**
     * Управление пользователями
     */
    @GetMapping("/users")
    public String manageUsers(HttpSession session, Model model) {
        if (!isAdmin(session)) {
            return "redirect:/user/login";
        }

        try {
            List<User> users = userService.getAllUsers();
            model.addAttribute("users", users);
            model.addAttribute("title", "Управление пользователями");
        } catch (Exception e) {
            e.printStackTrace();
            model.addAttribute("error", "Ошибка загрузки пользователей");
        }

        return "admin/users";
    }

    /**
     * Блокировка пользователя
     */
    @PostMapping("/users/block")
    public String blockUser(@RequestParam Integer userId,
                            HttpSession session,
                            RedirectAttributes redirectAttributes) {
        if (!isAdmin(session)) {
            return "redirect:/user/login";
        }

        try {
            userService.blockUser(userId);
            redirectAttributes.addFlashAttribute("success", "Пользователь успешно заблокирован");
        } catch (Exception e) {
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("error", "Ошибка при блокировке пользователя");
        }

        return "redirect:/admin/users";
    }

    /**
     * Разблокировка пользователя
     */
    @PostMapping("/users/unblock")
    public String unblockUser(@RequestParam Integer userId,
                              HttpSession session,
                              RedirectAttributes redirectAttributes) {
        if (!isAdmin(session)) {
            return "redirect:/user/login";
        }

        try {
            userService.unblockUser(userId);
            redirectAttributes.addFlashAttribute("success", "Пользователь успешно разблокирован");
        } catch (Exception e) {
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("error", "Ошибка при разблокировке пользователя");
        }

        return "redirect:/admin/users";
    }

    /**
     * Модерация отзывов (по умолчанию показываем на модерации)
     */
    @GetMapping("/reviews")
    public String moderateReviews(HttpSession session, Model model) {
        if (!isAdmin(session)) {
            return "redirect:/user/login";
        }

        try {
            System.out.println("=== AdminController: Loading pending reviews ===");

            // Получаем отзывы на модерации
            List<Review> pendingReviews = reviewService.getPendingReviews();
            System.out.println("Service returned " + (pendingReviews != null ? pendingReviews.size() : "null") + " pending reviews");

            // Получаем статистику
            List<Review> allReviews = reviewService.getAllReviews();
            System.out.println("Service returned " + (allReviews != null ? allReviews.size() : "null") + " total reviews");

            long pendingCount = pendingReviews != null ? pendingReviews.size() : 0;
            long approvedCount = 0;
            long rejectedCount = 0;
            long totalCount = allReviews != null ? allReviews.size() : 0;

            if (allReviews != null) {
                for (Review review : allReviews) {
                    if (review != null && review.getStatus() != null) {
                        if ("APPROVED".equals(review.getStatus())) {
                            approvedCount++;
                        } else if ("REJECTED".equals(review.getStatus())) {
                            rejectedCount++;
                        }
                    }
                }
            }

            System.out.println("Statistics - Pending: " + pendingCount +
                    ", Approved: " + approvedCount +
                    ", Rejected: " + rejectedCount +
                    ", Total: " + totalCount);

            // Добавляем атрибуты в модель
            model.addAttribute("reviews", pendingReviews != null ? pendingReviews : new ArrayList<>());
            model.addAttribute("pendingCount", pendingCount);
            model.addAttribute("approvedCount", approvedCount);
            model.addAttribute("rejectedCount", rejectedCount);
            model.addAttribute("totalCount", totalCount);
            model.addAttribute("currentStatus", "pending");
            model.addAttribute("title", "Модерация отзывов");

            System.out.println("=== AdminController: Successfully loaded reviews ===");

        } catch (Exception e) {
            System.err.println("=== AdminController ERROR: Failed to load pending reviews ===");
            e.printStackTrace();
            model.addAttribute("error", "Ошибка загрузки отзывов: " + e.getMessage());
            model.addAttribute("reviews", new ArrayList<>());
            model.addAttribute("pendingCount", 0);
            model.addAttribute("approvedCount", 0);
            model.addAttribute("rejectedCount", 0);
            model.addAttribute("totalCount", 0);
            model.addAttribute("currentStatus", "pending");
        }

        return "admin/reviews";
    }

    /**
     * Все отзывы
     */
    @GetMapping("/reviews/all")
    public String allReviews(HttpSession session, Model model) {
        if (!isAdmin(session)) {
            return "redirect:/user/login";
        }

        try {
            System.out.println("=== AdminController: Loading all reviews ===");

            List<Review> allReviews = reviewService.getAllReviews();
            System.out.println("Service returned " + (allReviews != null ? allReviews.size() : "null") + " total reviews");

            if (allReviews == null) {
                allReviews = new ArrayList<>();
            }

            // Статистика
            long pendingCount = 0;
            long approvedCount = 0;
            long rejectedCount = 0;

            for (Review review : allReviews) {
                if (review != null && review.getStatus() != null) {
                    switch (review.getStatus()) {
                        case "PENDING":
                            pendingCount++;
                            break;
                        case "APPROVED":
                            approvedCount++;
                            break;
                        case "REJECTED":
                            rejectedCount++;
                            break;
                    }
                }
            }

            System.out.println("Statistics for all reviews - Pending: " + pendingCount +
                    ", Approved: " + approvedCount +
                    ", Rejected: " + rejectedCount);

            model.addAttribute("reviews", allReviews);
            model.addAttribute("pendingCount", pendingCount);
            model.addAttribute("approvedCount", approvedCount);
            model.addAttribute("rejectedCount", rejectedCount);
            model.addAttribute("totalCount", allReviews.size());
            model.addAttribute("currentStatus", "all");
            model.addAttribute("title", "Все отзывы");

            System.out.println("=== AdminController: Successfully loaded all reviews ===");

        } catch (Exception e) {
            System.err.println("=== AdminController ERROR: Failed to load all reviews ===");
            e.printStackTrace();
            model.addAttribute("error", "Ошибка при загрузке всех отзывов: " + e.getMessage());
            model.addAttribute("reviews", new ArrayList<>());
            model.addAttribute("pendingCount", 0);
            model.addAttribute("approvedCount", 0);
            model.addAttribute("rejectedCount", 0);
            model.addAttribute("totalCount", 0);
            model.addAttribute("currentStatus", "all");
        }

        return "admin/reviews";
    }

    /**
     * Одобрить отзыв
     */
    @PostMapping("/reviews/approve")
    public String approveReview(@RequestParam Integer reviewId,
                                HttpSession session,
                                RedirectAttributes redirectAttributes) {
        if (!isAdmin(session)) {
            return "redirect:/user/login";
        }

        try {
            System.out.println("=== AdminController: Approving review " + reviewId + " ===");

            Review review = reviewService.getReviewById(reviewId);
            if (review == null) {
                redirectAttributes.addFlashAttribute("error", "Отзыв не найден");
                return "redirect:/admin/reviews";
            }

            boolean success = reviewService.approveReview(reviewId);
            if (success) {
                redirectAttributes.addFlashAttribute("success", "Отзыв успешно одобрен");
            } else {
                redirectAttributes.addFlashAttribute("error", "Ошибка при одобрении отзыва");
            }
        } catch (Exception e) {
            System.err.println("=== AdminController ERROR: Failed to approve review " + reviewId + " ===");
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("error", "Ошибка при одобрении отзыва: " + e.getMessage());
        }

        return "redirect:/admin/reviews";
    }

    /**
     * Отклонить отзыв
     */
    @PostMapping("/reviews/reject")
    public String rejectReview(@RequestParam Integer reviewId,
                               HttpSession session,
                               RedirectAttributes redirectAttributes) {
        if (!isAdmin(session)) {
            return "redirect:/user/login";
        }

        try {
            System.out.println("=== AdminController: Rejecting review " + reviewId + " ===");

            Review review = reviewService.getReviewById(reviewId);
            if (review == null) {
                redirectAttributes.addFlashAttribute("error", "Отзыв не найден");
                return "redirect:/admin/reviews";
            }

            boolean success = reviewService.rejectReview(reviewId);
            if (success) {
                redirectAttributes.addFlashAttribute("success", "Отзыв успешно отклонен");
            } else {
                redirectAttributes.addFlashAttribute("error", "Ошибка при отклонении отзыва");
            }
        } catch (Exception e) {
            System.err.println("=== AdminController ERROR: Failed to reject review " + reviewId + " ===");
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("error", "Ошибка при отклонении отзыва: " + e.getMessage());
        }

        return "redirect:/admin/reviews";
    }

    /**
     * Удалить отзыв
     */
    @PostMapping("/reviews/delete")
    public String deleteReview(@RequestParam Integer reviewId,
                               HttpSession session,
                               RedirectAttributes redirectAttributes) {
        if (!isAdmin(session)) {
            return "redirect:/user/login";
        }

        try {
            System.out.println("=== AdminController: Deleting review " + reviewId + " ===");

            boolean success = reviewService.deleteReview(reviewId);
            if (success) {
                redirectAttributes.addFlashAttribute("success", "Отзыв успешно удален");
            } else {
                redirectAttributes.addFlashAttribute("error", "Ошибка при удалении отзыва");
            }
        } catch (Exception e) {
            System.err.println("=== AdminController ERROR: Failed to delete review " + reviewId + " ===");
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("error", "Ошибка при удалении отзыва: " + e.getMessage());
        }

        return "redirect:/admin/reviews";
    }

    /**
     * Управление контентом (жанры, актеры, режиссеры)
     */
    @GetMapping("/content")
    public String manageContent(HttpSession session, Model model) {
        if (!isAdmin(session)) {
            return "redirect:/user/login";
        }

        try {
            // Получаем статистику по контенту
            List<Genre> genres = genreService.getAllGenres();
            List<Actor> actors = actorService.getAllActors();
            List<Director> directors = directorService.getAllDirectors();

            model.addAttribute("genres", genres);
            model.addAttribute("actors", actors);
            model.addAttribute("directors", directors);
            model.addAttribute("title", "Управление контентом");
        } catch (Exception e) {
            e.printStackTrace();
            model.addAttribute("error", "Ошибка загрузки данных контента");
        }

        return "admin/content";
    }

    /**
     * Добавление жанра
     */
    @PostMapping("/content/genres/add")
    public String addGenre(@RequestParam String title,
                           HttpSession session,
                           RedirectAttributes redirectAttributes) {
        if (!isAdmin(session)) {
            return "redirect:/user/login";
        }

        try {
            genreService.addGenre(title);
            redirectAttributes.addFlashAttribute("success", "Жанр успешно добавлен");
        } catch (Exception e) {
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("error", "Ошибка при добавлении жанра: " + e.getMessage());
        }

        return "redirect:/admin/content";
    }

    /**
     * Добавление актера
     */
    @PostMapping("/content/actors/add")
    public String addActor(@RequestParam String fullName,
                           HttpSession session,
                           RedirectAttributes redirectAttributes) {
        if (!isAdmin(session)) {
            return "redirect:/user/login";
        }

        try {
            actorService.addActor(fullName);
            redirectAttributes.addFlashAttribute("success", "Актер успешно добавлен");
        } catch (Exception e) {
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("error", "Ошибка при добавлении актера: " + e.getMessage());
        }

        return "redirect:/admin/content";
    }

    /**
     * Добавление режиссера
     */
    @PostMapping("/content/directors/add")
    public String addDirector(@RequestParam String fullName,
                              HttpSession session,
                              RedirectAttributes redirectAttributes) {
        if (!isAdmin(session)) {
            return "redirect:/user/login";
        }

        try {
            directorService.addDirector(fullName);
            redirectAttributes.addFlashAttribute("success", "Режиссер успешно добавлен");
        } catch (Exception e) {
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("error", "Ошибка при добавлении режиссера: " + e.getMessage());
        }

        return "redirect:/admin/content";
    }

    /**
     * Удаление жанра
     */
    @PostMapping("/content/genres/delete")
    public String deleteGenre(@RequestParam Integer genreId,
                              HttpSession session,
                              RedirectAttributes redirectAttributes) {
        if (!isAdmin(session)) {
            return "redirect:/user/login";
        }

        try {
            genreService.deleteGenre(genreId);
            redirectAttributes.addFlashAttribute("success", "Жанр успешно удален");
        } catch (Exception e) {
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("error", "Ошибка при удалении жанра: " + e.getMessage());
        }

        return "redirect:/admin/content";
    }

    /**
     * Удаление актера
     */
    @PostMapping("/content/actors/delete")
    public String deleteActor(@RequestParam Integer actorId,
                              HttpSession session,
                              RedirectAttributes redirectAttributes) {
        if (!isAdmin(session)) {
            return "redirect:/user/login";
        }

        try {
            actorService.deleteActor(actorId);
            redirectAttributes.addFlashAttribute("success", "Актер успешно удален");
        } catch (Exception e) {
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("error", "Ошибка при удалении актера: " + e.getMessage());
        }

        return "redirect:/admin/content";
    }

    /**
     * Удаление режиссера
     */
    @PostMapping("/content/directors/delete")
    public String deleteDirector(@RequestParam Integer directorId,
                                 HttpSession session,
                                 RedirectAttributes redirectAttributes) {
        if (!isAdmin(session)) {
            return "redirect:/user/login";
        }

        try {
            directorService.deleteDirector(directorId);
            redirectAttributes.addFlashAttribute("success", "Режиссер успешно удален");
        } catch (Exception e) {
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("error", "Ошибка при удалении режиссера: " + e.getMessage());
        }

        return "redirect:/admin/content";
    }
}