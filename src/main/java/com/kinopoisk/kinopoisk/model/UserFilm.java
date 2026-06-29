// UserFilm.java
package com.kinopoisk.kinopoisk.model;

import java.time.LocalDateTime;

public class UserFilm {
    private Integer id;
    private Integer userId;
    private Integer filmId;
    private Integer categoryId;
    private Integer reviewId;
    private String categoryName;
    private Integer reviewRating;
    private String reviewDescription;
    private String filmTitle;
    private String filmImage; // ДОБАВЛЕНО
    private LocalDateTime addedAt; // ДОБАВЛЕНО: дата добавления в список
    private Integer filmYear; // ДОБАВЛЕНО: год фильма
    private Double filmRating; // ДОБАВЛЕНО: рейтинг фильма

    // Геттеры и сеттеры
    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
    }

    public Integer getFilmId() {
        return filmId;
    }

    public void setFilmId(Integer filmId) {
        this.filmId = filmId;
    }

    public Integer getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Integer categoryId) {
        this.categoryId = categoryId;
    }

    public Integer getReviewId() {
        return reviewId;
    }

    public void setReviewId(Integer reviewId) {
        this.reviewId = reviewId;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public Integer getReviewRating() {
        return reviewRating;
    }

    public void setReviewRating(Integer reviewRating) {
        this.reviewRating = reviewRating;
    }

    public String getReviewDescription() {
        return reviewDescription;
    }

    public void setReviewDescription(String reviewDescription) {
        this.reviewDescription = reviewDescription;
    }

    public String getFilmTitle() {
        return filmTitle;
    }

    public void setFilmTitle(String filmTitle) {
        this.filmTitle = filmTitle;
    }

    // ДОБАВЛЕНО: новые геттеры и сеттеры
    public String getFilmImage() {
        return filmImage;
    }

    public void setFilmImage(String filmImage) {
        this.filmImage = filmImage;
    }

    public LocalDateTime getAddedAt() {
        return addedAt;
    }

    public void setAddedAt(LocalDateTime addedAt) {
        this.addedAt = addedAt;
    }

    public Integer getFilmYear() {
        return filmYear;
    }

    public void setFilmYear(Integer filmYear) {
        this.filmYear = filmYear;
    }

    public Double getFilmRating() {
        return filmRating;
    }

    public void setFilmRating(Double filmRating) {
        this.filmRating = filmRating;
    }
}