package com.videogamelibrary.repository;

import com.videogamelibrary.db.Database;
import com.videogamelibrary.model.PlaySession;
import com.videogamelibrary.model.Validation;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class SessionRepository {
    private static final String SELECT_COLUMNS = "s.session_id, s.player_id, p.player_name, s.game_id, g.title, "
            + "s.session_date, s.start_time, s.end_time, s.duration_minutes, s.notes";
    private static final String JOINS = " FROM play_sessions s JOIN players p ON p.player_id = s.player_id "
            + "JOIN games g ON g.game_id = s.game_id ";
    private final Database database;

    public SessionRepository(Database database) {
        this.database = database;
    }

    public long start(int playerId, int gameId, LocalDate date, LocalTime startTime, String notes)
            throws SQLException {
        String sql = "INSERT INTO play_sessions "
                + "(player_id, game_id, session_date, start_time, notes) VALUES (?, ?, ?, ?, ?)";
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, playerId);
            statement.setInt(2, gameId);
            statement.setDate(3, java.sql.Date.valueOf(date));
            statement.setTime(4, java.sql.Time.valueOf(startTime));
            statement.setString(5, optionalText(notes, "Notes", 1000));
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Starting a session did not return an ID.");
                }
                return keys.getLong(1);
            }
        }
    }

    public boolean finish(long sessionId, LocalTime endTime) throws SQLException {
        String sql = "UPDATE play_sessions SET end_time = ?, duration_minutes = "
                + "MOD(TIME_TO_SEC(TIMEDIFF(?, start_time)) + 86400, 86400) DIV 60 "
                + "WHERE session_id = ? AND end_time IS NULL";
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setTime(1, java.sql.Time.valueOf(endTime));
            statement.setTime(2, java.sql.Time.valueOf(endTime));
            statement.setLong(3, sessionId);
            return statement.executeUpdate() == 1;
        }
    }

    public List<PlaySession> findAll() throws SQLException {
        return query(SELECT_COLUMNS + JOINS + "ORDER BY s.session_date DESC, s.start_time DESC");
    }

    public Optional<PlaySession> findById(long sessionId) throws SQLException {
        List<PlaySession> sessions = query(SELECT_COLUMNS + JOINS + "WHERE s.session_id = ?", sessionId);
        return sessions.stream().findFirst();
    }

    public List<PlaySession> findByPlayer(int playerId) throws SQLException {
        return query(SELECT_COLUMNS + JOINS
                + "WHERE s.player_id = ? ORDER BY s.session_date DESC, s.start_time DESC", playerId);
    }

    public boolean update(long id, int playerId, int gameId, LocalDate date, LocalTime startTime,
                          LocalTime endTime, String notes) throws SQLException {
        String sql = "UPDATE play_sessions SET player_id = ?, game_id = ?, session_date = ?, start_time = ?, "
                + "end_time = ?, duration_minutes = ?, notes = ? WHERE session_id = ?";
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, playerId);
            statement.setInt(2, gameId);
            statement.setDate(3, java.sql.Date.valueOf(date));
            statement.setTime(4, java.sql.Time.valueOf(startTime));
            setTime(statement, 5, endTime);
            if (endTime == null) {
                statement.setNull(6, Types.INTEGER);
            } else {
                statement.setInt(6, durationMinutes(startTime, endTime));
            }
            statement.setString(7, optionalText(notes, "Notes", 1000));
            statement.setLong(8, id);
            return statement.executeUpdate() == 1;
        }
    }

    public boolean delete(long id) throws SQLException {
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "DELETE FROM play_sessions WHERE session_id = ?")) {
            statement.setLong(1, id);
            return statement.executeUpdate() == 1;
        }
    }

    private List<PlaySession> query(String sql, Object... parameters) throws SQLException {
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < parameters.length; i++) {
                statement.setObject(i + 1, parameters[i]);
            }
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

    private static int durationMinutes(LocalTime start, LocalTime end) {
        long minutes = Duration.between(start, end).toMinutes();
        return Math.toIntExact(minutes < 0 ? minutes + 24 * 60 : minutes);
    }

    private static void setTime(PreparedStatement statement, int index, LocalTime time) throws SQLException {
        if (time == null) {
            statement.setNull(index, Types.TIME);
        } else {
            statement.setTime(index, java.sql.Time.valueOf(time));
        }
    }

    private static String optionalText(String value, String field, int maxLength) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return Validation.required(value, field, maxLength);
    }
}
