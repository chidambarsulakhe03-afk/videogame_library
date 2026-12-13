package com.videogamelibrary.service;

import com.videogamelibrary.dao.PlaySessionDAO;
import com.videogamelibrary.model.PlaySession;
import com.videogamelibrary.model.Validation;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

public final class PlaySessionService {
    private final PlaySessionDAO sessions;

    public PlaySessionService(PlaySessionDAO sessions) {
        this.sessions = sessions;
    }

    public List<PlaySession> list(Integer playerId) throws SQLException {
        if (playerId != null) {
            GameService.requirePositive(playerId, "Player ID");
        }
        return sessions.findAll(playerId);
    }

    public Optional<PlaySession> find(long id) throws SQLException {
        requirePositive(id);
        return sessions.findById(id);
    }

    public long create(Integer playerId, Integer gameId, String date, String startTime, String endTime, String notes)
            throws SQLException {
        requireReferences(playerId, gameId);
        return sessions.create(playerId, gameId, parseDate(date), parseTime(startTime, "Start time"),
                parseOptionalTime(endTime), optionalNotes(notes));
    }

    public boolean update(long id, Integer playerId, Integer gameId, String date, String startTime,
                          String endTime, String notes) throws SQLException {
        requirePositive(id);
        requireReferences(playerId, gameId);
        return sessions.update(id, playerId, gameId, parseDate(date), parseTime(startTime, "Start time"),
                parseOptionalTime(endTime), optionalNotes(notes));
    }

    public boolean delete(long id) throws SQLException {
        requirePositive(id);
        return sessions.delete(id);
    }

    private static void requireReferences(Integer playerId, Integer gameId) {
        if (playerId == null || playerId < 1) {
            throw new IllegalArgumentException("A valid player is required.");
        }
        if (gameId == null || gameId < 1) {
            throw new IllegalArgumentException("A valid game is required.");
        }
    }

    private static void requirePositive(long id) {
        if (id < 1) {
            throw new IllegalArgumentException("Session ID must be a positive number.");
        }
    }

    private static LocalDate parseDate(String value) {
        try {
            return LocalDate.parse(Validation.required(value, "Session date", 10));
        } catch (RuntimeException exception) {
            throw new IllegalArgumentException("Session date must use YYYY-MM-DD format.");
        }
    }

    private static LocalTime parseTime(String value, String field) {
        try {
            return LocalTime.parse(Validation.required(value, field, 8));
        } catch (RuntimeException exception) {
            throw new IllegalArgumentException(field + " must use HH:MM format.");
        }
    }

    private static LocalTime parseOptionalTime(String value) {
        return value == null || value.isBlank() ? null : parseTime(value, "End time");
    }

    private static String optionalNotes(String value) {
        return value == null || value.isBlank() ? null : Validation.required(value, "Notes", 1000);
    }
}
