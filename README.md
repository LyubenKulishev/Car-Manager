# Cars Manager

Java application for managing a `cars` table in Microsoft SQL Server.
Two front ends share the same database code (JDBC):

- **Desktop** – Java Swing window with menu, table and forms
- **Web** – browser page served by a built-in Java server (http://localhost:8080)

Both support SELECT (with search), INSERT, UPDATE and DELETE.

## Requirements

- JDK 11 or newer
- Visual Studio Code with *Extension Pack for Java*
- SQL Server (e.g. Express) reachable over TCP/IP on port 1433 with a SQL login (`sa`).
  SQL Server LocalDB is **not** supported by the JDBC driver.

The Microsoft JDBC driver is downloaded automatically by Maven.

## Setup

1. In SSMS, connect to `localhost\SQLEXPRESS` and run `sql/create_database.sql`
   (creates database `CarsDB`, table `cars` and sample data).
2. Edit `db.properties` (server, port, database, user, password).
3. Open the `CarsApp` folder in VS Code.

## Run

- Desktop: open `src/main/java/cars/Main.java` and click **Run**.
- Web: open `src/main/java/cars/WebMain.java`, click **Run**, then open
  http://localhost:8080 (keep the program running).

## Project structure

```
db.properties            connection settings
sql/create_database.sql  database script
src/main/java/cars/      Java code (CarDao = all SQL, Main/MainWindow = Swing,
                         WebMain/WebServer = web server and REST API)
src/main/resources/web/  web front end (index.html, style.css, app.js)
```

## Troubleshooting

- *Login failed for user 'sa'* – wrong password in `db.properties`, or SQL Server
  authentication / the `sa` login is not enabled.
- *Cannot open database CarsDB* – the SQL script was not run on this server.
- *localhost refused to connect* (web) – `WebMain` is not running.
