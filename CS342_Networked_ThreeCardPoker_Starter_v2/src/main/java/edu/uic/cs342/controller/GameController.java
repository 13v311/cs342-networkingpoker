package edu.uic.cs342.controller;

import edu.uic.cs342.GameLogic.Dealer;
import edu.uic.cs342.GameLogic.Player;
import edu.uic.cs342.GameLogic.ThreeCardLogic;
import edu.uic.cs342.SceneSwitcher;
import edu.uic.cs342.Service.DefaultGameRules;
import edu.uic.cs342.Service.GameRules;
import edu.uic.cs342.Service.GameService;
import edu.uic.cs342.ThemeManager;
import edu.uic.cs342.cards.Card;
import edu.uic.cs342.cards.Deck;
import edu.uic.cs342.cards.Rank;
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
import javafx.scene.layout.VBox;
import javafx.scene.transform.Scale;
import javafx.util.Duration;

import java.io.IOException;
import java.util.List;



public class GameController {

    private GameService gameService;
    private Deck deck;
    private Player player1;
    private Dealer dealer;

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

    private ImageView[] p1Cards;

    private ImageView[] dealerCards;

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
        player1 = new Player(100);
        deck = new Deck();
        dealer = new Dealer(deck);
        GameRules rules = new DefaultGameRules();
        gameService = new GameService(player1, dealer, rules);

        errorMessage.setText("");

        TotalLabel1.setText("$100");
        WinningsLabel1.setText("$0");
        dealerQualifyLabel.setText("");

        p1Cards = new ImageView[] {p1Card1, p1Card2, p1Card3};
        dealerCards = new ImageView[] {dealerCard1, dealerCard2, dealerCard3};

        //the program will start with the transition for the cards
        dealCardSequence();
        //dealCardTransition(p1Card1, 50, 50);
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





    @FXML
    private void switchTheme() {
        Scene scene = ThemeButton.getScene();
        ThemeManager.toggleTheme(scene);
    }

    @FXML
    private void switchToRules(ActionEvent event) throws IOException {
        SceneSwitcher.switchTo(event, SceneSwitcher.RULES_FXML);
    }

    private boolean checkFields() {
        String ante1 = anteField1.getText();
        String pp1 = pairPlusField1.getText();
        if (ante1.isEmpty() || pp1.isEmpty()) {
            errorMessage.setText("Please enter an amount for both ante and pair plus fields.");
            return false;
        } else if (!isNumeric(ante1) || !isNumeric(pp1)) {
            errorMessage.setText("Please enter a numeric value.");
            return false;
        } else {
            int anteInt = Integer.parseInt(ante1);
            int ppInt = Integer.parseInt(pp1);

            if (anteInt < 5 || ppInt < 5 || anteInt > player1.getAmount() || ppInt > player1.getAmount() || anteInt > 25 || ppInt > 25) {
                errorMessage.setText("Please enter a valid amount that is less than your total amount and between 5 & 25 inclusive.");
                return false;
            }
        }

        return true;
    }

    @FXML
    private void deal() {
        if(checkFields()) {
            DealButton.getStyleClass().remove("active");
            PlayButton1.getStyleClass().add("active");
            FoldButton1.getStyleClass().add("active");
            anteField1.setEditable(false);
            pairPlusField1.setEditable(false);


            gameService.startGame();

            //set the wagers in order to get the hand
            int anteInt1 = Integer.parseInt(anteField1.getText());
            int ppInt1 = Integer.parseInt(pairPlusField1.getText());

            gameService.wagers(anteInt1, ppInt1);
            showPlayerCards();

            updateHandLabels(player1.getHand());
        }

    }



    @FXML
    private void play1() {
        PlayButton1.getStyleClass().remove("active");
        FoldButton1.getStyleClass().remove("active");

        gameService.play(player1);

        showDealerCards();
        //transitionToResults(); //anything after this point is meant to be viewed when the player presses continue
        prepNextGame();
    }

    @FXML
    private void fold1() {
        PlayButton1.getStyleClass().remove("active");
        FoldButton1.getStyleClass().remove("active");

        gameService.fold(player1);

        showDealerCards();
        // transitionToResults(); //anything after this point is meant to be viewed when the player presses continue
        prepNextGame();
    }

