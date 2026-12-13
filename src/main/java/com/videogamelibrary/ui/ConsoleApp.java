package com.videogamelibrary.ui;

import com.videogamelibrary.model.Game;
import com.videogamelibrary.model.GameStatus;
import com.videogamelibrary.model.PlaySession;
import com.videogamelibrary.model.PlayedGame;
import com.videogamelibrary.model.Player;
import com.videogamelibrary.repository.GameRepository;
import com.videogamelibrary.repository.PlayerRepository;
import com.videogamelibrary.repository.SessionRepository;
import com.videogamelibrary.repository.StatisticsRepository;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

public final class ConsoleApp {
    private final ConsoleInput input = new ConsoleInput();
    private final GameRepository games;
    private final PlayerRepository players;
    private final SessionRepository sessions;
    private final StatisticsRepository statistics;

    public ConsoleApp(GameRepository games, PlayerRepository players,
                      SessionRepository sessions, StatisticsRepository statistics) {
        this.games = games;
        this.players = players;
        this.sessions = sessions;
        this.statistics = statistics;
    }

    public void run() {
        System.out.println("Video Game Library Tracker");
        boolean running = true;
        while (running) {
            printMainMenu();
            int choice = input.readInt("Choose an option: ");
            try {
                switch (choice) {
                    case 1 -> gameMenu();
                    case 2 -> playerMenu();
                    case 3 -> sessionMenu();
                    case 4 -> statisticsMenu();
                    case 0 -> running = false;
                    default -> System.out.println("Choose an option from the menu.");
                }
            } catch (SQLException | IllegalArgumentException exception) {
                System.out.println("Operation failed: " + exception.getMessage());
            }
        }
        System.out.println("Goodbye.");
    }

    private void gameMenu() throws SQLException {
        boolean back = false;
        while (!back) {
            System.out.println("\nGames: 1) List  2) Add  3) Update  4) Delete  5) Search  0) Back");
            switch (input.readInt("Choose an option: ")) {
                case 1 -> printGames(games.findAll());
                case 2 -> addGame();
                case 3 -> updateGame();
                case 4 -> deleteGame();
                case 5 -> printGames(games.search(input.readRequired("Search title, genre, or platform: ")));
                case 0 -> back = true;
                default -> System.out.println("Choose an option from the menu.");
            }
        }
    }

    private void addGame() throws SQLException {
        GameFields fields = readGameFields();
        int id = games.create(fields.title, fields.genre, fields.platform, fields.developer,
                fields.year, fields.status, fields.rating);
        System.out.println("Game added with ID " + id + ".");
    }

    private void updateGame() throws SQLException {
        int id = input.readInt("Game ID to update: ");
        Optional<Game> existing = games.findById(id);
        if (existing.isEmpty()) {
            System.out.println("No game found with that ID.");
            return;
        }
        GameFields fields = readGameFields();
        if (games.update(id, fields.title, fields.genre, fields.platform, fields.developer,
                fields.year, fields.status, fields.rating)) {
            System.out.println("Game updated.");
        }
    }

    private GameFields readGameFields() {
        String title = input.readRequired("Title: ");
        String genre = input.readRequired("Genre: ");
        String platform = input.readRequired("Platform: ");
        String developer = input.readRequired("Developer: ");
        int year = input.readInt("Release year: ");
        GameStatus status = readStatus();
        BigDecimal rating = input.readRating();
        return new GameFields(title, genre, platform, developer, year, status, rating);
    }

    private void deleteGame() throws SQLException {
        int id = input.readInt("Game ID to delete: ");
        if (!input.confirm("Delete game " + id + "?")) {
            return;
        }
        System.out.println(games.delete(id) ? "Game deleted." : "No game found with that ID.");
    }

    private void playerMenu() throws SQLException {
        boolean back = false;
        while (!back) {
            System.out.println("\nPlayers: 1) List  2) Register  3) Update  4) Delete  5) Search by name  0) Back");
            switch (input.readInt("Choose an option: ")) {
                case 1 -> printPlayers(players.findAll());
                case 2 -> {
                    int id = players.create(input.readRequired("Player name: "),
                            input.readRequired("Email: "));
                    System.out.println("Player registered with ID " + id + ".");
                }
                case 3 -> updatePlayer();
                case 4 -> deletePlayer();
                case 5 -> printPlayers(players.search(input.readRequired("Player name: ")));
                case 0 -> back = true;
                default -> System.out.println("Choose an option from the menu.");
            }
        }
    }

