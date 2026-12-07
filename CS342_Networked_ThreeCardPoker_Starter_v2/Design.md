# Concurrency and Synchronization Design.

#### The design follows the principle of blocking network calls that never run on the JavaFX application's thread.
#### Shared data are thread-safe using Atomics, volatile, and concurrent methods.
#### Also, when it is possible, keep data owned by one thread and other threads unable to
access it.

### Threads for Server:

- JavaFX Application
- Accept (looping thread to accept new clients)
- One worker thread per client

### Threads for Client:

- JavaFX Application
- Executer (Runs connect and send)
- Listener (listens for the server)

The reason the clients need their own threads is to avoid blocking and for each game
to be independent of other clients
