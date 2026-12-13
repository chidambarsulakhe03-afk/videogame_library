package com.videogamelibrary.controller;

import com.videogamelibrary.dao.GameDAO;
import com.videogamelibrary.database.DBConnection;
import com.videogamelibrary.service.GameService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;

@WebServlet("/api/games/*")
public final class GameServlet extends ApiServlet {
    private final GameService games = new GameService(new GameDAO(new DBConnection()));

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        try {
            Long id = pathId(request);
            if (id == null) {
                writeJson(response, HttpServletResponse.SC_OK, games.list(
                        request.getParameter("q"),
                        request.getParameter("genre"),
                        request.getParameter("platform"),
                        request.getParameter("status")));
                return;
            }
            if (id > Integer.MAX_VALUE) {
                notFound(response, "Game");
                return;
            }
            var game = games.find(id.intValue());
            if (game.isEmpty()) {
                notFound(response, "Game");
            } else {
                writeJson(response, HttpServletResponse.SC_OK, game.get());
            }
        } catch (SQLException | IllegalArgumentException exception) {
            handleError(response, exception);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        try {
            if (pathId(request) != null) {
                throw new IllegalArgumentException("Create games using /api/games.");
            }
            GamePayload payload = readBody(request, GamePayload.class);
            int id = games.create(payload.title(), payload.genre(), payload.platform(), payload.developer(),
                    payload.releaseYear(), payload.status(), payload.rating());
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
                throw new IllegalArgumentException("A valid game ID is required.");
            }
            GamePayload payload = readBody(request, GamePayload.class);
            if (!games.update(id.intValue(), payload.title(), payload.genre(), payload.platform(),
                    payload.developer(), payload.releaseYear(), payload.status(), payload.rating())) {
                notFound(response, "Game");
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
                throw new IllegalArgumentException("A valid game ID is required.");
            }
            if (!games.delete(id.intValue())) {
                notFound(response, "Game");
                return;
            }
            writeJson(response, HttpServletResponse.SC_OK, new SuccessResponse(true));
        } catch (SQLException | IllegalArgumentException exception) {
            handleError(response, exception);
        }
    }

    private record GamePayload(
            String title,
            String genre,
            String platform,
            String developer,
            Integer releaseYear,
            String status,
            BigDecimal rating) {
    }

    private record IdResponse(int id) {
    }

    private record SuccessResponse(boolean success) {
    }
}