    private void updatePlayer() throws SQLException {
        int id = input.readInt("Player ID to update: ");
        if (players.findById(id).isEmpty()) {
            System.out.println("No player found with that ID.");
            return;
        }
        boolean updated = players.update(id,
                input.readRequired("New player name: "),
                input.readRequired("New email: "));
        System.out.println(updated ? "Player updated." : "No player found with that ID.");
    }

    private void deletePlayer() throws SQLException {
        int id = input.readInt("Player ID to delete: ");
        if (!input.confirm("Delete player " + id + "?")) {
            return;
        }
        System.out.println(players.delete(id) ? "Player deleted."
                : "No player found with that ID. Players with session history cannot be deleted.");
    }

    private void sessionMenu() throws SQLException {
        boolean back = false;
        while (!back) {
            System.out.println("\nSessions: 1) Start  2) Finish  3) List history  4) Edit  5) Delete  0) Back");
            switch (input.readInt("Choose an option: ")) {
                case 1 -> startSession();
                case 2 -> finishSession();
                case 3 -> listSessions();
                case 4 -> updateSession();
                case 5 -> deleteSession();
                case 0 -> back = true;
                default -> System.out.println("Choose an option from the menu.");
            }
        }
    }

    private void startSession() throws SQLException {
        List<Player> allPlayers = players.findAll();
        List<Game> allGames = games.findAll();
        if (allPlayers.isEmpty() || allGames.isEmpty()) {
            System.out.println("Add at least one player and one game before starting a session.");
            return;
        }
        printPlayers(allPlayers);
        int playerId = input.readInt("Player ID: ");
        printGames(allGames);
        int gameId = input.readInt("Game ID: ");
        long id = sessions.start(playerId, gameId,
                input.readDate("Session date", LocalDate.now()),
                input.readTime("Start time", LocalTime.now().withSecond(0).withNano(0)),
                input.readOptional("Notes (optional): "));
        System.out.println("Session started with ID " + id + ".");
    }

    private void finishSession() throws SQLException {
        long id = input.readLong("Session ID to finish: ");
        LocalTime endTime = input.readTime("End time", LocalTime.now().withSecond(0).withNano(0));
        System.out.println(sessions.finish(id, endTime)
                ? "Session finished and duration calculated."
                : "No open session found with that ID.");
    }

    private void listSessions() throws SQLException {
        if (input.confirm("Show all sessions?")) {
            printSessions(sessions.findAll());
            return;
        }
        int playerId = input.readInt("Player ID: ");
        printSessions(sessions.findByPlayer(playerId));
    }

    private void updateSession() throws SQLException {
        long id = input.readLong("Session ID to edit: ");
        Optional<PlaySession> found = sessions.findById(id);
        if (found.isEmpty()) {
            System.out.println("No session found with that ID.");
            return;
        }
        PlaySession current = found.get();
        printPlayers(players.findAll());
        int playerId = input.readInt("Player ID [" + current.playerId() + "]: ");
        if (playerId == 0) {
            playerId = current.playerId();
        }
        printGames(games.findAll());
        int gameId = input.readInt("Game ID [" + current.gameId() + "]: ");
        if (gameId == 0) {
            gameId = current.gameId();
        }
        LocalDate date = input.readDate("Session date", current.sessionDate());
        LocalTime start = input.readTime("Start time", current.startTime());
        LocalTime end = input.readOptionalTime("End time", current.endTime());
        String notes = input.readLine("Notes [" + (current.notes() == null ? "" : current.notes())
                + "] ('-' to clear): ");
        if (notes.isBlank()) {
            notes = current.notes();
        } else if (notes.equals("-")) {
            notes = null;
        }
        boolean updated = sessions.update(id, playerId, gameId, date, start, end, notes);
        System.out.println(updated ? "Session updated." : "No session found with that ID.");
    }

    private void deleteSession() throws SQLException {
        long id = input.readLong("Session ID to delete: ");
        if (!input.confirm("Delete session " + id + "?")) {
            return;
        }
        System.out.println(sessions.delete(id) ? "Session deleted." : "No session found with that ID.");
    }

