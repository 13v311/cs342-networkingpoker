# CS 342 — Project 3: Networked Three Card Poker (Starter)

# Team MiniPekka >:) (consisting of...)
David Flores & Levell Kensey
![mini pekka img](https://images-wixmp-ed30a86b8c4ca887773594c2.wixmp.com/f/5a6af839-076e-448b-b7e8-47dcfb1f1af3/dgew8g0-3bb40d87-19df-4b09-8c22-e25fa348ff27.png/v1/fill/w_894,h_894/mini_pekka_render_by_henukim_dgew8g0-pre.png?token=eyJ0eXAiOiJKV1QiLCJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJ1cm46YXBwOjdlMGQxODg5ODIyNjQzNzNhNWYwZDQxNWVhMGQyNmUwIiwiaXNzIjoidXJuOmFwcDo3ZTBkMTg4OTgyMjY0MzczYTVmMGQ0MTVlYTBkMjZlMCIsIm9iaiI6W1t7ImhlaWdodCI6Ijw9NDA5NiIsInBhdGgiOiIvZi81YTZhZjgzOS0wNzZlLTQ0OGItYjdlOC00N2RjZmIxZjFhZjMvZGdldzhnMC0zYmI0MGQ4Ny0xOWRmLTRiMDktOGMyMi1lMjVmYTM0OGZmMjcucG5nIiwid2lkdGgiOiI8PTQwOTYifV1dLCJhdWQiOlsidXJuOnNlcnZpY2U6aW1hZ2Uub3BlcmF0aW9ucyJdfQ.5stibFKlkjGePUUkFKQQxKSIbOs6_hfmqVpXoT8QKxY)


## Requirements
- JDK 25
- Maven 3.9+
- JavaFX 25.0.4 (resolved by Maven)

## Run the server JavaFX application
From this directory:
```bash
mvn clean compile exec:java -Dexec.mainClass=edu.uic.cs342.server.ServerApp
```

## Run the client JavaFX application
In a second terminal:
```bash
mvn compile exec:java -Dexec.mainClass=edu.uic.cs342.client.ClientApp
```

## Run client TestFX tests
```bash
mvn test
```

## What is provided
- One Maven project, not a multi-module architecture.
- Java 25 and JavaFX 25.0.4 dependencies.
- FXML and CSS resource folders.
- A basic JavaFX server dashboard layout.
- Three basic client FXML screens: Connection, Game, and Results.
- Minimal application and controller class definitions.
- Empty starter networking class definitions and TODO markers.
- JUnit Jupiter and TestFX dependencies with one simple UI smoke test.

## What you are expected to design and implement
- TCP server startup, accept loop, client worker threads, and shutdown.
- TCP client connection, background reads/writes, and disconnect handling.
- The shared connected-client data structure and its thread-safety strategy.
- The communication protocol.
- Player/session state and all Three Card Poker rules.
- Server dashboard updates and connected-client display.
- Client navigation, game interaction, and rendering of server messages.
- At least eight meaningful TestFX tests of the client application.


## Suggested first steps
1. Run both JavaFX applications and inspect the FXML/CSS.
2. Complete the server socket lifecycle.
3. Design the protocol and client registry.
4. Add per-client worker threads and safe UI updates using `Platform.runLater`.
5. Implement player sessions and game rules on the server.
6. Connect the client screens to server messages.
7. Add the required TestFX tests.

