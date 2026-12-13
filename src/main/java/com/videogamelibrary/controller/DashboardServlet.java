package com.videogamelibrary.controller;

import com.videogamelibrary.dao.DashboardDAO;
import com.videogamelibrary.database.DBConnection;
import com.videogamelibrary.model.PlaySession;
import com.videogamelibrary.service.DashboardService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;

@WebServlet("/api/dashboard")
public final class DashboardServlet extends ApiServlet {
    private final DashboardService dashboard = new DashboardService(new DashboardDAO(new DBConnection()));

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        try {
            Integer playerId = optionalInt(request.getParameter("playerId"), "Player ID");
            if (playerId == null) {
                writeJson(response, HttpServletResponse.SC_OK, dashboard.overview());
                return;
            }
            List<PlaySession> history = dashboard.playerHistory(playerId);
            writeJson(response, HttpServletResponse.SC_OK,
                    new PlayerStatistics(playerId, dashboard.playerTotalMinutes(playerId), history));
        } catch (SQLException | IllegalArgumentException exception) {
            handleError(response, exception);
        }
    }

    private record PlayerStatistics(int playerId, long totalMinutesPlayed, List<PlaySession> history) {
    }
}
