package com.videogamelibrary.repository;

import com.videogamelibrary.db.Database;
import com.videogamelibrary.model.PlayedGame;
import com.videogamelibrary.model.PlaySession;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public final class StatisticsRepository {
    private final Database database;

    public StatisticsRepository(Database database) {
        this.database = database;
    }

    public long count(String table) throws SQLException {
        String sql;
        switch (table) {
            case "games" -> sql = "SELECT COUNT(*) FROM games";
            case "players" -> sql = "SELECT COUNT(*) FROM players";
            case "play_sessions" -> sql = "SELECT COUNT(*) FROM play_sessions";
            default -> throw new IllegalArgumentException("Unsupported statistics table.");
        }
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            result.next();
            return result.getLong(1);
        }
    }

    public long totalMinutesPlayed() throws SQLException {
        String sql = "SELECT COALESCE(SUM(duration_minutes), 0) FROM play_sessions";
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            result.next();
            return result.getLong(1);
        }
    }

    public List<PlayedGame> mostPlayedGames(int limit) throws SQLException {
        String sql = "SELECT g.game_id, g.title, COALESCE(SUM(s.duration_minutes), 0) AS minutes "
                + "FROM games g LEFT JOIN play_sessions s ON s.game_id = g.game_id "
                + "GROUP BY g.game_id, g.title ORDER BY minutes DESC, g.title LIMIT ?";
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, limit);
            try (ResultSet results = statement.executeQuery()) {
                List<PlayedGame> games = new ArrayList<>();
                while (results.next()) {
                    games.add(new PlayedGame(
                            results.getInt("game_id"),
                            results.getString("title"),
                            results.getLong("minutes")));
                }
                return games;
            }
        }
    }

    public List<PlaySession> playerHistory(int playerId) throws SQLException {
        String sql = "SELECT s.session_id, s.player_id, p.player_name, s.game_id, g.title, s.session_date, "
                + "s.start_time, s.end_time, s.duration_minutes, s.notes FROM play_sessions s "
                + "JOIN players p ON p.player_id = s.player_id JOIN games g ON g.game_id = s.game_id "
                + "WHERE s.player_id = ? ORDER BY s.session_date DESC, s.start_time DESC";
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, playerId);
            try (ResultSet results = statement.executeQuery()) {
                List<PlaySession> sessions = new ArrayList<>();
                while (results.next()) {
                    java.sql.Time endTime = results.getTime("end_time");
                    int duration = results.getInt("duration_minutes");
                    Integer durationValue = results.wasNull() ? null : duration;
                    sessions.add(new PlaySession(
                            results.getLong("session_id"),
                            results.getInt("player_id"),
                            results.getString("player_name"),
                            results.getInt("game_id"),
                            results.getString("title"),
                            results.getDate("session_date").toLocalDate(),
                            results.getTime("start_time").toLocalTime(),
                            endTime == null ? null : endTime.toLocalTime(),
                            durationValue,
                            results.getString("notes")));
                }
                return sessions;
            }
        }
    }

    public long countGamesWithStatus(String status) throws SQLException {
        if (!status.equals("PLAYING") && !status.equals("COMPLETED")) {
            throw new IllegalArgumentException("Unsupported game status.");
        }
        String sql = "SELECT COUNT(*) FROM games WHERE status = ?";
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, status);
            try (ResultSet result = statement.executeQuery()) {
                result.next();
                return result.getLong(1);
            }
        }
    }
}
