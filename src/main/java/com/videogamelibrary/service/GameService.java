package com.videogamelibrary.service;

import com.videogamelibrary.dao.GameDAO;
import com.videogamelibrary.model.Game;
import com.videogamelibrary.model.GameStatus;
import com.videogamelibrary.model.Validation;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.Locale;
import java.util.List;
import java.util.Optional;

public final class GameService {
    private final GameDAO games;

    public GameService(GameDAO games) {
        this.games = games;
    }

    public List<Game> list(String query, String genre, String platform, String status) throws SQLException {
        query = optionalFilter(query, "Search", 150);
        genre = optionalFilter(genre, "Genre", 80);
        platform = optionalFilter(platform, "Platform", 80);
        String normalizedStatus = null;
        if (status != null && !status.isBlank()) {
            try {
                normalizedStatus = GameStatus.valueOf(status.trim().toUpperCase(Locale.ROOT)).name();
            } catch (IllegalArgumentException exception) {
                throw new IllegalArgumentException("Invalid game status.");
            }
        }
        return games.findAll(query, genre, platform, normalizedStatus);
    }

    public Optional<Game> find(int id) throws SQLException {
        requirePositive(id, "Game ID");
        return games.findById(id);
    }

    public int create(String title, String genre, String platform, String developer, Integer year,
                      String status, BigDecimal rating) throws SQLException {
        GameFields fields = validate(title, genre, platform, developer, year, status, rating);
        return games.create(fields.title, fields.genre, fields.platform, fields.developer,
                fields.year, fields.status, fields.rating);
    }

    public boolean update(int id, String title, String genre, String platform, String developer, Integer year,
                          String status, BigDecimal rating) throws SQLException {
        requirePositive(id, "Game ID");
        GameFields fields = validate(title, genre, platform, developer, year, status, rating);
        return games.update(id, fields.title, fields.genre, fields.platform, fields.developer,
                fields.year, fields.status, fields.rating);
    }

    public boolean delete(int id) throws SQLException {
        requirePositive(id, "Game ID");
        return games.delete(id);
    }

    private static GameStatus parseStatus(String status) {
        if (status == null) {
            throw new IllegalArgumentException("Game status is required.");
        }
        try {
            return GameStatus.valueOf(status.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Invalid game status.");
        }
    }

    private static GameFields validate(String title, String genre, String platform, String developer,
                                       Integer year, String status, BigDecimal rating) {
        if (year == null) {
            throw new IllegalArgumentException("Release year is required.");
        }
        return new GameFields(
                Validation.required(title, "Title", 150),
                Validation.required(genre, "Genre", 80),
                Validation.required(platform, "Platform", 80),
                Validation.required(developer, "Developer", 120),
                Validation.releaseYear(year),
                parseStatus(status),
                Validation.rating(rating));
    }

    private static String optionalFilter(String value, String field, int maxLength) {
        return value == null || value.isBlank() ? null : Validation.required(value, field, maxLength);
    }

    static void requirePositive(int value, String field) {
        if (value < 1) {
            throw new IllegalArgumentException(field + " must be a positive number.");
        }
    }

    private record GameFields(String title, String genre, String platform, String developer,
                              int year, GameStatus status, BigDecimal rating) {
    }
}
