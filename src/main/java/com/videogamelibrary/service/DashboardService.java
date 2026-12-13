package com.videogamelibrary.service;

import com.videogamelibrary.dao.DashboardDAO;
import com.videogamelibrary.model.DashboardData;
import com.videogamelibrary.model.PlaySession;

import java.sql.SQLException;
import java.util.List;

public final class DashboardService {
    private final DashboardDAO dashboard;

    public DashboardService(DashboardDAO dashboard) {
        this.dashboard = dashboard;
    }

    public DashboardData overview() throws SQLException {
        return new DashboardData(
                dashboard.count("games"),
                dashboard.count("players"),
                dashboard.count("play_sessions"),
                dashboard.totalMinutesPlayed(),
                dashboard.countGamesWithStatus("PLAYING"),
                dashboard.countGamesWithStatus("COMPLETED"),
                dashboard.countGamesWithStatus("ON_HOLD"),
                dashboard.recentGames(6),
                dashboard.mostPlayedGames(5),
                dashboard.recentActivity(7));
    }

    public List<PlaySession> playerHistory(int playerId) throws SQLException {
        GameService.requirePositive(playerId, "Player ID");
        return dashboard.playerHistory(playerId);
    }

    public long playerTotalMinutes(int playerId) throws SQLException {
        GameService.requirePositive(playerId, "Player ID");
        return dashboard.playerTotalMinutes(playerId);
    }
}
