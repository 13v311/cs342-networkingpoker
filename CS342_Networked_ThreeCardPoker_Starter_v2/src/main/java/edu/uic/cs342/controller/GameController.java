package edu.uic.cs342.controller;

import edu.uic.cs342.GameLogic.ThreeCardLogic;
import edu.uic.cs342.SceneSwitcher;
import edu.uic.cs342.ThemeManager;
import edu.uic.cs342.cards.Card;
import edu.uic.cs342.client.ClientSession;
import javafx.animation.*;
import javafx.application.Platform;
import javafx.geometry.Point2D;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Pane;

import javafx.stage.Window;
import javafx.util.Duration;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;



public class GameController {

    @FXML
    private Button ThemeButton;

    @FXML
    private Button PlayButton1;

    @FXML
    private Button FoldButton1;


    @FXML
    private Button DealButton;

    @FXML
    private TextField anteField1;


    @FXML
    private ImageView deckCard;

    @FXML
    private TextField pairPlusField1;


    @FXML
    private Label errorMessage;

    @FXML
    private ImageView p1Card1;

    @FXML
    private ImageView p1Card2;

    @FXML
    private ImageView p1Card3;

    @FXML
    private ImageView dealerCard1;

    @FXML
    private ImageView dealerCard2;

    @FXML
    private ImageView dealerCard3;

    @FXML
    private Label HandLabel1;


    @FXML
    private Label TotalLabel1;

    @FXML
    private Label WinningsLabel1;


    @FXML
    private Label dealerQualifyLabel;

    private static final String CARD_IMAGE_DIR = "/edu/uic/cs342/images/PNG-cards-1.3/";
    private static final int MIN_BET = 5;
    private static final int MAX_BET = 25;

    private ImageView[] p1Cards;

    private ImageView[] dealerCards;

    private String phase = "";
    private int balance = 100;
    /** True between sending a request and the server's answer, so double clicks do nothing. */
    private boolean requestPending = false;

    private String playerRank = "";
    private String dealerRank = "";
    private boolean dealerQualifies = false;
    private List<String> dealerCardCodes = List.of();

    private RoundResults lastResult;
    private boolean revealDone = false;
    private boolean resultsScheduled = false;