    private void statisticsMenu() throws SQLException {
        boolean back = false;
        while (!back) {
            System.out.println("\nStatistics: 1) Summary  2) Most played games  3) Player history  0) Back");
            switch (input.readInt("Choose an option: ")) {
                case 1 -> printSummary();
                case 2 -> printMostPlayed();
                case 3 -> printPlayerHistory();
                case 0 -> back = true;
                default -> System.out.println("Choose an option from the menu.");
            }
        }
    }

    private void printSummary() throws SQLException {
        long minutes = statistics.totalMinutesPlayed();
        System.out.println("Games: " + statistics.count("games"));
        System.out.println("Players: " + statistics.count("players"));
        System.out.println("Sessions: " + statistics.count("play_sessions"));
        System.out.printf("Recorded playtime: %d hours %d minutes%n", minutes / 60, minutes % 60);
        System.out.println("Currently playing: " + statistics.countGamesWithStatus("PLAYING"));
        System.out.println("Completed games: " + statistics.countGamesWithStatus("COMPLETED"));
    }

    private void printMostPlayed() throws SQLException {
        List<PlayedGame> result = statistics.mostPlayedGames(10);
        System.out.println("\nMost played games (top 10):");
        for (PlayedGame game : result) {
            System.out.printf("#%d %-30s %d h %d min%n", game.gameId(), game.title(),
                    game.durationMinutes() / 60, game.durationMinutes() % 60);
        }
    }

    private void printPlayerHistory() throws SQLException {
        int id = input.readInt("Player ID: ");
        Optional<Player> player = players.findById(id);
        if (player.isEmpty()) {
            System.out.println("No player found with that ID.");
            return;
        }
        System.out.println("Gaming history for " + player.get().name() + ":");
        printSessions(statistics.playerHistory(id));
    }

    private GameStatus readStatus() {
        GameStatus[] values = GameStatus.values();
        System.out.println("Status:");
        for (int i = 0; i < values.length; i++) {
            System.out.println((i + 1) + ") " + values[i].name().replace('_', ' '));
        }
        while (true) {
            try {
                return GameStatus.fromMenuChoice(input.readInt("Choose status: "));
            } catch (IllegalArgumentException exception) {
                System.out.println(exception.getMessage());
            }
        }
    }

    private static void printMainMenu() {
        System.out.println("\n1) Game management");
        System.out.println("2) Player management");
        System.out.println("3) Play sessions");
        System.out.println("4) Gaming statistics");
        System.out.println("0) Exit");
    }

    private static void printGames(List<Game> result) {
        if (result.isEmpty()) {
            System.out.println("No games found.");
            return;
        }
        System.out.println("\nID | Title | Genre | Platform | Developer | Year | Status | Rating");
        for (Game game : result) {
            System.out.printf("%d | %s | %s | %s | %s | %d | %s | %s%n",
                    game.id(), game.title(), game.genre(), game.platform(), game.developer(),
                    game.releaseYear(), game.status(), game.rating() == null ? "Not rated" : game.rating());
        }
    }

    private static void printPlayers(List<Player> result) {
        if (result.isEmpty()) {
            System.out.println("No players found.");
            return;
        }
        System.out.println("\nID | Name | Email | Registered");
        for (Player player : result) {
            System.out.printf("%d | %s | %s | %s%n",
                    player.id(), player.name(), player.email(), player.registrationDate());
        }
    }

    private static void printSessions(List<PlaySession> result) {
        if (result.isEmpty()) {
            System.out.println("No sessions found.");
            return;
        }
        System.out.println("\nID | Player | Game | Date | Start | End | Duration | Notes");
        for (PlaySession session : result) {
            String duration = session.durationMinutes() == null
                    ? "In progress" : session.durationMinutes() + " min";
            System.out.printf("%d | %s (#%d) | %s (#%d) | %s | %s | %s | %s | %s%n",
                    session.id(), session.playerName(), session.playerId(), session.gameTitle(), session.gameId(),
                    session.sessionDate(), session.startTime(), session.endTime() == null ? "-" : session.endTime(),
                    duration, session.notes() == null ? "" : session.notes());
        }
    }

    private record GameFields(String title, String genre, String platform, String developer,
                              int year, GameStatus status, BigDecimal rating) {
    }
}
