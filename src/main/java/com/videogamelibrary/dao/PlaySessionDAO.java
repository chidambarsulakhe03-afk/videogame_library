package com.videogamelibrary.dao;

import com.videogamelibrary.database.DBConnection;
import com.videogamelibrary.model.PlaySession;
import com.videogamelibrary.model.Validation;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class PlaySessionDAO {
    private static final String SELECT_COLUMNS = "s.session_id, s.player_id, p.player_name, s.game_id, g.title, "
            + "s.session_date, s.start_time, s.end_time, s.duration_minutes, s.notes";
    private static final String JOINS = " FROM play_sessions s JOIN players p ON p.player_id = s.player_id "
            + "JOIN games g ON g.game_id = s.game_id ";
    private final DBConnection database;

    public PlaySessionDAO(DBConnection database) {
        this.database = database;
    }

    public long create(int playerId, int gameId, LocalDate date, LocalTime startTime,
                       LocalTime endTime, String notes)
            throws SQLException {
        String sql = "INSERT INTO play_sessions (player_id, game_id, session_date, start_time, end_time, "
                + "duration_minutes, notes) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, playerId);
            statement.setInt(2, gameId);
            statement.setDate(3, java.sql.Date.valueOf(date));
            statement.setObject(4, startTime);
            setTime(statement, 5, endTime);
            if (endTime == null) {
                statement.setNull(6, Types.INTEGER);
            } else {
                statement.setInt(6, PlaySession.calculateDurationMinutes(startTime, endTime));
            }
            statement.setString(7, optionalText(notes, "Notes", 1000));
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Starting a session did not return an ID.");
                }
                return keys.getLong(1);
            }
        }
    }

    public List<PlaySession> findAll(Integer playerId) throws SQLException {
        if (playerId == null) {
            return query(SELECT_COLUMNS + JOINS + "ORDER BY s.session_date DESC, s.start_time DESC");
        }
        return query(SELECT_COLUMNS + JOINS
                + "WHERE s.player_id = ? ORDER BY s.session_date DESC, s.start_time DESC", playerId);
    }

    public Optional<PlaySession> findById(long sessionId) throws SQLException {
        List<PlaySession> sessions = query(SELECT_COLUMNS + JOINS + "WHERE s.session_id = ?", sessionId);
        return sessions.stream().findFirst();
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
            statement.setObject(4, startTime);
            setTime(statement, 5, endTime);
            if (endTime == null) {
                statement.setNull(6, Types.INTEGER);
            } else {
                statement.setInt(6, PlaySession.calculateDurationMinutes(startTime, endTime));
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
                    LocalTime endTime = results.getObject("end_time", LocalTime.class);
                    int duration = results.getInt("duration_minutes");
                    Integer durationValue = results.wasNull() ? null : duration;
                    sessions.add(new PlaySession(
                            results.getLong("session_id"),
                            results.getInt("player_id"),
                            results.getString("player_name"),
                            results.getInt("game_id"),
                            results.getString("title"),
                            results.getDate("session_date").toLocalDate(),
                            results.getObject("start_time", LocalTime.class),
                            endTime,
                            durationValue,
                            results.getString("notes")));
                }
                return sessions;
            }
        }
    }

    private static void setTime(PreparedStatement statement, int index, LocalTime time) throws SQLException {
        if (time == null) {
            statement.setNull(index, Types.TIME);
        } else {
            statement.setObject(index, time);
        }
    }

    private static String optionalText(String value, String field, int maxLength) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return Validation.required(value, field, maxLength);
    }
}
