package com.videogamelibrary.model;

import java.math.BigDecimal;

public record Game(
        int id,
        String title,
        String genre,
        String platform,
        String developer,
        int releaseYear,
        GameStatus status,
        BigDecimal rating) {
}
