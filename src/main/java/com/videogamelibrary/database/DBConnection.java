package com.videogamelibrary.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class DBConnection {
    private final String url;
    private final String username;
    private final String password;

    public DBConnection() {
        this(
                setting("DB_URL", "jdbc:mysql://127.0.0.1:3306/video_game_tracker"),
                setting("DB_USER", "root"),
                setting("DB_PASSWORD", ""));
    }

    DBConnection(String url, String username, String password) {
        this.url = url;
        this.username = username;
        this.password = password;
    }

    public Connection getConnection() throws SQLException {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException exception) {
            throw new SQLException("MySQL Connector/J is missing from the application.", exception);
        }
        return DriverManager.getConnection(url, username, password);
    }

    private static String setting(String name, String defaultValue) {
        String value = System.getenv(name);
        return value == null ? defaultValue : value;
    }
}
