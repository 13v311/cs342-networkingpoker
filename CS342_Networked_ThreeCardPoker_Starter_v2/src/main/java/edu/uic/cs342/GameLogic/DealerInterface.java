package edu.uic.cs342.GameLogic;

import edu.uic.cs342.cards.Card;
import java.util.List;

public interface DealerInterface {

    void reset();

    void shuffle();

    void dealsPlayer(Player player1);

    void dealsDealer();

    List<Card> getHand();

    boolean qualify();
}
