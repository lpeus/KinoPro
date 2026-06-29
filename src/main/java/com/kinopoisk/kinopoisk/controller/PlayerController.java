package com.kinopoisk.kinopoisk.controller;

import com.kinopoisk.kinopoisk.model.Film;
import com.kinopoisk.kinopoisk.model.User;
import com.kinopoisk.kinopoisk.service.FilmService;
import com.kinopoisk.kinopoisk.service.ViewingHistoryService;
import com.kinopoisk.kinopoisk.service.UserService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.servlet.http.HttpSession;

@Controller
@RequestMapping("/player")
public class PlayerController {
    private final FilmService filmService;
    private final ViewingHistoryService viewingHistoryService;
    private final UserService userService;

    public PlayerController(FilmService filmService, 
                           ViewingHistoryService viewingHistoryService,
                           UserService userService) {
        this.filmService = filmService;
        this.viewingHistoryService = viewingHistoryService;
        this.userService = userService;
    }

    // Страница просмотра фильма
    @GetMapping("/{filmId}")
    public String watchFilm(@PathVariable Integer filmId,
                            HttpSession session,
                            Model model,
                            RedirectAttributes redirectAttributes) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            redirectAttributes.addFlashAttribute("error", "Для просмотра фильма необходимо войти в систему");
            return "redirect:/user/login";
        }

        // Проверка подписки
        if (!user.isSubscriptionActive()) {
            redirectAttributes.addFlashAttribute("error", "Для просмотра фильма требуется активная подписка");
            return "redirect:/user/subscription";
        }

        try {
            Film film = filmService.getFilmById(filmId);
            if (film == null) {
                return "redirect:/films";
            }

            // Если фильм в категории "Запланировано" (1), перемещаем в "Просмотрено" (2)
            // Метод markFilmAsWatched автоматически обновит категорию на 2 (Просмотрено)
            // Это удалит фильм из "Запланировано" и добавит в "Просмотрено"
            if (!user.isAdmin()) {
                userService.markFilmAsWatched(user.getId(), filmId);
            }

            // Добавляем в историю просмотров
            viewingHistoryService.addToViewingHistory(user.getId(), filmId);

            model.addAttribute("film", film);
            model.addAttribute("title", "Смотрим: " + film.getTitle());

            // Проверяем, оставлял ли пользователь отзыв
            boolean hasReviewed = viewingHistoryService.hasUserWatchedFilm(user.getId(), filmId);
            model.addAttribute("hasWatched", hasReviewed);

            return "player";
        } catch (Exception e) {
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("error", "Ошибка при открытии плеера: " + e.getMessage());
            return "redirect:/films/" + filmId;
        }
    }

    // API для получения ссылки на видео (можно использовать для стриминга)
    @GetMapping("/stream/{filmId}")
    @ResponseBody
    public String getStreamUrl(@PathVariable Integer filmId, HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null || !user.isSubscriptionActive()) {
            return "error:access_denied";
        }

        // В реальном приложении здесь должна быть логика получения ссылки на видео
        return "https://example.com/stream/film_" + filmId + ".mp4";
    }
}
