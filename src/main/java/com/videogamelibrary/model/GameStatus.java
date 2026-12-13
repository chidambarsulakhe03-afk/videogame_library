package com.videogamelibrary.model;

public enum GameStatus {
    NOT_STARTED,
    PLAYING,
    COMPLETED,
    ON_HOLD;

    public static GameStatus fromMenuChoice(int choice) {
        GameStatus[] values = values();
        if (choice < 1 || choice > values.length) {
            throw new IllegalArgumentException("Choose a status from 1 to " + values.length + ".");
        }
        return values[choice - 1];
    }
}
