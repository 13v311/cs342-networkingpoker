package edu.uic.cs342.server;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class ServerController implements PokerServer.ServerListener {
    @FXML private TextField portField;
    @FXML private Label statusLabel;
    @FXML private Label clientCountLabel;
    @FXML private ListView<String> clientsList;
    @FXML private TextArea activityArea;

    private PokerServer server;
    private GameCoordinator coordinator;

    /** Both of these are only touched on the JavaFX thread. */
    private final Set<String> connectedIds = new LinkedHashSet<>();
    private final Map<String, String> playerNames = new HashMap<>();

    @FXML
    private void initialize() {
        statusLabel.setText("Server stopped");
        showClients(List.of());
    }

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

        PokerServer newServer = new PokerServer(port);
        newServer.setListener(this);

        // The coordinator owns the game logic; this tells it how to reach the network and UI
        coordinator = new GameCoordinator(new GameCoordinator.Host() {
            @Override
            public void send(String clientId, String line) {
                newServer.sendTo(clientId, line);
            }

            @Override
            public void disconnect(String clientId) {
                newServer.disconnect(clientId);
            }

            @Override
            public void log(String message) {
                ServerController.this.log(message);
            }

            @Override
            public void playerNamed(String clientId, String name) {
                Platform.runLater(() -> {
                    playerNames.put(clientId, name);
                    refreshClients();
                });
            }
        });

        server = newServer;
        log("Starting server on port " + port + "...");
        server.start();
    }

    @FXML
    private void handleStopServer() {
        if (server == null || !server.isRunning()) {
            log("Server is not running.");
            return;
        }
        log("Stopping server...");
        server.stop();
    }

    /** Call from the Application's stop() so sockets are released when the window closes. */
    public void shutdown() {
        if (server != null) {
            server.stop();
        }
    }

    // ---- PokerServer.ServerListener (called from networking threads) ----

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
            connectedIds.clear();
            playerNames.clear();
            refreshClients();
        });
        log("Server stopped.");
    }

    @Override
    public void onClientConnected(String clientId) {
        GameCoordinator c = coordinator;
        if (c != null) {
            c.clientConnected(clientId);
        }
        Platform.runLater(() -> {
            connectedIds.add(clientId);
            refreshClients();
        });
        log("Client " + clientId + " connected.");
    }

    @Override
    public void onClientDisconnected(String clientId) {
        GameCoordinator c = coordinator;
        if (c != null) {
            c.clientDisconnected(clientId);
        }
        Platform.runLater(() -> {
            connectedIds.remove(clientId);
            playerNames.remove(clientId);
            refreshClients();
        });
        log("Client " + clientId + " disconnected.");
    }

    @Override
    public void onMessageReceived(String clientId, String message) {
        log(clientId + ": " + message);
        GameCoordinator c = coordinator;
        if (c != null) {
            c.handleMessage(clientId, message);
        }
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

    // ---- UI helpers ----

    /** Rebuilds the client list from connectedIds/playerNames. Call on the JavaFX thread. */
    private void refreshClients() {
        List<String> labels = new ArrayList<>();
        for (String id : connectedIds) {
            String name = playerNames.get(id);
            labels.add(name != null ? name + " (" + id + ")" : id);
        }
        showClients(labels);
    }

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