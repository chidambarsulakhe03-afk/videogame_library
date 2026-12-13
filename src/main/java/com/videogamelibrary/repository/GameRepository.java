package com.videogamelibrary.repository;

import com.videogamelibrary.db.Database;
import com.videogamelibrary.model.Game;
import com.videogamelibrary.model.GameStatus;
import com.videogamelibrary.model.Validation;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class GameRepository {
    private static final String COLUMNS = "game_id, title, genre, platform, developer, release_year, status, rating";
    private final Database database;

    public GameRepository(Database database) {
        this.database = database;
    }

    public int create(String title, String genre, String platform, String developer,
                      int year, GameStatus status, BigDecimal rating) throws SQLException {
        String sql = "INSERT INTO games (title, genre, platform, developer, release_year, status, rating) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
            bindFields(statement, title, genre, platform, developer, year, status, rating);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Creating a game did not return an ID.");
                }
                return keys.getInt(1);
            }
        }
    }

    public List<Game> findAll() throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM games ORDER BY title";
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet results = statement.executeQuery()) {
            return readGames(results);
        }
    }

    public Optional<Game> findById(int id) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM games WHERE game_id = ?";
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            try (ResultSet results = statement.executeQuery()) {
                return results.next() ? Optional.of(readGame(results)) : Optional.empty();
            }
        }
    }

    public List<Game> search(String query) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM games "
                + "WHERE title LIKE ? OR genre LIKE ? OR platform LIKE ? ORDER BY title";
        String pattern = "%" + query.trim() + "%";
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, pattern);
            statement.setString(2, pattern);
            statement.setString(3, pattern);
            try (ResultSet results = statement.executeQuery()) {
                return readGames(results);
            }
        }
    }

    public boolean update(int id, String title, String genre, String platform, String developer,
                          int year, GameStatus status, BigDecimal rating) throws SQLException {
        String sql = "UPDATE games SET title = ?, genre = ?, platform = ?, developer = ?, "
                + "release_year = ?, status = ?, rating = ? WHERE game_id = ?";
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bindFields(statement, title, genre, platform, developer, year, status, rating);
            statement.setInt(8, id);
            return statement.executeUpdate() == 1;
        }
    }

    public boolean delete(int id) throws SQLException {
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement("DELETE FROM games WHERE game_id = ?")) {
            statement.setInt(1, id);
            return statement.executeUpdate() == 1;
        }
    }

    private static void bindFields(PreparedStatement statement, String title, String genre, String platform,
                                   String developer, int year, GameStatus status, BigDecimal rating)
            throws SQLException {
        statement.setString(1, Validation.required(title, "Title", 150));
        statement.setString(2, Validation.required(genre, "Genre", 80));
        statement.setString(3, Validation.required(platform, "Platform", 80));
        statement.setString(4, Validation.required(developer, "Developer", 120));
        statement.setInt(5, Validation.releaseYear(year));
        statement.setString(6, status.name());
        BigDecimal validatedRating = Validation.rating(rating);
        if (validatedRating == null) {
            statement.setNull(7, java.sql.Types.DECIMAL);
        } else {
            statement.setBigDecimal(7, validatedRating);
        }
    }

    private static List<Game> readGames(ResultSet results) throws SQLException {
        List<Game> games = new ArrayList<>();
        while (results.next()) {
            games.add(readGame(results));
        }
        return games;
    }

    private static Game readGame(ResultSet result) throws SQLException {
        String status = result.getString("status");
        return new Game(
                result.getInt("game_id"),
                result.getString("title"),
                result.getString("genre"),
                result.getString("platform"),
                result.getString("developer"),
                result.getInt("release_year"),
                GameStatus.valueOf(status),
                result.getBigDecimal("rating"));
    }
}
