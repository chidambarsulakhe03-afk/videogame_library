package com.videogamelibrary.dao;

import com.videogamelibrary.database.DBConnection;
import com.videogamelibrary.model.Game;
import com.videogamelibrary.model.GameStatus;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class GameDAO {
    private static final String COLUMNS = "game_id, title, genre, platform, developer, release_year, status, rating";
    private final DBConnection database;

    public GameDAO(DBConnection database) {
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

    public List<Game> findAll(String query, String genre, String platform, String status) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT ").append(COLUMNS).append(" FROM games WHERE 1 = 1");
        List<String> parameters = new ArrayList<>();
        addLikeFilter(sql, parameters, "title", query);
        addExactFilter(sql, parameters, "genre", genre);
        addExactFilter(sql, parameters, "platform", platform);
        addExactFilter(sql, parameters, "status", status);
        sql.append(" ORDER BY title");
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            for (int i = 0; i < parameters.size(); i++) {
                statement.setString(i + 1, parameters.get(i));
            }
            try (ResultSet results = statement.executeQuery()) {
            return readGames(results);
            }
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
        statement.setString(1, title);
        statement.setString(2, genre);
        statement.setString(3, platform);
        statement.setString(4, developer);
        statement.setInt(5, year);
        statement.setString(6, status.name());
        if (rating == null) {
            statement.setNull(7, java.sql.Types.DECIMAL);
        } else {
            statement.setBigDecimal(7, rating);
        }
    }

    private static void addLikeFilter(StringBuilder sql, List<String> parameters, String column, String value) {
        if (value != null && !value.isBlank()) {
            sql.append(" AND ").append(column).append(" LIKE ?");
            parameters.add("%" + value.trim() + "%");
        }
    }

    private static void addExactFilter(StringBuilder sql, List<String> parameters, String column, String value) {
        if (value != null && !value.isBlank()) {
            sql.append(" AND ").append(column).append(" = ?");
            parameters.add(value.trim());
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
