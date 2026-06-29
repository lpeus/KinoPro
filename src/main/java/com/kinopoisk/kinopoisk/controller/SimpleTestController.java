package com.kinopoisk.kinopoisk.controller;

import com.kinopoisk.kinopoisk.model.Review;
import com.kinopoisk.kinopoisk.service.ReviewService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;

@Controller
@RequestMapping("/simple")
public class SimpleTestController {

    private final ReviewService reviewService;

    public SimpleTestController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @GetMapping("/reviews")
    public String simpleTest(Model model) {
        try {
            System.out.println("=== Simple Test: Getting reviews ===");

            List<Review> pending = reviewService.getPendingReviews();
            List<Review> all = reviewService.getAllReviews();

            System.out.println("Pending: " + (pending != null ? pending.size() : "null"));
            System.out.println("All: " + (all != null ? all.size() : "null"));

            if (pending != null && !pending.isEmpty()) {
                System.out.println("First pending review:");
                Review r = pending.get(0);
                System.out.println("  ID: " + r.getId());
                System.out.println("  Rating: " + r.getRating());
                System.out.println("  Status: " + r.getStatus());
                System.out.println("  UserLogin: " + r.getUserLogin());
                System.out.println("  FilmTitle: " + r.getFilmTitle());
            }

            model.addAttribute("pending", pending);
            model.addAttribute("all", all);

            return "simple/test";

        } catch (Exception e) {
            System.err.println("=== Simple Test ERROR ===");
            e.printStackTrace();
            model.addAttribute("error", e.toString());
            return "simple/error";
        }
    }
}