    private static Parent root;
    private void transitionToResults() {
        PauseTransition delay = new PauseTransition(Duration.seconds(4));

        //making sure results controller has the game service
        FXMLLoader loader = new FXMLLoader(
                getClass().getResource(SceneSwitcher.RESULTS_FXML)
        );
        try {
            root = loader.load();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        ResultsController controller = loader.getController();

        controller.setPlayers(player1, dealer);
        controller.setGameService(gameService);


        delay.setOnFinished(event -> {
            //the fxml element passed here doesn't matter
            resetCards();
            SceneSwitcher.switchTo(new ActionEvent(dealerCard1, null), root);
        });

        delay.play();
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

    private void emphasizeText(Label label) {
        ScaleTransition transition = new ScaleTransition(Duration.seconds(0.5), label);

        transition.setByX(1.5);
        transition.setByY(1.5);
        transition.setCycleCount(4);
        transition.setAutoReverse(true);

        transition.play();

    }

    private void showDealerCards() {
        SequentialTransition sequence = new SequentialTransition();
        List<Card> dealerHand = dealer.getHand();
        for(int i = 0; i < dealerHand.size(); i++) {
            String suitName = dealerHand.get(i).suit().toString().toLowerCase();
            String rank = dealerHand.get(i).rank().toString().toLowerCase();

            switch (dealerHand.get(i).rank()) {
                case ACE -> rank = "ace";
                case TWO -> rank = "2";
                case THREE -> rank = "3";
                case FOUR -> rank = "4";
                case FIVE -> rank = "5";
                case SIX -> rank = "6";
                case SEVEN -> rank = "7";
                case EIGHT -> rank = "8";
                case NINE -> rank = "9";
                case TEN -> rank = "10";
                case JACK -> rank = "jack";
                case QUEEN -> rank = "queen";
                case KING -> rank = "king";
            }

            String filename = "/edu/uic/cs342/images/PNG-cards-1.3/"
                    + rank + "_of_" + suitName;

            if (dealerHand.get(i).rank() == Rank.JACK ||
                    dealerHand.get(i).rank() == Rank.QUEEN ||
                    dealerHand.get(i).rank() == Rank.KING) {
                filename += "2";
            }
            filename += ".png";

            sequence.getChildren().add(fadeSwapImage(dealerCards[i], filename));
        }

        sequence.setOnFinished( event -> {
            dealerQualifyLabel.setText(dealer.qualify()
                    ? "Dealer qualifies"
                    : "Dealer does not qualify");
            transitionToResults();

        });
        sequence.play();

    }

    public void prepNextGame() {

        DealButton.getStyleClass().add("active");
        HandLabel1.setText("");
        WinningsLabel1.setText("$" + player1.getWinnings());
        TotalLabel1.setText("$" + player1.getAmount());

        emphasizeText(WinningsLabel1);
        emphasizeText(TotalLabel1);

        anteField1.setEditable(true);
        pairPlusField1.setEditable(true);
        errorMessage.setText("");
    }

    private void resetCards() {
        Image back = new Image(getClass().getResourceAsStream(
                "/edu/uic/cs342/images/PNG-cards-1.3/back_of_card.png"));
        for (int i = 0; i < 3; i++) {
            for (ImageView card : new ImageView[] {p1Cards[i], dealerCards[i]}) {
                card.setImage(back);
                card.setOpacity(1.0);
            }
        }
    }

    private void showPlayerCards() {
        SequentialTransition sequence = new SequentialTransition();

        List<Card> p1Hand = player1.getHand();

        for(int i = 0; i < p1Hand.size(); i++) {
            String suitName = p1Hand.get(i).suit().toString().toLowerCase();
            String rank = p1Hand.get(i).rank().toString().toLowerCase();

            switch (p1Hand.get(i).rank()) {
                case ACE -> rank = "ace";
                case TWO -> rank = "2";
                case THREE -> rank = "3";
                case FOUR -> rank = "4";
                case FIVE -> rank = "5";
                case SIX -> rank = "6";
                case SEVEN -> rank = "7";
                case EIGHT -> rank = "8";
                case NINE -> rank = "9";
                case TEN -> rank = "10";
                case JACK -> rank = "jack";
                case QUEEN -> rank = "queen";
                case KING -> rank = "king";
            }

            String filename = "/edu/uic/cs342/poker/images/PNG-cards-1.3/"
                    + rank + "_of_" + suitName;

            if (p1Hand.get(i).rank() == Rank.JACK ||
                    p1Hand.get(i).rank() == Rank.QUEEN ||
                    p1Hand.get(i).rank() == Rank.KING) {
                filename += "2";
            }
            filename += ".png";

            sequence.getChildren().add(fadeSwapImage(p1Cards[i], filename));
        }

        sequence.play();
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

}