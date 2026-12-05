package edu.uic.cs342.server;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;

import java.util.ArrayList;
import java.util.List;

public class ServerController implements PokerServer.ServerListener{
    @FXML private TextField portField;
    @FXML private Label statusLabel;
    @FXML private Label clientCountLabel;
    @FXML private ListView<String> clientsList;
    @FXML private TextArea activityArea;

    private PokerServer server;

    private final List<String> clientNames = new ArrayList<>();

    @FXML
    private void handleStartServer() {
        if (server != null && server.isRunning()) {
            log("Server is already running on port " + server.getPort() + ".");
            return;
        }

        int port;
        try {
            port = Integer.parseInt(portField.getText().trim());
        } catch (NumberFormatException e) {
            statusLabel.setText("Invalid port");
            log("Port must be a number.");
            return;
        }
        if (port < 1 || port > 65535) {
            statusLabel.setText("Invalid port");
            log("Port must be between 1 and 65535.");
            return;
        }

        // start() returns right away: accepting happens on PokerServer's own thread.
        server = new PokerServer(port);
        server.setListener(this);
        log("Starting server on port " + port + "...");
        server.start();
    }

    @FXML
    private void handleStopServer() {
        // TODO: Stop accepting connections and close connected client sockets.
        if (server == null || !server.isRunning()) {
            log("Server is not running.");
            return;
        }
        log("Stopping server...");
        server.stop();
    }

    public void shutdown() {
        if (server != null) {
            server.stop();
        }
    }



    @Override
    public void onServerStarted(int port) {
        Platform.runLater(() -> statusLabel.setText("Running on port " + port));
        log("Server started on port " + port + ".");
    }

    @Override
    public void onServerStopped() {
        // stop() clears its client map without per-client events, so reset the UI here.
        Platform.runLater(() -> {
            statusLabel.setText("Server stopped");
            clientNames.clear();
            showClients(new ArrayList<>(clientNames));
        });
        log("Server stopped.");
    }

    @Override
    public void onClientConnected(String clientId) {
        Platform.runLater(() -> {
            clientNames.add(clientId);
            showClients(new ArrayList<>(clientNames));
        });
        log(clientId + " connected.");
    }

    @Override
    public void onClientDisconnected(String clientId) {
        Platform.runLater(() -> {
            clientNames.remove(clientId);
            showClients(new ArrayList<>(clientNames));
        });
        log(clientId + " disconnected.");
    }

    @Override
    public void onMessageReceived(String clientId, String message) {
        // TODO: Hand off to the poker game logic. For now just show it.
        log(clientId + ": " + message);
    }

    @Override
    public void onError(String message, Throwable cause) {
        String detail = (cause != null && cause.getMessage() != null) ? " (" + cause.getMessage() + ")" : "";
        log("ERROR: " + message + detail);
        if (server != null && !server.isRunning()) {
            // Start failed (e.g. port already in use)
            Platform.runLater(() -> statusLabel.setText("Failed to start"));
        }
    }

    // ---- UI helpers (safe to call from any thread) ----

    /** Call this from any thread when adding a message to the server activity view. */
    public void log(String message) {
        Platform.runLater(() -> activityArea.appendText(message + System.lineSeparator()));
    }

    /** Update the connected-client display from networking threads safely. */
    public void showClients(List<String> names) {
        Platform.runLater(() -> {
            clientsList.getItems().setAll(names);
            clientCountLabel.setText("Connected clients: " + names.size());
        });
    }
}
