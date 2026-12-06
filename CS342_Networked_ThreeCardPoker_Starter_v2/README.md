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

## Design Questions
### 1) Why are worker threads necessary in both applications?
Worker threads are needed so that the client and server can handle tasks without stopping everything else from running. On the client side, they allow networking operations to happen in the background so the UI doesn't freeze. On the server side, they allow multiple clients to connect and play at the same time instead of making them wait for one another.
### 2) How does the client prevent networking operations from blocking JavaFX?
The client uses worker threads to handle networking operations separately from the JavaFX Application Thread. This allows the user to continue interacting with the game while the client sends and receives information from the server. Any UI updates are then handled on the JavaFX Application Thread.
### 3) How does the server manage multiple simultaneous clients?
The server handles each client connection separately using worker threads. This allows multiple players to connect to the server and play their own games at the same time. The server also keeps track of each client so that their connections and game sessions remain separate.
### 4) Which server objects contain shared mutable state?
The client registry contains shared mutable state because it stores information about all the clients currently connected to the server. Since multiple threads can access this registry when clients connect or disconnect, it needs to be protected from simultaneous modifications.
### 5) What thread-safety strategy was used for the client registry?
The client registry uses \(insert your approach here\) to make sure multiple threads can safely access and update it. This prevents different client threads from interfering with each other when adding or removing clients.
### 6) Why would an unprotected HashMap be unsafe?
A regular HashMap isn't designed to be accessed by multiple threads at the same time. If two threads try to modify it simultaneously, it could cause problems such as lost updates or inconsistent data. This is why the client registry needs some form of thread safety.
### 7) How are unexpected client disconnections handled?
If a client unexpectedly disconnects, the server detects that the connection has been closed or that communication with the client has failed. It then removes that client from the registry and cleans up the connection. This prevents disconnected clients from staying in the server's list of active players.
### 8) How were the TestFX tests designed to avoid dependence on unpredictable network behavior?
The TestFX tests focus on testing the UI without relying on an actual server connection. This makes the tests more consistent because they aren't affected by things like network delays, connection failures, or whether the server is running.