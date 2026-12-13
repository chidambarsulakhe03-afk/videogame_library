package com.videogamelibrary.controller;

import com.videogamelibrary.model.Player;
import com.videogamelibrary.model.PlaySession;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertTrue;

class ApiServletTest {
    @Test
    void serializesRecordsAndJavaTimeValuesAsJson() {
        Player player = new Player(3, "Ada", "ada@example.com", LocalDate.of(2026, 12, 13));
        PlaySession session = new PlaySession(
                7, 3, "Ada", 5, "Arcade", LocalDate.of(2026, 12, 13),
                LocalTime.of(20, 15), null, null, null);

        assertTrue(ApiServlet.GSON.toJson(player).contains("\"registrationDate\":\"2026-12-13\""));
        assertTrue(ApiServlet.GSON.toJson(session).contains("\"startTime\":\"20:15\""));
    }
}
