package com.videogamelibrary.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class Database {
    private final String url;
    private final String username;
    private final String password;

    public Database() {
        this(
                setting("DB_URL", "jdbc:mysql://localhost:3306/video_game_tracker"),
                setting("DB_USER", "root"),
                setting("DB_PASSWORD", ""));
    }

    Database(String url, String username, String password) {
        this.url = url;
        this.username = username;
        this.password = password;
    }

    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url, username, password);
    }

    private static String setting(String name, String defaultValue) {
        String value = System.getenv(name);
        return value == null ? defaultValue : value;
    }
}
