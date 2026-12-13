package com.videogamelibrary.controller;

import com.videogamelibrary.dao.PlaySessionDAO;
import com.videogamelibrary.database.DBConnection;
import com.videogamelibrary.service.PlaySessionService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLException;

@WebServlet("/api/sessions/*")
public final class PlaySessionServlet extends ApiServlet {
    private final PlaySessionService sessions = new PlaySessionService(new PlaySessionDAO(new DBConnection()));

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        try {
            Long id = pathId(request);
            if (id == null) {
                writeJson(response, HttpServletResponse.SC_OK,
                        sessions.list(optionalInt(request.getParameter("playerId"), "Player ID")));
                return;
            }
            var session = sessions.find(id);
            if (session.isEmpty()) {
                notFound(response, "Session");
            } else {
                writeJson(response, HttpServletResponse.SC_OK, session.get());
            }
        } catch (SQLException | IllegalArgumentException exception) {
            handleError(response, exception);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        try {
            if (pathId(request) != null) {
                throw new IllegalArgumentException("Create sessions using /api/sessions.");
            }
            SessionPayload payload = readBody(request, SessionPayload.class);
            long id = sessions.create(payload.playerId(), payload.gameId(), payload.sessionDate(),
                    payload.startTime(), payload.endTime(), payload.notes());
            writeJson(response, HttpServletResponse.SC_CREATED, new IdResponse(id));
        } catch (SQLException | IllegalArgumentException exception) {
            handleError(response, exception);
        }
    }

    @Override
    protected void doPut(HttpServletRequest request, HttpServletResponse response) throws IOException {
        try {
            Long id = pathId(request);
            if (id == null) {
                throw new IllegalArgumentException("A valid session ID is required.");
            }
            SessionPayload payload = readBody(request, SessionPayload.class);
            if (!sessions.update(id, payload.playerId(), payload.gameId(), payload.sessionDate(),
                    payload.startTime(), payload.endTime(), payload.notes())) {
                notFound(response, "Session");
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
            if (id == null) {
                throw new IllegalArgumentException("A valid session ID is required.");
            }
            if (!sessions.delete(id)) {
                notFound(response, "Session");
                return;
            }
            writeJson(response, HttpServletResponse.SC_OK, new SuccessResponse(true));
        } catch (SQLException | IllegalArgumentException exception) {
            handleError(response, exception);
        }
    }

    private record SessionPayload(
            Integer playerId,
            Integer gameId,
            String sessionDate,
            String startTime,
            String endTime,
            String notes) {
    }

    private record IdResponse(long id) {
    }

    private record SuccessResponse(boolean success) {
    }
}
