package com.videogamelibrary.repository;

import com.videogamelibrary.db.Database;
import com.videogamelibrary.model.Player;
import com.videogamelibrary.model.Validation;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class PlayerRepository {
    private final Database database;

    public PlayerRepository(Database database) {
        this.database = database;
    }

    public int create(String name, String email) throws SQLException {
        String sql = "INSERT INTO players (player_name, email) VALUES (?, ?)";
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, Validation.required(name, "Player name", 120));
            statement.setString(2, Validation.email(email));
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Creating a player did not return an ID.");
                }
                return keys.getInt(1);
            }
        }
    }

    public List<Player> findAll() throws SQLException {
        String sql = "SELECT player_id, player_name, email, registration_date FROM players ORDER BY player_name";
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet results = statement.executeQuery()) {
            return readPlayers(results);
        }
    }

    public List<Player> search(String name) throws SQLException {
        String sql = "SELECT player_id, player_name, email, registration_date FROM players "
                + "WHERE player_name LIKE ? ORDER BY player_name";
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, "%" + name.trim() + "%");
            try (ResultSet results = statement.executeQuery()) {
                return readPlayers(results);
            }
        }
    }

    public Optional<Player> findById(int id) throws SQLException {
        String sql = "SELECT player_id, player_name, email, registration_date FROM players WHERE player_id = ?";
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            try (ResultSet results = statement.executeQuery()) {
                return results.next() ? Optional.of(readPlayer(results)) : Optional.empty();
            }
        }
    }

    public boolean update(int id, String name, String email) throws SQLException {
        String sql = "UPDATE players SET player_name = ?, email = ? WHERE player_id = ?";
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, Validation.required(name, "Player name", 120));
            statement.setString(2, Validation.email(email));
            statement.setInt(3, id);
            return statement.executeUpdate() == 1;
        }
    }

    public boolean delete(int id) throws SQLException {
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement("DELETE FROM players WHERE player_id = ?")) {
            statement.setInt(1, id);
            return statement.executeUpdate() == 1;
        }
    }

    private static List<Player> readPlayers(ResultSet results) throws SQLException {
        List<Player> players = new ArrayList<>();
        while (results.next()) {
            players.add(readPlayer(results));
        }
        return players;
    }

    private static Player readPlayer(ResultSet result) throws SQLException {
        return new Player(
                result.getInt("player_id"),
                result.getString("player_name"),
                result.getString("email"),
                result.getDate("registration_date").toLocalDate());
    }
}
