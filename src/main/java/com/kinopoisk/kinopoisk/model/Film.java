package com.kinopoisk.kinopoisk.model;

import java.sql.Time;
import java.util.List;

public class Film {
    private Integer id;
    private String title;
    private Integer age;
    private Time time;
    private Integer yearRelease;
    private Double rating;
    private String description;
    private String image;
    private String linkToDownload;
    private Director director;
    private List<Actor> actors;
    private List<Genre> genres;
    private Boolean isNew; // ДОБАВЛЕНО: новинка
    private Boolean isPopular; // ДОБАВЛЕНО: популярный

    // Конструктор
    public Film() {}

    // Геттеры и сеттеры
    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public Integer getAge() {
        return age;
    }

    public void setAge(Integer age) {
        this.age = age;
    }

    public Time getTime() {
        return time;
    }

    public void setTime(Time time) {
        this.time = time;
    }

    public Integer getYearRelease() {
        return yearRelease;
    }

    public void setYearRelease(Integer yearRelease) {
        this.yearRelease = yearRelease;
    }

    public Double getRating() {
        return rating;
    }

    public void setRating(Double rating) {
        this.rating = rating;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getImage() {
        return image;
    }

    public void setImage(String image) {
        this.image = image;
    }

    public String getLinkToDownload() {
        return linkToDownload;
    }

    public void setLinkToDownload(String linkToDownload) {
        this.linkToDownload = linkToDownload;
    }

    public Director getDirector() {
        return director;
    }

    public void setDirector(Director director) {
        this.director = director;
    }

    public List<Actor> getActors() {
        return actors;
    }

    public void setActors(List<Actor> actors) {
        this.actors = actors;
    }

    public List<Genre> getGenres() {
        return genres;
    }

    public void setGenres(List<Genre> genres) {
        this.genres = genres;
    }

    // ДОБАВЛЕНО: геттеры и сеттеры для новых полей
    public Boolean getIsNew() {
        return isNew;
    }

    public void setIsNew(Boolean isNew) {
        this.isNew = isNew;
    }

    public Boolean getIsPopular() {
        return isPopular;
    }

    public void setIsPopular(Boolean isPopular) {
        this.isPopular = isPopular;
    }
}