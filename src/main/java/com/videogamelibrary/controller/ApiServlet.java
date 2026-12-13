package com.videogamelibrary.controller;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.google.gson.JsonPrimitive;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.logging.Level;
import java.util.logging.Logger;

abstract class ApiServlet extends HttpServlet {
    protected static final Gson GSON = new GsonBuilder()
            .registerTypeAdapter(LocalDate.class, (com.google.gson.JsonSerializer<LocalDate>)
                    (value, type, context) -> new JsonPrimitive(value.toString()))
            .registerTypeAdapter(LocalDate.class, (com.google.gson.JsonDeserializer<LocalDate>)
                    (value, type, context) -> LocalDate.parse(value.getAsString()))
            .registerTypeAdapter(LocalTime.class, (com.google.gson.JsonSerializer<LocalTime>)
                    (value, type, context) -> new JsonPrimitive(value.toString()))
            .registerTypeAdapter(LocalTime.class, (com.google.gson.JsonDeserializer<LocalTime>)
                    (value, type, context) -> LocalTime.parse(value.getAsString()))
            .create();
    private static final Logger LOGGER = Logger.getLogger(ApiServlet.class.getName());

    protected static void writeJson(HttpServletResponse response, int status, Object value) throws IOException {
        response.setStatus(status);
        response.setCharacterEncoding("UTF-8");
        response.setContentType("application/json");
        GSON.toJson(value, response.getWriter());
    }

    protected static <T> T readBody(HttpServletRequest request, Class<T> type) throws IOException {
        try {
            T value = GSON.fromJson(request.getReader(), type);
            if (value == null) {
                throw new IllegalArgumentException("A JSON request body is required.");
            }
            return value;
        } catch (JsonParseException exception) {
            throw new IllegalArgumentException("Request body must contain valid JSON.");
        }
    }

    protected static Long pathId(HttpServletRequest request) {
        String path = request.getPathInfo();
        if (path == null || path.isBlank() || path.equals("/")) {
            return null;
        }
        String id = path.substring(1);
        if (id.isBlank() || id.contains("/")) {
            throw new IllegalArgumentException("Invalid resource path.");
        }
        try {
            return Long.parseLong(id);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Resource ID must be a whole number.");
        }
    }

    protected static Integer optionalInt(String value, String field) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Integer.valueOf(value);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(field + " must be a whole number.");
        }
    }

    protected static void notFound(HttpServletResponse response, String resource) throws IOException {
        writeJson(response, HttpServletResponse.SC_NOT_FOUND, new ErrorResponse(resource + " not found."));
    }

    protected static void handleError(HttpServletResponse response, Exception exception) throws IOException {
        if (exception instanceof IllegalArgumentException) {
            writeJson(response, HttpServletResponse.SC_BAD_REQUEST, new ErrorResponse(exception.getMessage()));
            return;
        }
        if (exception instanceof SQLIntegrityConstraintViolationException
                || exception instanceof SQLException sqlException
                && sqlException.getSQLState() != null
                && sqlException.getSQLState().startsWith("23")) {
            writeJson(response, HttpServletResponse.SC_CONFLICT,
                    new ErrorResponse("The record conflicts with existing data or linked history."));
            return;
        }
        LOGGER.log(Level.SEVERE, "API request failed", exception);
        writeJson(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                new ErrorResponse("The request could not be completed. Check the server and database logs."));
    }

    protected record ErrorResponse(String error) {
    }
}
