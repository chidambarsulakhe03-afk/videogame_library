# Video Game Library Tracker

A responsive gaming-themed web application with a vanilla HTML/CSS/JavaScript frontend and a Java Servlet/JDBC backend for Apache Tomcat 10.1 and MySQL.

## Requirements

- JDK 17 or newer
- Maven 3.8 or newer
- MySQL 8.0.16 or newer
- Apache Tomcat 10.1

## Database setup

Run the schema script with a MySQL administrator account:

```powershell
mysql -u root -p < database\schema.sql
```

For local development, create a database account with access to this database rather than running Tomcat as MySQL root:

```sql
CREATE USER 'game_tracker'@'localhost' IDENTIFIED BY 'choose-a-local-password';
GRANT SELECT, INSERT, UPDATE, DELETE ON video_game_tracker.* TO 'game_tracker'@'localhost';
```

The application reads `DB_URL`, `DB_USER`, and `DB_PASSWORD` from the Tomcat process environment. Java does not load `.env` files automatically. In PowerShell, set the connection values and start Tomcat from the same terminal:

```powershell
$env:DB_URL = "jdbc:mysql://127.0.0.1:3306/video_game_tracker"
$env:DB_USER = "game_tracker"
$env:DB_PASSWORD = "choose-a-local-password"
```

## Build and run

With Node.js, Maven, JDK 17+, and Apache Tomcat 10.1 installed, set `CATALINA_HOME` to your Tomcat directory and start the app from the project root:

```powershell
$env:CATALINA_HOME = "C:\path\to\apache-tomcat-10.1"
npm run dev
```

This builds the WAR, copies it into Tomcat's `webapps` folder, and runs Tomcat in the foreground. Stop it with Ctrl+C. Configure `DB_URL`, `DB_USER`, and `DB_PASSWORD` in the same terminal if needed; the database schema must be set up first.

To build the deployable WAR manually:

```powershell
mvn clean package
```

Copy `target\video-game-library-tracker.war` into Tomcat's `webapps` folder, then start Tomcat:

```powershell
Copy-Item target\video-game-library-tracker.war "$env:CATALINA_HOME\webapps\"
& "$env:CATALINA_HOME\bin\catalina.bat" run
```

Open [http://localhost:8080/video-game-library-tracker/](http://localhost:8080/video-game-library-tracker/). To run Tomcat as a Windows service, set the same database variables for that service before starting it.

## Features

- Dashboard with database-backed counts, weekly activity, recently added games, and most-played games.
- Game CRUD, title search, genre/platform/status filters, release year, status, and 1-10 rating.
- Player CRUD and name search.
- Play-session CRUD, player filter, optional end time, automatic duration calculation (including sessions crossing midnight), and notes.
- Overall statistics and per-player playtime/history.
- Responsive pages at the application root, `/games.html`, `/players.html`, `/sessions.html`, and `/statistics.html`.

The API is served by `GameServlet`, `PlayerServlet`, `PlaySessionServlet`, and `DashboardServlet` under `/api`. Requests use JSON and JDBC `PreparedStatement`s. Inputs are validated in the service layer; duplicate email and foreign-key conflicts return HTTP 409. Tomcat logs unexpected server/database errors without returning SQL details to the browser.

No sample records are inserted. Add games and players through the UI, then record sessions. The schema uses foreign keys with restricted deletes when a game or player has session history.
