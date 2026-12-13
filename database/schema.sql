CREATE DATABASE IF NOT EXISTS video_game_tracker
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_0900_ai_ci;

USE video_game_tracker;

CREATE TABLE IF NOT EXISTS games (
    game_id INT NOT NULL AUTO_INCREMENT,
    title VARCHAR(150) NOT NULL,
    genre VARCHAR(80) NOT NULL,
    platform VARCHAR(80) NOT NULL,
    developer VARCHAR(120) NOT NULL,
    release_year SMALLINT UNSIGNED NOT NULL,
    status ENUM('NOT_STARTED', 'PLAYING', 'COMPLETED', 'ON_HOLD') NOT NULL DEFAULT 'NOT_STARTED',
    rating DECIMAL(3, 1) NULL,
    PRIMARY KEY (game_id),
    CONSTRAINT chk_games_release_year CHECK (release_year BETWEEN 1950 AND 2100),
    CONSTRAINT chk_games_rating CHECK (rating IS NULL OR rating BETWEEN 0 AND 10),
    INDEX idx_games_title (title),
    INDEX idx_games_genre (genre),
    INDEX idx_games_platform (platform)
);

CREATE TABLE IF NOT EXISTS players (
    player_id INT NOT NULL AUTO_INCREMENT,
    player_name VARCHAR(120) NOT NULL,
    email VARCHAR(254) NOT NULL,
    registration_date DATE NOT NULL DEFAULT (CURRENT_DATE),
    PRIMARY KEY (player_id),
    UNIQUE KEY uq_players_email (email),
    INDEX idx_players_name (player_name)
);

CREATE TABLE IF NOT EXISTS play_sessions (
    session_id BIGINT NOT NULL AUTO_INCREMENT,
    player_id INT NOT NULL,
    game_id INT NOT NULL,
    session_date DATE NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NULL,
    duration_minutes INT UNSIGNED NULL,
    notes VARCHAR(1000) NULL,
    PRIMARY KEY (session_id),
    CONSTRAINT fk_sessions_player FOREIGN KEY (player_id) REFERENCES players (player_id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_sessions_game FOREIGN KEY (game_id) REFERENCES games (game_id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT chk_sessions_duration CHECK (duration_minutes IS NULL OR duration_minutes >= 0),
    INDEX idx_sessions_player_date (player_id, session_date),
    INDEX idx_sessions_game (game_id)
);
