package edu.uic.cs342.controller;

import edu.uic.cs342.SceneSwitcher;
import edu.uic.cs342.client.ClientSession;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Label;

import java.io.IOException;

public class ResultsController {

    @FXML
    private Label decisionLabel1;

    @FXML
    private Label anteLabel1;

    @FXML
    private Label playLabel1;

    @FXML
    private Label ppLabel1;

    @FXML
    private Label totalLabel1;


    @FXML
    private Label winner;

    @FXML
    private Label winnerHow;


    private GameController gameController;

    public void setGameController(GameController gameController) {
        this.gameController = gameController;
    }


    public void updateResults(RoundResults r) {
        String player = RoundResults.prettyRank(r.playerHandRank());
        String dealer = RoundResults.prettyRank(r.dealerHandRank());

        switch (r.outcome()) {
            case "WIN" -> {
                winner.setText("You Win!");
                winnerHow.setText("Your " + player + " beats the dealer's " + dealer);
            }
            case "LOSE" -> {
                winner.setText("Dealer Wins");
                winnerHow.setText("Dealer's " + dealer + " beats your " + player);
            }
            case "PUSH" -> {
                winner.setText("Push");
                winnerHow.setText("Your " + player + " ties the dealer's " + dealer);
            }
            case "FOLD" -> {
                winner.setText("You Folded");
                winnerHow.setText("You lose your ante and Pair Plus");
            }
            case "DEALER_NO_QUALIFY" -> {
                winner.setText("Dealer Does Not Qualify");
                winnerHow.setText("Your ante pays 1:1 and your play wager is returned");
            }
            default -> {
                winner.setText(r.outcome());
                winnerHow.setText("");
            }
        }

        decisionLabel1.setText("FOLD".equals(r.outcome()) ? "Folded" : "Played");
        anteLabel1.setText(RoundResults.money(r.anteResult()));
        playLabel1.setText(RoundResults.money(r.playResult()));
        ppLabel1.setText(RoundResults.money(r.pairPlusResult()));
        totalLabel1.setText(RoundResults.money(r.totalWinnings()));
    }

    @FXML
    private void switchToMenu(ActionEvent event) {
        ClientSession.get().sendAsync("QUIT", e -> { });
    }

    @FXML
    private void continueGame(ActionEvent event) throws IOException {
        ClientSession.get().sendAsync("NEW_ROUND", e -> { });
        SceneSwitcher.switchTo(event, SceneSwitcher.GAME_FXML);
    }


}
