package edu.uic.cs342.Service;

import edu.uic.cs342.GameLogic.DealerInterface;
import edu.uic.cs342.GameLogic.Player;

public class GameService {

    public enum GameStates{
        /// need to add more states to be proper maybe
        WAITING,
        WAGERING,
        DECIDING,
        SHOWDOWN,
        RESULTS
    }

    private Player player1;
    private DealerInterface dealer;
    private GameStates state;
    private GameRules rules;
    private int player1DidWin;

    public GameService(Player player1, Player player2, DealerInterface dealer, GameRules rules){
        this.player1 = player1;
        //this.player2 = player2;
        this.dealer = dealer;
        this.state = GameStates.WAITING;
        this.rules = rules;
    }

    public void startGame(){
        if(state != GameStates.WAITING && state != GameStates.RESULTS){
            throw new IllegalStateException("A round has already started");
        }
        player1.clearHand();
        //player2.clearHand();
        dealer.reset();
        dealer.shuffle();

        state = GameStates.WAGERING;

    }

    public void wagers(int ante1, int ppWager1){
        if(state != GameStates.WAGERING){
            throw new IllegalStateException("Not accepting wagers");
        }
        player1.bets(ante1, ppWager1);
        //player2.bets(ante2, ppWager2);

        state = GameStates.DECIDING;


        deals();
    }

    private void deals(){
        dealer.dealsPlayer(player1);
    }

    public void play(Player player){
        if(state != GameStates.DECIDING){
            throw new IllegalStateException("In deciding state");
        }
        if(player.getDecided()){
            throw new IllegalArgumentException("Player has already played");
        }
        player.plays();

        state = GameStates.SHOWDOWN;
        showdown(); //Should only be called once

    }

    public void fold(Player player){
        if(state != GameStates.DECIDING){
            throw new IllegalStateException("In deciding state");
        }
        if(player.getDecided()){
            throw new IllegalArgumentException("Player has already folded");
        }
        player.folds();

        //proceed to showdown
        state = GameStates.SHOWDOWN;
        showdown(); //Should only be called once

    }

    private void showdown(){
        if(state != GameStates.SHOWDOWN){
            throw new IllegalStateException("Cannot perform Showdown since not in showdown state");
        }
        dealer.dealsDealer();

        if(player1.getPlayed()){
            player1DidWin = rules.compareHands(dealer.getHand(), player1.getHand());
            player1.setDidWin(player1DidWin);
        }
        else{
            player1DidWin = -2; //For folded
            player1.setDidWin(-2);
        }

        int player1Won = playerPayouts(player1, player1DidWin);

        state = GameStates.RESULTS;
        payouts(player1Won);
    }


    private void payouts(int player1Won){
        if(state != GameStates.RESULTS){
            throw new IllegalStateException("Round finished and showing results");
        }

        player1.outcome(player1Won);
    }

    public void continueNextRound(){
        startGame();
    }

    public void menu(){
        state = GameStates.WAITING;
    }


    public GameStates getState(){ return state; }

    public int playerPayouts(Player player, int didWin){
        // Read the original wagers once, before anything is changed
        int ante = player.getAnte();
        int play = player.getPlayWager();
        int pp   = player.getPairPlusWager();

        int anteResult = 0;
        int playResult = 0;
        int ppResult   = 0;

        // Fold: lose ante and pair plus, no play wager was placed
        if (didWin == -2) {
            anteResult = -ante;
            ppResult   = -pp;
        } else {
            // Pair Plus is independent of the dealer (already returns -bet on a loss)
            if (pp > 0) {
                ppResult = rules.evalPPWinnings(player.getHand(), pp);
            }

            if (!dealer.qualify()) {
                anteResult = ante;        // ante pays 1:1
                playResult = 0;           // play wager is returned
            } else if (didWin == 1) {
                anteResult = ante;
                playResult = play;
            } else if (didWin == -1) {
                anteResult = -ante;
                playResult = -play;
            }
            // didWin == 0 with a qualifying dealer: everything stays 0 (push)
        }

        // Store the results on the player so the results screen can read them
        player.setAnte(anteResult);
        player.setPlayWager(playResult);
        player.setPairPlusWager(ppResult);

        return anteResult + playResult + ppResult;
    }


}