    public static boolean isNumeric(String str) {
        if (str == null || str.isBlank()) {
            return false;
        }
        try {
            Integer.parseInt(str);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }


    public void initialize() throws IOException {

        errorMessage.setText("");

        TotalLabel1.setText("$100");
        WinningsLabel1.setText("$0");
        dealerQualifyLabel.setText("");

        p1Cards = new ImageView[] {p1Card1, p1Card2, p1Card3};
        dealerCards = new ImageView[] {dealerCard1, dealerCard2, dealerCard3};

        setActive(DealButton, false);
        setActive(PlayButton1, false);
        setActive(FoldButton1, false);
        showDealButton(true);


        ClientSession session = ClientSession.get();
        session.setDisconnectHandler(() -> Platform.runLater(this::onDisconnected));
        session.setMessageHandler(message -> Platform.runLater(() -> onServerMessage(message)));

        dealCardSequence();
    }

    private void onServerMessage(String message) {
        String[] p = message.split("\\|", -1);
        try {
            switch (p[0]) {
                case "WELCOME" -> { /* p[1] is our client id; nothing to show yet */ }
                case "STATE" -> onState(p[1], Integer.parseInt(p[2]), Integer.parseInt(p[3]));
                case "CARDS" -> onCards(p);
                case "RESULT" -> onResult(p);
                case "ERROR" -> {
                    requestPending = false;
                    errorMessage.setText(p.length > 1 ? p[1] : "Something went wrong.");
                }
                case "GOODBYE" -> { /* the disconnect handler takes us back to the connect screen */ }
                default -> System.err.println("Unknown server message: " + message);
            }
        } catch (RuntimeException e) {
            System.err.println("Could not handle server message '" + message + "': " + e);
        }
    }

    private void onState(String newPhase, int newBalance, int winnings) {
        phase = newPhase;
        balance = newBalance;
        requestPending = false;

        TotalLabel1.setText(RoundResults.money(balance));
        WinningsLabel1.setText(RoundResults.money(winnings));

        switch (newPhase) {
            case "WAGERING" -> {
                lastResult = null;
                revealDone = false;
                resultsScheduled = false;
                HandLabel1.setText("");
                dealerQualifyLabel.setText("");
                errorMessage.setText("");

                showDealButton(true);
                setActive(DealButton, true);
                setActive(PlayButton1, false);
                setActive(FoldButton1, false);
                anteField1.setEditable(true);
                pairPlusField1.setEditable(true);
            }
            case "DECIDING" -> {
                errorMessage.setText("");
                showDealButton(false);
                setActive(DealButton, false);
                setActive(PlayButton1, true);
                setActive(FoldButton1, true);
                anteField1.setEditable(false);
                pairPlusField1.setEditable(false);
            }
            case "RESULTS" -> {
                showDealButton(false);
                setActive(DealButton, false);
                setActive(PlayButton1, false);
                setActive(FoldButton1, false);
                emphasizeText(WinningsLabel1);
                emphasizeText(TotalLabel1);
            }
            default -> { }
        }
    }

    private void onCards(String[] p) {
        if ("PLAYER".equals(p[1])) {
            playerRank = p[3];
            showPlayerCards(parseCards(p[2]));
            HandLabel1.setText(RoundResults.prettyRank(playerRank));
        } else if ("DEALER".equals(p[1])) {
            dealerCardCodes = parseCards(p[2]);
            dealerRank = p[3];
            dealerQualifies = Boolean.parseBoolean(p[4]);
            showDealerCards();
        }
    }

    private void onResult(String[] p) {
        lastResult = new RoundResults(
                p[1],
                Integer.parseInt(p[2]),
                Integer.parseInt(p[3]),
                Integer.parseInt(p[4]),
                Integer.parseInt(p[5]),
                Integer.parseInt(p[6]),
                Integer.parseInt(p[7]),
                playerRank,
                dealerRank,
                dealerQualifies);
        maybeShowResults();
    }

    private void maybeShowResults() {
        if (lastResult == null || !revealDone || resultsScheduled) {
            return;
        }
        resultsScheduled = true;
        transitionToResults();
    }

    private void onDisconnected() {
        // The connection ended (we quit, or the server went away). Go back to the connect
        // screen from whichever screen is showing, and forget this game screen.
        SceneSwitcher.reset();
        for (Window window : Window.getWindows()) {
            if (window.isShowing() && window.getScene() != null) {
                try {
                    SceneSwitcher.switchTo(window.getScene().getRoot(), SceneSwitcher.CONNECTION_FXML);
                } catch (IOException e) {
                    e.printStackTrace();
                }
                return;
            }
        }
    }


    @FXML
    private void deal() {
        if (requestPending || !"WAGERING".equals(phase)) {
            return;
        }
        if (checkFields()) {
            int ante = Integer.parseInt(anteField1.getText().trim());
            int pairPlus = Integer.parseInt(pairPlusField1.getText().trim());
            send("BET|" + ante + "|" + pairPlus);
        }
    }

    @FXML
    private void play1() {
        if (requestPending || !"DECIDING".equals(phase)) {
            return;
        }
        send("PLAY");
    }

    @FXML
    private void fold1() {
        if (requestPending || !"DECIDING".equals(phase)) {
            return;
        }
        send("FOLD");
    }

    private void send(String message) {
        requestPending = true;
        errorMessage.setText("");
        ClientSession.get().sendAsync(message, e -> Platform.runLater(() -> {
            requestPending = false;
            errorMessage.setText("Could not reach the server: " + e.getMessage());
        }));
    }

    private boolean checkFields() {
        String ante = anteField1.getText().trim();
        String pp = pairPlusField1.getText().trim();
        if (ante.isEmpty() || pp.isEmpty()) {
            errorMessage.setText("Please enter an amount for both ante and pair plus fields.");
            return false;
        } else if (!isNumeric(ante) || !isNumeric(pp)) {
            errorMessage.setText("Please enter a numeric value.");
            return false;
        }

        int anteInt = Integer.parseInt(ante);
        int ppInt = Integer.parseInt(pp);

        if (anteInt < MIN_BET || ppInt < MIN_BET || anteInt > MAX_BET || ppInt > MAX_BET) {
            errorMessage.setText("Please enter amounts between " + MIN_BET + " & " + MAX_BET + " inclusive.");
            return false;
        }
        // The play wager equals the ante, so the player must be able to cover both
        if (anteInt * 2 + ppInt > balance) {
            errorMessage.setText("Not enough funds: the play wager equals your ante.");
            return false;
        }
        return true;
    }

    @FXML
    private void switchTheme() {
        Scene scene = ThemeButton.getScene();
        ThemeManager.toggleTheme(scene);
    }

    @FXML
    private void switchToRules(ActionEvent event) throws IOException {
        SceneSwitcher.switchTo(event, SceneSwitcher.RULES_FXML);
    }


    private TranslateTransition dealCardTransition(ImageView card) {

        Point2D deckScenePosition = deckCard.localToScene(0, 0);

        Pane playerPane = (Pane) card.getParent();
        Point2D deckPanePosition = playerPane.sceneToLocal(deckScenePosition);

        double startX = deckPanePosition.getX() - card.getLayoutX();
        double startY = deckPanePosition.getY() - card.getLayoutY();

        card.setTranslateX(startX);
        card.setTranslateY(startY);

        TranslateTransition transition =
                new TranslateTransition(Duration.seconds(0.5), card);

        transition.setToX(0);
        transition.setToY(0);

        return transition;
    }

    private void dealCardSequence() {
        Platform.runLater(() -> {
            //each comment represents the intended position the cards are meant to get to, from a starting pos of 400, 0 for dealer cards
            SequentialTransition sequence = new SequentialTransition();
            sequence.getChildren().add(dealCardTransition(dealerCard1)); //300, 100
            sequence.getChildren().add(dealCardTransition(dealerCard2)); //400, 100
            sequence.getChildren().add(dealCardTransition(dealerCard3)); //500, 100

            //p1 cards
            sequence.getChildren().add(dealCardTransition(p1Card1)); //100, 0
            sequence.getChildren().add(dealCardTransition(p1Card2));//200, 0
            sequence.getChildren().add(dealCardTransition(p1Card3));//300, 0

            sequence.play();
        });

    }

    private Animation fadeSwapImage(ImageView img, String filename) {
        //fade out the current img
        FadeTransition fadeOut = new FadeTransition(Duration.millis(500), img);
        fadeOut.setFromValue(1.0);
        fadeOut.setToValue(0.0);


        fadeOut.setOnFinished(event -> {
            Image nextImage = new Image(getClass().getResourceAsStream(filename));
            img.setImage(nextImage);

            FadeTransition fadeIn = new FadeTransition(Duration.millis(300), img);
            fadeIn.setFromValue(0.0);
            fadeIn.setToValue(1.0);
            fadeIn.play();
        });

        return fadeOut;

    }

    private static Parent root;




    private void emphasizeText(Label label) {
        ScaleTransition transition = new ScaleTransition(Duration.seconds(0.5), label);

        transition.setByX(1.5);
        transition.setByY(1.5);
        transition.setCycleCount(4);
        transition.setAutoReverse(true);

        transition.play();

    }

    private void showPlayerCards(List<String> cards) {
        SequentialTransition sequence = new SequentialTransition();
        for (int i = 0; i < cards.size(); i++) {
            sequence.getChildren().add(fadeSwapImage(p1Cards[i], cardImagePath(cards.get(i))));
        }
        sequence.play();
    }

    private void showDealerCards() {
        SequentialTransition sequence = new SequentialTransition();
        for (int i = 0; i < dealerCardCodes.size(); i++) {
            sequence.getChildren().add(fadeSwapImage(dealerCards[i], cardImagePath(dealerCardCodes.get(i))));
        }

        sequence.setOnFinished(event -> {
            dealerQualifyLabel.setText(dealerQualifies
                    ? "Dealer qualifies"
                    : "Dealer does not qualify");
            revealDone = true;
            maybeShowResults();
        });
        sequence.play();
    }

    private void resetCards() {
        Image back = new Image(getClass().getResourceAsStream(CARD_IMAGE_DIR + "back_of_card.png"));
        for (int i = 0; i < 3; i++) {
            for (ImageView card : new ImageView[] {p1Cards[i], dealerCards[i]}) {
                card.setImage(back);
                card.setOpacity(1.0);
            }
        }
    }

    private void transitionToResults() {
        PauseTransition delay = new PauseTransition(Duration.seconds(4));

        FXMLLoader loader = new FXMLLoader(
                getClass().getResource(SceneSwitcher.RESULTS_FXML)
        );
        Parent root;
        try {
            root = loader.load();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        ResultsController controller = loader.getController();
        controller.setGameController(this);
        controller.updateResults(lastResult);

        delay.setOnFinished(event -> {
            //the fxml element passed here doesn't matter
            resetCards();
            SceneSwitcher.switchTo(new ActionEvent(dealerCard1, null), root);
        });

        delay.play();
    }

    private void setActive(Button button, boolean active) {
        button.getStyleClass().removeAll("active");
        if (active) {
            button.getStyleClass().add("active");
        }
    }

    private static List<String> parseCards(String encoded) {
        return Arrays.asList(encoded.split(","));
    }

    /** Turns a server card like "JACK:CLUBS" into the image path for that card. */
    private static String cardImagePath(String card) {
        String[] parts = card.split(":");
        String rank = parts[0];
        String suit = parts[1].toLowerCase();

        String name = switch (rank) {
            case "ACE" -> "ace";
            case "TWO" -> "2";
            case "THREE" -> "3";
            case "FOUR" -> "4";
            case "FIVE" -> "5";
            case "SIX" -> "6";
            case "SEVEN" -> "7";
            case "EIGHT" -> "8";
            case "NINE" -> "9";
            case "TEN" -> "10";
            case "JACK" -> "jack";
            case "QUEEN" -> "queen";
            case "KING" -> "king";
            default -> rank.toLowerCase();
        };

        String filename = name + "_of_" + suit;
        if (rank.equals("JACK") || rank.equals("QUEEN") || rank.equals("KING")) {
            filename += "2"; // the face-card images in this set end in 2
        }
        return CARD_IMAGE_DIR + filename + ".png";
    }



    private void updateHandLabels(List<Card> hand) {
        String labelText = "";
        switch (ThreeCardLogic.evalHand(hand)) {
            case PAIR -> labelText = "Pair";
            case FLUSH -> labelText = "Flush";
            case STRAIGHT -> labelText = "Straight";
            case HIGH_CARD -> labelText = "High Card";
            case THREE_OF_KIND -> labelText = "Three of a Kind";
            case STRAIGHT_FLUSH -> labelText = "Straight Flush";
        }

        HandLabel1.setText(labelText);
    }

    private void showDealButton(boolean showDeal) {
        DealButton.setVisible(showDeal);
        DealButton.setManaged(showDeal);
        PlayButton1.setVisible(!showDeal);
        PlayButton1.setManaged(!showDeal);
        FoldButton1.setVisible(!showDeal);
        FoldButton1.setManaged(!showDeal);
    }
}