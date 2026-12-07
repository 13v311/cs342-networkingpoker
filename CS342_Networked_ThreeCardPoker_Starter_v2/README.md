# CS 342 — Project 3: Networked Three Card Poker

# Team MiniPekka >:) (consisting of...)
David Flores & Levell Kensey
![mini pekka img](https://images-wixmp-ed30a86b8c4ca887773594c2.wixmp.com/f/5a6af839-076e-448b-b7e8-47dcfb1f1af3/dgew8g0-3bb40d87-19df-4b09-8c22-e25fa348ff27.png/v1/fill/w_894,h_894/mini_pekka_render_by_henukim_dgew8g0-pre.png?token=eyJ0eXAiOiJKV1QiLCJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJ1cm46YXBwOjdlMGQxODg5ODIyNjQzNzNhNWYwZDQxNWVhMGQyNmUwIiwiaXNzIjoidXJuOmFwcDo3ZTBkMTg4OTgyMjY0MzczYTVmMGQ0MTVlYTBkMjZlMCIsIm9iaiI6W1t7ImhlaWdodCI6Ijw9NDA5NiIsInBhdGgiOiIvZi81YTZhZjgzOS0wNzZlLTQ0OGItYjdlOC00N2RjZmIxZjFhZjMvZGdldzhnMC0zYmI0MGQ4Ny0xOWRmLTRiMDktOGMyMi1lMjVmYTM0OGZmMjcucG5nIiwid2lkdGgiOiI8PTQwOTYifV1dLCJhdWQiOlsidXJuOnNlcnZpY2U6aW1hZ2Uub3BlcmF0aW9ucyJdfQ.5stibFKlkjGePUUkFKQQxKSIbOs6_hfmqVpXoT8QKxY)


## Change to proper directory
```bash
cd CS342_Networked_ThreeCardPoker_Starter_v2/
```

## Run the server JavaFX application
From the directory:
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

## Design Questions
### 1) Why are worker threads necessary in both applications?
Worker threads are needed so that the client and server can handle tasks without stopping everything else from running. On the client side, they allow networking operations to happen in the background so the UI doesn't freeze. On the server side, they allow multiple clients to connect and play at the same time instead of making them wait for one another.
### 2) How does the client prevent networking operations from blocking JavaFX?
The client uses worker threads to handle networking operations separately from the JavaFX Application Thread. This allows the user to continue interacting with the game while the client sends and receives information from the server. Any UI updates are then handled on the JavaFX Application Thread.
### 3) How does the server manage multiple simultaneous clients?
The server handles each client connection separately using worker threads. This allows multiple players to connect to the server and play their own games at the same time. The server also keeps track of each client so that their connections and game sessions remain separate.
### 4) Which server objects contain shared mutable state?
The client registry in `PokerServer` is a shared mutable state which is a `ConcurrentHashMap`. It stores the information about all the
clients connected to the server. This needs to be done since multiple threads access the registry when clients connect and disconnects.
### 5) What thread-safety strategy was used for the client registry?
The client registry uses a concurrent HashMap to make sure multiple threads can safely access and update it. An unprotected HashMap wouldn't work but there is one for multiple threads. This prevents different client threads from interfering with each other when adding or removing clients.
### 6) Why would an unprotected HashMap be unsafe?
A regular HashMap isn't designed to be accessed by multiple threads at the same time. If two threads try to modify it simultaneously, it could cause problems such as lost updates or inconsistent data. This is why the client registry needs some form of thread safety.
### 7) How are unexpected client disconnections handled?
If a client unexpectedly disconnects, the server detects that the connection has been closed or that communication with the client has failed. It then removes that client from the registry and cleans up the connection. This prevents disconnected clients from staying in the server's list of active players.
### 8) How were the TestFX tests designed to avoid dependence on unpredictable network behavior?
The TestFX tests focus on testing the UI without relying on an actual server connection. This makes the tests more consistent because they aren't affected by things like network delays, connection failures, or whether the server is running. Instead of an actual connection, a fake one is made.