package com.kinopoisk.kinopoisk.controller;

import com.kinopoisk.kinopoisk.model.User;
import com.kinopoisk.kinopoisk.model.UserFilm;
import com.kinopoisk.kinopoisk.model.Review;
import com.kinopoisk.kinopoisk.service.UserService;
import com.kinopoisk.kinopoisk.service.ViewingHistoryService;
import com.kinopoisk.kinopoisk.service.ReviewService;
import com.kinopoisk.kinopoisk.service.FilmService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.servlet.http.HttpSession;
import java.util.ArrayList;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/user")
public class UserController {
    private final UserService userService;
    private final ViewingHistoryService viewingHistoryService;
    private final ReviewService reviewService;
    private final FilmService filmService;

    public UserController(UserService userService,
                          ViewingHistoryService viewingHistoryService,
                          ReviewService reviewService,
                          FilmService filmService) {
        this.userService = userService;
        this.viewingHistoryService = viewingHistoryService;
        this.reviewService = reviewService;
        this.filmService = filmService;
    }

    // ==================== АУТЕНТИФИКАЦИЯ И РЕГИСТРАЦИЯ ====================

    /**
     * Показать форму входа
     */
    @GetMapping("/login")
    public String showLoginForm(HttpSession session, Model model) {
        if (session.getAttribute("user") != null) {
            return "redirect:/user/profile";
        }
        model.addAttribute("title", "Вход в систему");
        return "login";
    }

    /**
     * Обработка входа пользователя
     */
    @PostMapping("/login")
    public String login(@RequestParam String login,
                        @RequestParam String password,
                        HttpSession session,
                        Model model,
                        RedirectAttributes redirectAttributes) {
        try {
            User user = userService.authenticate(login, password);
            if (user != null) {
                session.setAttribute("user", user);
                redirectAttributes.addFlashAttribute("success", "Добро пожаловать, " + login + "!");

                if (user.isAdmin()) {
                    return "redirect:/admin/dashboard";
                }
                return "redirect:/films";
            } else {
                model.addAttribute("error", "Неверный логин или пароль");
                return "login";
            }
        } catch (Exception e) {
            model.addAttribute("error", "Ошибка при входе");
            return "login";
        }
    }

    /**
     * Показать форму регистрации
     */
    @GetMapping("/register")
    public String showRegisterForm(HttpSession session, Model model) {
        if (session.getAttribute("user") != null) {
            return "redirect:/user/profile";
        }
        model.addAttribute("user", new User());
        model.addAttribute("title", "Регистрация");
        return "register";
    }

    /**
     * Обработка регистрации пользователя
     */
    @PostMapping("/register")
    public String register(@ModelAttribute User user,
                           @RequestParam String confirmPassword,
                           Model model,
                           RedirectAttributes redirectAttributes) {
        try {
            if (!user.getPassword().equals(confirmPassword)) {
                model.addAttribute("error", "Пароли не совпадают");
                return "register";
            }

            boolean success = userService.register(user);
            if (success) {
                redirectAttributes.addFlashAttribute("success", "Регистрация успешна! Войдите в систему.");
                return "redirect:/user/login";
            } else {
                model.addAttribute("error", "Пользователь уже существует");
                return "register";
            }
        } catch (Exception e) {
            model.addAttribute("error", "Ошибка регистрации");
            return "register";
        }
    }

    /**
     * Выход пользователя
     */
    @PostMapping("/logout")
    public String logoutPost(HttpSession session, RedirectAttributes redirectAttributes) {
        session.invalidate();
        redirectAttributes.addFlashAttribute("success", "Вы успешно вышли из системы");
        return "redirect:/";
    }

    @GetMapping("/logout")
    public String logoutGet(HttpSession session, RedirectAttributes redirectAttributes) {
        session.invalidate();
        redirectAttributes.addFlashAttribute("success", "Вы успешно вышли из системы");
        return "redirect:/";
    }

    // ==================== ПРОФИЛЬ И ЛИЧНЫЙ КАБИНЕТ ====================

    /**
     * Главная страница профиля пользователя
     */
    @GetMapping("/profile")
    public String userProfile(HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/user/login";
        }

