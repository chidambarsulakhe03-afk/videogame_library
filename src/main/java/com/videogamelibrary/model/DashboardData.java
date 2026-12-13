package com.videogamelibrary.model;

import java.util.List;

public record DashboardData(
        long totalGames,
        long totalPlayers,
        long totalSessions,
        long totalMinutesPlayed,
        long currentlyPlaying,
        long completedGames,
        long onHoldGames,
        List<Game> recentGames,
        List<PlayedGame> mostPlayedGames,
        List<DailyActivity> activity) {
}
