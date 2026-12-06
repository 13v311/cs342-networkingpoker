package edu.uic.cs342.controller;

import edu.uic.cs342.GameLogic.Dealer;
import edu.uic.cs342.GameLogic.Player;
import edu.uic.cs342.GameLogic.ThreeCardLogic;
import edu.uic.cs342.SceneSwitcher;
//import edu.uic.cs342.poker.Service.GameRules;
import edu.uic.cs342.Service.GameService;
import edu.uic.cs342.cards.Card;
import edu.uic.cs342.client.ClientSession;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;

import java.io.IOException;
import java.util.Comparator;

public class ResultsController {

    @FXML
    private Label playerLabel;

    @FXML
    private Button continueButton;

    @FXML
    private Button menuButton;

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
    private Label decisionLabel2;

    @FXML
    private Label anteLabel2;

    @FXML
    private Label playLabel2;

    @FXML
    private Label ppLabel2;

    @FXML
    private Label totalLabel2;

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

    private String handRankLine(Player player){
        ThreeCardLogic.HandRank ranking = ThreeCardLogic.evalHand(player.getHand());

        return switch (ranking) {
            case STRAIGHT_FLUSH -> "Straight Flush";
            case THREE_OF_KIND -> "Three of a Kind";
            case STRAIGHT -> "Straight";
            case FLUSH -> "Flush";
            case PAIR -> "Pair";
            case HIGH_CARD -> {
                Card highest = player.getHand().stream()
                        .max(Comparator.comparingInt(Card::getValue))
                        .orElseThrow();

                yield "High Card: " + highest.rank();
            }
        };

    }

    private String handRankLine(Dealer dealer){
        ThreeCardLogic.HandRank ranking = ThreeCardLogic.evalHand(dealer.getHand());

        return switch (ranking) {
            case STRAIGHT_FLUSH -> "Straight Flush";
            case THREE_OF_KIND -> "Three of a Kind";
            case STRAIGHT -> "Straight";
            case FLUSH -> "Flush";
            case PAIR -> "Pair";
            case HIGH_CARD -> {
                Card highest = dealer.getHand().stream()
                        .max(Comparator.comparingInt(Card::getValue))
                        .orElseThrow();

                yield "High Card: " + highest.rank();
            }
        };

    }

    @FXML
    private void switchToMenu(ActionEvent event) {
        // The server answers GOODBYE and closes the connection; GameController's disconnect
        // handler then takes us back to the connect screen.
        ClientSession.get().sendAsync("QUIT", e -> { });
    }

    @FXML
    private void continueGame(ActionEvent event) throws IOException {
        ClientSession.get().sendAsync("NEW_ROUND", e -> { });
        SceneSwitcher.switchTo(event, SceneSwitcher.GAME_FXML);
    }


}
