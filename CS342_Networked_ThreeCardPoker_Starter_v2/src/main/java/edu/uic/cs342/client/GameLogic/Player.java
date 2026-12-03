package edu.uic.cs342.client.GameLogic;

import edu.uic.cs342.client.cards.Card;

import java.util.ArrayList;
import java.util.List;

public class Player {
    private int amount;
    private int ante;
    private int playWager;
    private int pairPlusWager;
    private int winnings;
    private final List<Card> hand;
    private boolean folded;
    private boolean played;
    private boolean decided;
    private int didWin;

    public Player(int amount){
        this.amount = amount;
        ante = 0;
        pairPlusWager = 0;
        winnings = 0;
        hand = new ArrayList<>();
        folded = false;
    }

    public void setAnte(int num){this.ante = num;}
    public void setPlayWager(int num){this.playWager = num;}
    public void setPairPlusWager(int num){ pairPlusWager = num;}
    public void setDidWin(int num){ didWin = num; }

    public int getAmount(){ return amount; }
    public int getAnte(){ return ante;}
    public int getPlayWager(){return playWager;}
    public int getPairPlusWager(){ return pairPlusWager;}
    public int getWinnings(){ return winnings; }
    public boolean getDecided(){ return decided;}
    public boolean getFolded(){ return folded;}
    public boolean getPlayed(){ return played; }
    public List<Card> getHand(){ return hand;}
    public int getDidWin(){return didWin;}

    //add card function
    public void addCard(Card card){
        hand.add(card);
    }


    public void bets(int ante, int pairPlusWager){
        if(ante > amount){
            throw new IllegalArgumentException("Ante bet is more than amount available.");
        }
        else{
            this.ante = ante;
            this.playWager = ante;
        }

        if(pairPlusWager > amount){
            throw new IllegalArgumentException("Pair Plus bet is more than amount available.");
        }
        else{
            this.pairPlusWager = pairPlusWager;
        }

    }

    public void folds(){
        played = false;
        folded = true;
        playWager = 0;
        decided = true;
        didWin = -1;
    }

    public void plays(){
        played = true;
        folded = false;
        decided = true;
        playWager = ante;
    }

    public void clearHand(){
        hand.clear();
        ante = 0;
        playWager = 0;
        pairPlusWager = 0;
        folded = false;
        played = false;
        decided = false;
    }

    public void outcome(int won){
        amount+= won;
        winnings += won;
    }
}
