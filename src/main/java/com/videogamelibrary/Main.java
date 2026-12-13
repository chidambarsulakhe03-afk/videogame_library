package com.videogamelibrary;

import com.videogamelibrary.db.Database;
import com.videogamelibrary.repository.GameRepository;
import com.videogamelibrary.repository.PlayerRepository;
import com.videogamelibrary.repository.SessionRepository;
import com.videogamelibrary.repository.StatisticsRepository;
import com.videogamelibrary.ui.ConsoleApp;

public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        Database database = new Database();
        ConsoleApp app = new ConsoleApp(
                new GameRepository(database),
                new PlayerRepository(database),
                new SessionRepository(database),
                new StatisticsRepository(database));
        app.run();
    }
}
