package edu.uic.cs342.server;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * Starter type for one connected client.
 * Students should implement Runnable (or an equivalent worker abstraction).
 */


public class ClientHandler implements Runnable {

    public interface Callback {
        void onMessage(ClientHandler handler, String message);
        void onDisconnect(ClientHandler handler);
        void onError(ClientHandler handler, String message, Throwable cause);
    }

    private final String id;
    private final Socket socket;
    private final PrintWriter out;
    private final Callback callback;
    private volatile boolean closed = false;

    ClientHandler(String id, Socket socket, Callback callback) throws IOException {
        this.id = id;
        this.socket = socket;
        this.out = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
        this.callback = callback;
    }

    @Override
    public void run() {
        try (BufferedReader in = new BufferedReader(
                new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while (!closed && (line = in.readLine()) != null) {
                callback.onMessage(this, line);
            }
        } catch (IOException e) {
            // If we closed the socket ourselves, this is expected and not an error.
            if (!closed) {
                callback.onError(this, "Connection error for " + id, e);
            }
        } finally {
            close();
            callback.onDisconnect(this);
        }
    }

    public String getId(){
        return id;
    }

    /** PrintWriter is synchronized internally, so concurrent sends are safe. */
    void send(String message) {
        out.println(message);
        if (out.checkError()) {
            close(); // write failed; reader thread will clean up
        }
    }

    void close() {
        try {
            socket.close();
        } catch (IOException ignored) {
            // already closed
        }
    }
}