        try {
            // Получаем все данные пользователя
            List<UserFilm> userFilms = userService.getUserFilms(user.getId());
            List<Map<String, Object>> viewingHistory = viewingHistoryService.getViewingHistory(user.getId());

            // Разделяем фильмы по категориям
            List<UserFilm> watchedFilms = userService.getUserFilmsByCategory(user.getId(), 2); // Просмотрено
            List<UserFilm> plannedFilms = userService.getUserFilmsByCategory(user.getId(), 1); // Запланировано
            List<UserFilm> favoriteFilms = userService.getUserFilmsByCategory(user.getId(), 3); // Любимые

            // Проверяем на null
            if (userFilms == null) userFilms = new ArrayList<>();
            if (viewingHistory == null) viewingHistory = new ArrayList<>();
            if (watchedFilms == null) watchedFilms = new ArrayList<>();
            if (plannedFilms == null) plannedFilms = new ArrayList<>();
            if (favoriteFilms == null) favoriteFilms = new ArrayList<>();

            model.addAttribute("user", user);
            model.addAttribute("userFilms", userFilms);
            model.addAttribute("watchedFilms", watchedFilms);
            model.addAttribute("plannedFilms", plannedFilms);
            model.addAttribute("favoriteFilms", favoriteFilms);
            model.addAttribute("viewingHistory", viewingHistory);
            model.addAttribute("title", "Личный кабинет - " + user.getLogin());

            return "user-profile";
        } catch (Exception e) {
            e.printStackTrace();
            model.addAttribute("error", "Ошибка загрузки профиля: " + e.getMessage());
            model.addAttribute("user", user);
            model.addAttribute("userFilms", new ArrayList<>());
            model.addAttribute("watchedFilms", new ArrayList<>());
            model.addAttribute("plannedFilms", new ArrayList<>());
            model.addAttribute("favoriteFilms", new ArrayList<>());
            model.addAttribute("viewingHistory", new ArrayList<>());
            return "user-profile";
        }
    }

// ==================== РАБОТА С ОТЗЫВАМИ ====================

    /**
     * Страница с моими отзывами - УЛУЧШЕННЫЙ МЕТОД
     */
    // ==================== МОИ ОТЗЫВЫ ====================

    @GetMapping("/reviews")
    public String myReviews(HttpSession session, Model model, RedirectAttributes redirectAttributes) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            redirectAttributes.addFlashAttribute("error", "Пожалуйста, войдите в систему");
            return "redirect:/user/login";
        }

        try {
            // Получаем все отзывы текущего пользователя
            List<Review> reviews = reviewService.getUserReviews(user.getId());

            // Если вдруг null — защищаемся
            if (reviews == null) {
                reviews = new ArrayList<>();
            }

            // Считаем статистику для карточек в шаблоне
            long totalReviews = reviews.size();
            long approvedCount = reviews.stream().filter(r -> "APPROVED".equals(r.getStatus())).count();
            long pendingCount = reviews.stream().filter(r -> "PENDING".equals(r.getStatus())).count();
            long rejectedCount = reviews.stream().filter(r -> "REJECTED".equals(r.getStatus())).count();

            model.addAttribute("reviews", reviews);
            model.addAttribute("totalReviews", totalReviews);
            model.addAttribute("approvedCount", approvedCount);
            model.addAttribute("pendingCount", pendingCount);
            model.addAttribute("rejectedCount", rejectedCount);
            model.addAttribute("user", user);
            model.addAttribute("title", "Мои отзывы");

            return "user-reviews"; // → src/main/resources/templates/user-reviews.html

        } catch (Exception e) {
            e.printStackTrace();
            model.addAttribute("error", "Не удалось загрузить отзывы: " + e.getMessage());
            return "user-reviews";
        }
    }

    /**
     * Удаление отзыва - ЗАМЕНЕННЫЙ МЕТОД
     */
    @PostMapping("/reviews/delete")
    public String deleteReview(@RequestParam Integer reviewId,
                               HttpSession session,
                               RedirectAttributes redirectAttributes) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/user/login";
        }

        try {
            // Проверяем, что отзыв принадлежит пользователю
            Review review = reviewService.getReviewById(reviewId);
            if (review == null || !review.getUserId().equals(user.getId())) {
                redirectAttributes.addFlashAttribute("error", "Отзыв не найден или у вас нет прав для его удаления");
                return "redirect:/user/reviews";
            }

            boolean success = reviewService.deleteReview(reviewId);
            if (success) {
                redirectAttributes.addFlashAttribute("success", "Отзыв успешно удален");
            } else {
                redirectAttributes.addFlashAttribute("error", "Ошибка при удалении отзыва");
            }
        } catch (Exception e) {
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("error", "Ошибка при удалении отзыва: " + e.getMessage());
        }

        return "redirect:/user/reviews";
    }

    /**
     * Форма редактирования отзыва - ЗАМЕНЕННЫЙ МЕТОД
     */
    @GetMapping("/reviews/edit/{reviewId}")
    public String editReviewForm(@PathVariable Integer reviewId,
                                 HttpSession session,
                                 Model model) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/user/login";
        }

        try {
            Review review = reviewService.getReviewById(reviewId);
            if (review == null || !review.getUserId().equals(user.getId())) {
                return "redirect:/user/reviews";
            }

            // Получаем название фильма, если его нет
            if (review.getFilmTitle() == null || review.getFilmTitle().isEmpty()) {
                String filmTitle = filmService.getFilmTitleById(review.getFilmId());
                review.setFilmTitle(filmTitle != null ? filmTitle : "Фильм #" + review.getFilmId());
            }

            model.addAttribute("review", review);
            model.addAttribute("user", user);
            model.addAttribute("title", "Редактирование отзыва");
            return "edit-review";
        } catch (Exception e) {
            e.printStackTrace();
            return "redirect:/user/reviews";
        }
    }

    /**
     * Обновление отзыва - ЗАМЕНЕННЫЙ МЕТОД
     */
    @PostMapping("/reviews/update")
    public String updateReview(@RequestParam Integer reviewId,
                               @RequestParam Integer rating,
                               @RequestParam String description,
                               HttpSession session,
                               RedirectAttributes redirectAttributes) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/user/login";
        }

        try {
            // Проверяем, что отзыв принадлежит пользователю
            Review review = reviewService.getReviewById(reviewId);
            if (review == null || !review.getUserId().equals(user.getId())) {
                redirectAttributes.addFlashAttribute("error", "Отзыв не найден или у вас нет прав для его редактирования");
                return "redirect:/user/reviews";
            }

            // Валидация данных
            if (rating < 1 || rating > 10) {
                redirectAttributes.addFlashAttribute("error", "Рейтинг должен быть от 1 до 10");
                return "redirect:/user/reviews/edit/" + reviewId;
            }

            if (description == null || description.trim().isEmpty()) {
                redirectAttributes.addFlashAttribute("error", "Описание отзыва не может быть пустым");
                return "redirect:/user/reviews/edit/" + reviewId;
            }

            if (description.trim().length() < 10) {
                redirectAttributes.addFlashAttribute("error", "Описание отзыва должно содержать минимум 10 символов");
                return "redirect:/user/reviews/edit/" + reviewId;
            }

            boolean success = reviewService.updateReview(reviewId, rating, description.trim());
            if (success) {
                redirectAttributes.addFlashAttribute("success", "Отзыв успешно обновлен и отправлен на модерацию");
            } else {
                redirectAttributes.addFlashAttribute("error", "Ошибка при обновлении отзыва");
            }
        } catch (Exception e) {
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("error", "Ошибка при обновлении отзыва: " + e.getMessage());
        }

        return "redirect:/user/reviews";
    }


