package com.videogamelibrary.model;

import java.time.LocalDate;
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
}
