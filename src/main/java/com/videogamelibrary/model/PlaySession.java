package com.videogamelibrary.model;

import java.time.LocalDate;
import java.time.Duration;
import java.time.LocalTime;

public record PlaySession(
        long id,
        int playerId,
        String playerName,
        int gameId,
        String gameTitle,
        LocalDate sessionDate,
        LocalTime startTime,
        LocalTime endTime,
        Integer durationMinutes,
        String notes) {

    public static int calculateDurationMinutes(LocalTime start, LocalTime end) {
        long minutes = Duration.between(start, end).toMinutes();
        return Math.toIntExact(minutes < 0 ? minutes + 24 * 60 : minutes);
    }
}