// ==================== ПОДПИСКА ====================

    /**
     * Страница подписки - ЗАМЕНЕННЫЙ МЕТОД
     */
    @GetMapping("/subscription")
    public String showSubscriptionPage(HttpSession session,
                                       Model model,
                                       @RequestParam(value = "success", required = false) String success,
                                       @RequestParam(value = "error", required = false) String error,
                                       @RequestParam(value = "warning", required = false) String warning) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/user/login";
        }

        try {
            // Администраторам не нужна подписка
            if (user.isAdmin()) {
                model.addAttribute("warning", "Администраторам не требуется подписка");
                return "redirect:/user/profile";
            }

            // Обновляем данные пользователя из базы
            User updatedUser = userService.getUserWithSubscriptionDetails(user.getId());
            if (updatedUser != null) {
                session.setAttribute("user", updatedUser);
                user = updatedUser;
            }

            // Добавляем сообщения
            if (success != null) {
                model.addAttribute("success", success);
            }
            if (error != null) {
                model.addAttribute("error", error);
            }
            if (warning != null) {
                model.addAttribute("warning", warning);
            }

            // Получаем оставшееся время подписки
            if (user.getHasSubscription() != null && user.getHasSubscription() && user.getSubscriptionEnd() != null) {
                String remainingTime = userService.getSubscriptionRemainingTime(user.getId());
                model.addAttribute("remainingTime", remainingTime);
            }

            model.addAttribute("user", user);
            model.addAttribute("title", "Оформление подписки");
            return "subscription";
        } catch (Exception e) {
            e.printStackTrace();
            model.addAttribute("error", "Ошибка загрузки страницы подписки: " + e.getMessage());
            model.addAttribute("user", user);
            return "subscription";
        }
    }

    /**
     * Покупка подписки - ЗАМЕНЕННЫЙ МЕТОД
     */
    @PostMapping("/subscription/purchase")
    public String purchaseSubscription(HttpSession session, RedirectAttributes redirectAttributes) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/user/login";
        }

        // Администраторам не нужна подписка
        if (user.isAdmin()) {
            redirectAttributes.addFlashAttribute("warning", "Администраторам не требуется подписка");
            return "redirect:/user/profile";
        }

        try {
            boolean success = userService.purchaseSubscription(user.getId());
            if (success) {
                // Обновляем пользователя в сессии
                User updatedUser = userService.getUserWithSubscriptionDetails(user.getId());
                if (updatedUser != null) {
                    session.setAttribute("user", updatedUser);
                }
                redirectAttributes.addFlashAttribute("success",
                        "🎉 Поздравляем! Премиум подписка успешно оформлена на 1 месяц!");
            } else {
                redirectAttributes.addFlashAttribute("error",
                        "Ошибка при оформлении подписки. Пожалуйста, попробуйте позже.");
            }
        } catch (Exception e) {
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("error",
                    "Ошибка при оформлении подписки: " + e.getMessage());
        }

        return "redirect:/user/subscription";
    }

    /**
     * Отмена подписки - ЗАМЕНЕННЫЙ МЕТОД
     */
    @PostMapping("/subscription/cancel")
    public String cancelSubscription(HttpSession session, RedirectAttributes redirectAttributes) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/user/login";
        }

        // Администраторам не нужна подписка
        if (user.isAdmin()) {
            redirectAttributes.addFlashAttribute("warning", "Администраторам не требуется подписка");
            return "redirect:/user/profile";
        }

        try {
            boolean success = userService.cancelSubscription(user.getId());
            if (success) {
                // Обновляем пользователя в сессии
                User updatedUser = userService.getUserWithSubscriptionDetails(user.getId());
                if (updatedUser != null) {
                    session.setAttribute("user", updatedUser);
                }

                redirectAttributes.addFlashAttribute("success",
                        "Подписка успешно отменена. Доступ к премиум-контенту прекращен.");
            } else {
                redirectAttributes.addFlashAttribute("error",
                        "Ошибка при отмене подписки. Пожалуйста, попробуйте позже.");
            }
        } catch (Exception e) {
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("error",
                    "Ошибка при отмене подписки: " + e.getMessage());
        }

        return "redirect:/user/subscription";
    }


    // ==================== РАБОТА СО СПИСКАМИ ФИЛЬМОВ ====================

    /**
     * Добавить фильм в список "Запланировано"
     */
    @PostMapping("/add-to-watchlist")
    public String addToWatchlist(@RequestParam Integer filmId,
                                 HttpSession session,
                                 RedirectAttributes redirectAttributes) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            redirectAttributes.addFlashAttribute("error", "Для добавления в список необходимо войти в систему");
            return "redirect:/user/login";
        }

        // Проверяем, не администратор ли это
        if (user.isAdmin()) {
            redirectAttributes.addFlashAttribute("warning", "Администраторы не могут добавлять фильмы в личные списки");
            return "redirect:/films/" + filmId;
        }

        try {
            // Проверяем, не добавлен ли уже фильм
            if (userService.isFilmInUserList(user.getId(), filmId)) {
                redirectAttributes.addFlashAttribute("warning", "Этот фильм уже есть в вашем списке");
            } else {
                userService.addFilmToWatchlist(user.getId(), filmId);
                redirectAttributes.addFlashAttribute("success", "Фильм добавлен в запланированные");
            }
        } catch (Exception e) {
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("error", "Ошибка при добавлении в список: " + e.getMessage());
        }

        return "redirect:/films/" + filmId;
    }

    /**
     * Пометить фильм как просмотренный
     */
    @PostMapping("/mark-as-watched")
    public String markAsWatched(@RequestParam Integer filmId,
                                HttpSession session,
                                RedirectAttributes redirectAttributes) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            redirectAttributes.addFlashAttribute("error", "Для добавления в список необходимо войти в систему");
            return "redirect:/user/login";
        }

        // Проверяем, не администратор ли это
        if (user.isAdmin()) {
            redirectAttributes.addFlashAttribute("warning", "Администраторы не могут добавлять фильмы в личные списки");
            return "redirect:/films/" + filmId;
        }

        try {
            userService.markFilmAsWatched(user.getId(), filmId);
            redirectAttributes.addFlashAttribute("success", "Фильм добавлен в просмотренные");
        } catch (Exception e) {
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("error", "Ошибка при добавлении в список: " + e.getMessage());
        }

        return "redirect:/films/" + filmId;
    }

    /**
     * Добавить фильм в список "Любимые"
     */
    @PostMapping("/add-to-favorites")
    public String addToFavorites(@RequestParam Integer filmId,
                                 HttpSession session,
                                 RedirectAttributes redirectAttributes) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            redirectAttributes.addFlashAttribute("error", "Для добавления в список необходимо войти в систему");
            return "redirect:/user/login";
        }

        // Проверяем, не администратор ли это
        if (user.isAdmin()) {
            redirectAttributes.addFlashAttribute("warning", "Администраторы не могут добавлять фильмы в личные списки");
            return "redirect:/films/" + filmId;
        }

        try {
            userService.addFilmToFavorites(user.getId(), filmId);
            redirectAttributes.addFlashAttribute("success", "Фильм добавлен в любимые");
        } catch (Exception e) {
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("error", "Ошибка при добавлении в список: " + e.getMessage());
        }

        return "redirect:/films/" + filmId;
    }

    /**
     * Удалить фильм из списка пользователя
     */
    @PostMapping("/remove-from-list")
    public String removeFromList(@RequestParam Integer filmId,
                                 HttpSession session,
                                 RedirectAttributes redirectAttributes) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/user/login";
        }

        // Проверяем, не администратор ли это
        if (user.isAdmin()) {
            redirectAttributes.addFlashAttribute("warning", "Администраторы не могут управлять личными списками");
            return "redirect:/user/profile";
        }

        try {
            userService.removeFilmFromList(user.getId(), filmId);
            redirectAttributes.addFlashAttribute("success", "Фильм удален из вашего списка");
        } catch (Exception e) {
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("error", "Ошибка при удалении из списка: " + e.getMessage());
        }

        return "redirect:/user/profile";
    }


    // ==================== ДОПОЛНИТЕЛЬНЫЕ ФУНКЦИИ ====================

    /**
     * Управление списками фильмов
     */
    @GetMapping("/lists")
    public String manageLists(HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/user/login";
        }

        try {
            // Получаем фильмы по категориям
            List<UserFilm> watchedFilms = userService.getUserFilmsByCategory(user.getId(), 2);
            List<UserFilm> plannedFilms = userService.getUserFilmsByCategory(user.getId(), 1);
            List<UserFilm> favoriteFilms = userService.getUserFilmsByCategory(user.getId(), 3);

            model.addAttribute("user", user);
            model.addAttribute("watchedFilms", watchedFilms);
            model.addAttribute("plannedFilms", plannedFilms);
            model.addAttribute("favoriteFilms", favoriteFilms);
            model.addAttribute("title", "Управление списками фильмов");

            return "user-lists";
        } catch (Exception e) {
            e.printStackTrace();
            model.addAttribute("error", "Ошибка загрузки списков: " + e.getMessage());
            model.addAttribute("user", user);
            return "user-lists";
        }
    }

    /**
     * История просмотров
     */
    @GetMapping("/history")
    public String viewingHistory(HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/user/login";
        }

        try {
            List<Map<String, Object>> viewingHistory = viewingHistoryService.getViewingHistory(user.getId());
            model.addAttribute("viewingHistory", viewingHistory);
            model.addAttribute("user", user);
            model.addAttribute("title", "История просмотров");

            // Статистика просмотров
            int totalViews = viewingHistory.size();
            int totalDuration = viewingHistory.stream()
                    .mapToInt(entry -> {
                        Object duration = entry.get("Duration");
                        return duration != null ? (Integer) duration : 0;
                    })
                    .sum();

            model.addAttribute("totalViews", totalViews);
            model.addAttribute("totalDuration", totalDuration);
            model.addAttribute("averageDuration", totalViews > 0 ? totalDuration / totalViews : 0);

            return "viewing-history";
        } catch (Exception e) {
            e.printStackTrace();
            model.addAttribute("error", "Ошибка загрузки истории просмотров: " + e.getMessage());
            model.addAttribute("user", user);
            return "viewing-history";
        }
    }

    /**
     * Настройки профиля
     */
    @GetMapping("/settings")
    public String profileSettings(HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/user/login";
        }

        model.addAttribute("user", user);
        model.addAttribute("title", "Настройки профиля");
        return "profile-settings";
    }

    // ==================== ВСПОМОГАТЕЛЬНЫЕ МЕТОДЫ ====================

    /**
     * Вспомогательный метод для проверки аутентификации
     */
    private boolean isUserAuthenticated(HttpSession session) {
        return session.getAttribute("user") != null;
    }

    /**
     * Вспомогательный метод для проверки прав администратора
     */
    private boolean isUserAdmin(HttpSession session) {
        User user = (User) session.getAttribute("user");
        return user != null && user.isAdmin();
    }
}