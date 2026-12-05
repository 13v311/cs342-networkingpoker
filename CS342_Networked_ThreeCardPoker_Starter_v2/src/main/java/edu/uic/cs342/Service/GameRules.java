package edu.uic.cs342.Service;

import edu.uic.cs342.cards.Card;
import java.util.List;

public interface GameRules {
    int compareHands(List<Card> dealerHand, List<Card> playerHand);

    int evalPPWinnings(List<Card> playerHand, int pairPlusWager);
}
