package com.kinopoisk.kinopoisk.controller;

import com.kinopoisk.kinopoisk.model.Film;
import com.kinopoisk.kinopoisk.model.User;
import com.kinopoisk.kinopoisk.service.FilmService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import jakarta.servlet.http.HttpSession;
import java.util.List;

@Controller
public class HomeController {
    private final FilmService filmService;

    public HomeController(FilmService filmService) {
        this.filmService = filmService;
    }

    @GetMapping("/")
    public String home(Model model, HttpSession session) {
        try {
            // Получаем данные для главной страницы
            List<Film> topFilms = filmService.getTop10Films();           // Топ-10 для карусели
            List<Film> recommendedFilms = filmService.getRandomFilms(3); // Рекомендации
            List<Film> newFilms = filmService.getNewestFilms(3);
            List<Integer> availableYears = filmService.getAvailableYears();

            model.addAttribute("topFilms", topFilms);                    // Вместо popularFilms
            model.addAttribute("recommendedFilms", recommendedFilms);
            model.addAttribute("newFilms", newFilms);
            model.addAttribute("availableYears", availableYears);
            model.addAttribute("title", "Кинопоиск - Главная");

            // ВАЖНО: Добавляем атрибут для скрытия фильтров на главной странице
            model.addAttribute("showFilters", false);

            // Информация о пользователе
            User user = (User) session.getAttribute("user");
            if (user != null) {
                model.addAttribute("currentUser", user);
            }

        } catch (Exception e) {
            e.printStackTrace();
            model.addAttribute("error", "Ошибка загрузки данных");
        }

        return "index";
    }
}