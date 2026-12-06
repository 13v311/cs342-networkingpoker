package edu.uic.cs342.client;

import edu.uic.cs342.SceneSwitcher;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;

public class ClientController {
    @FXML private TextField hostField;
    @FXML private TextField portField;
    @FXML private TextField playerNameField;
    @FXML private Label statusLabel;

    @FXML
    private void handleConnect() {
        // TODO: Validate input and connect on a worker thread.
        // TODO: Never perform blocking socket operations on the JavaFX Application Thread.
        String host = hostField.getText().trim();
        String name = playerNameField.getText().trim();

        if (host.isEmpty()) {
            statusLabel.setText("Enter a host (e.g. localhost).");
            return;
        }
        if (name.isEmpty()) {
            statusLabel.setText("Enter a player name.");
            return;
        }

        int port;
        try {
            port = Integer.parseInt(portField.getText().trim());
        } catch (NumberFormatException e) {
            statusLabel.setText("Port must be a number.");
            return;
        }
        if (port < 1 || port > 65535) {
            statusLabel.setText("Port must be between 1 and 65535.");
            return;
        }

        statusLabel.setText("Connecting...");

        // Runs on ClientSession's worker thread; both callbacks hop back to the FX thread.
        ClientSession.get().connectAsync(host, port, name,
                () -> Platform.runLater(this::openGameScreen),
                e -> Platform.runLater(() -> statusLabel.setText("Connection failed: " + e.getMessage())));
    }



    //This part if effy prob cuz the screens not ready but the client did connect

    private void openGameScreen() {
        try {
//            ClientApp.showScreen("fxml/game.fxml", "Three Card Poker — Game")
            SceneSwitcher.switchTo(statusLabel, SceneSwitcher.GAME_FXML);
        } catch (Exception e) {
            e.printStackTrace();
            Throwable root = e;
            while (root.getCause() != null) {
                root = root.getCause();
            }
            statusLabel.setText("Could not open game screen: " + root);
        }
    }

    @FXML
    private void switchToRules() throws Exception {
        //ClientApp.showScreen("fxml/rules.fxml", "Three Card Poker - Rules");
    }

//    @FXML
//    private void handlePlay() {
//        // TODO: Send the Play request to the server on a worker thread.
//    }
//
//    @FXML
//    private void handleFold() {
//        // TODO: Send the Fold request to the server on a worker thread.
//    }
//
//    @FXML
//    private void handleNewRound() {
//        // TODO: Request a new round from the server.
//    }
//
//    @FXML
//    private void showGameScreen() throws Exception {
//        ClientApp.showScreen("fxml/game.fxml", "Three Card Poker — Game");
//    }
//
//    @FXML
//    private void showResultsScreen() throws Exception {
//        ClientApp.showScreen("fxml/results.fxml", "Three Card Poker — Results");
//    }

    @FXML
    private void showConnectionScreen() throws Exception {
        ClientApp.showScreen("fxml/connection.fxml", "Three Card Poker — Connect");
    }
}
