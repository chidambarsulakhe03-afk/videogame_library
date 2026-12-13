package com.videogamelibrary.service;

import com.videogamelibrary.dao.GameDAO;
import com.videogamelibrary.database.DBConnection;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertThrows;

class GameServiceTest {
    private final GameService games = new GameService(new GameDAO(new DBConnection()));

    @Test
    void rejectsInvalidRatingBeforeOpeningDatabaseConnection() {
        assertThrows(IllegalArgumentException.class, () -> games.create(
                "Arcade", "Action", "PC", "Studio", 2024, "PLAYING", BigDecimal.ZERO));
    }

    @Test
    void rejectsMissingTitleBeforeOpeningDatabaseConnection() {
        assertThrows(IllegalArgumentException.class, () -> games.create(
                " ", "Action", "PC", "Studio", 2024, "PLAYING", BigDecimal.TEN));
    }
}
