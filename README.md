# Video Game Library Tracker
Repository: `videogame_library`

A Java 17 console application for managing a MySQL video game library, players, play sessions, and activity statistics.

## Requirements

- JDK 17 or newer
- Maven 3.8+
- MySQL 8.0.16 or newer

## Database setup

Run the schema script using a MySQL account that can create databases:

```powershell
mysql -u root -p < database\schema.sql
```

By default the application connects to `jdbc:mysql://localhost:3306/video_game_tracker` as `root` with an empty password. It reads `DB_URL`, `DB_USER`, and `DB_PASSWORD` from the process environment; Java does not load `.env` files automatically, so no `.env` file is needed. Configure a different connection with environment variables:

```powershell
$env:DB_URL = "jdbc:mysql://localhost:3306/video_game_tracker"
$env:DB_USER = "your_mysql_user"
$env:DB_PASSWORD = "your_mysql_password"
```

## Build and run

```powershell
mvn compile exec:java
```

To build a JAR, use `mvn package`. The generated JAR does not bundle Connector/J, so include the dependency on the runtime classpath when launching it directly.

## Features

- Game CRUD and search by title, genre, or platform; status and optional 0-10 rating.
- Player registration, update, deletion, and name search.
- Start, finish, edit, list, and delete play sessions. Finishing a session calculates its duration; a finish time earlier than its start is treated as crossing midnight.
- Summary counts, recorded playtime, currently playing/completed counts, top 10 games, and player session history.

Game/player deletions are restricted by database foreign keys when session history references the record. Ratings and user-provided values are validated before database writes. All data queries use prepared statements.
