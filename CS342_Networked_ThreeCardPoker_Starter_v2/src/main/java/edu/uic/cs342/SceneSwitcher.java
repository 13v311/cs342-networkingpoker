package edu.uic.cs342;

import edu.uic.cs342.controller.GameController;
import edu.uic.cs342.controller.ResultsController;
import javafx.event.ActionEvent;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;

import java.io.IOException;
import java.util.Objects;

public class SceneSwitcher {

    // Keep these in sync with where your .fxml files actually live on the classpath.
    public static final String CONNECTION_FXML = "/edu/uic/cs342/client/fxml/connection.fxml";
    public static final String GAME_FXML       = "/edu/uic/cs342/client/fxml/game.fxml";
    public static final String RESULTS_FXML    = "/edu/uic/cs342/client/fxml/results.fxml";
    public static final String RULES_FXML      = "/edu/uic/cs342/client/fxml/rules.fxml";

    private static Parent gameRoot;
    private static GameController gameController;

    private static Parent getGameRoot() throws IOException {
        if (gameRoot == null) {
            FXMLLoader loader = new FXMLLoader(requireResource(GAME_FXML));
            gameRoot = loader.load();
            gameController = loader.getController();
        }
        return gameRoot;
    }

    public static void reset() {
        gameRoot = null;
        gameController = null;
    }

    public static void switchTo(ActionEvent event, String fxmlPath) throws IOException {
        switchTo((Node) event.getSource(), fxmlPath);
    }

    public static void switchTo(Node source, String fxmlPath) throws IOException {
        Parent newRoot;

        if (fxmlPath.equals(GAME_FXML)) {
            newRoot = getGameRoot();
        } else {
            FXMLLoader loader = new FXMLLoader(requireResource(fxmlPath));
            newRoot = loader.load();

            if (fxmlPath.equals(RESULTS_FXML)) {
                getGameRoot(); // make sure GameController exists first
                ResultsController resultsController = loader.getController();
                resultsController.setGameController(gameController);
            }
        }

        source.getScene().setRoot(newRoot);
    }

    public static void switchTo(ActionEvent event, Parent newRoot) {
        Scene currentScene = ((Node) event.getSource()).getScene();
        currentScene.setRoot(newRoot);
    }

    private static java.net.URL requireResource(String path) {
        return Objects.requireNonNull(
                SceneSwitcher.class.getResource(path),
                "FXML not found on classpath: " + path);
    }
}
