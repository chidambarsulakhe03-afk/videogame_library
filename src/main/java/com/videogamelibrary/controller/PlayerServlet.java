package com.videogamelibrary.controller;

import com.videogamelibrary.dao.PlayerDAO;
import com.videogamelibrary.database.DBConnection;
import com.videogamelibrary.service.PlayerService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLException;

@WebServlet("/api/players/*")
public final class PlayerServlet extends ApiServlet {
    private final PlayerService players = new PlayerService(new PlayerDAO(new DBConnection()));

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        try {
            Long id = pathId(request);
            if (id == null) {
                writeJson(response, HttpServletResponse.SC_OK, players.list(request.getParameter("q")));
                return;
            }
            if (id > Integer.MAX_VALUE) {
                notFound(response, "Player");
                return;
            }
            var player = players.find(id.intValue());
            if (player.isEmpty()) {
                notFound(response, "Player");
            } else {
                writeJson(response, HttpServletResponse.SC_OK, player.get());
            }
        } catch (SQLException | IllegalArgumentException exception) {
            handleError(response, exception);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        try {
            if (pathId(request) != null) {
                throw new IllegalArgumentException("Create players using /api/players.");
            }
            PlayerPayload payload = readBody(request, PlayerPayload.class);
            int id = players.create(payload.playerName(), payload.email());
            writeJson(response, HttpServletResponse.SC_CREATED, new IdResponse(id));
        } catch (SQLException | IllegalArgumentException exception) {
            handleError(response, exception);
        }
    }

    @Override
    protected void doPut(HttpServletRequest request, HttpServletResponse response) throws IOException {
        try {
            Long id = pathId(request);
            if (id == null || id > Integer.MAX_VALUE) {
                throw new IllegalArgumentException("A valid player ID is required.");
            }
            PlayerPayload payload = readBody(request, PlayerPayload.class);
            if (!players.update(id.intValue(), payload.playerName(), payload.email())) {
                notFound(response, "Player");
                return;
            }
            writeJson(response, HttpServletResponse.SC_OK, new SuccessResponse(true));
        } catch (SQLException | IllegalArgumentException exception) {
            handleError(response, exception);
        }
    }

    @Override
    protected void doDelete(HttpServletRequest request, HttpServletResponse response) throws IOException {
        try {
            Long id = pathId(request);
            if (id == null || id > Integer.MAX_VALUE) {
                throw new IllegalArgumentException("A valid player ID is required.");
            }
            if (!players.delete(id.intValue())) {
                notFound(response, "Player");
                return;
            }
            writeJson(response, HttpServletResponse.SC_OK, new SuccessResponse(true));
        } catch (SQLException | IllegalArgumentException exception) {
            handleError(response, exception);
        }
    }

    private record PlayerPayload(String playerName, String email) {
    }

    private record IdResponse(int id) {
    }

    private record SuccessResponse(boolean success) {
    }
}
