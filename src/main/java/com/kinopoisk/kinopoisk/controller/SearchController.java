package com.kinopoisk.kinopoisk.controller;

import com.kinopoisk.kinopoisk.model.Film;
import com.kinopoisk.kinopoisk.service.FilmService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@Controller
public class SearchController {
    private final FilmService filmService;

    public SearchController(FilmService filmService) {
        this.filmService = filmService;
    }

    @GetMapping("/search")
    public String search(@RequestParam(required = false) String title,
                         @RequestParam(required = false) Integer genre,
                         @RequestParam(required = false) Integer year,
                         @RequestParam(required = false) String director,
                         @RequestParam(required = false) String actor,
                         @RequestParam(required = false) String sort,
                         Model model) {
        try {
            // Выполняем поиск с фильтрами
            List<Film> films = filmService.searchFilmsWithFilters(title, genre, year, director, actor, sort);

            model.addAttribute("films", films);
            model.addAttribute("title", "Расширенный поиск");
            model.addAttribute("searchTitle", title);
            model.addAttribute("searchYear", year);
            model.addAttribute("searchDirector", director);
            model.addAttribute("searchActor", actor);
            model.addAttribute("searchSort", sort);

            // Данные для фильтров
            model.addAttribute("availableYears", filmService.getAvailableYears());
            model.addAttribute("genres", filmService.getAllGenres());
            model.addAttribute("searchGenre", genre);

            // Статистика поиска
            model.addAttribute("resultsCount", films.size());

            if (films.isEmpty()) {
                model.addAttribute("info", "По вашему запросу ничего не найдено");
            }

        } catch (Exception e) {
            e.printStackTrace();
            model.addAttribute("error", "Ошибка при выполнении поиска");
        }

        return "search";
    }
}
