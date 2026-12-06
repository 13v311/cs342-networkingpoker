package edu.uic.cs342.server;

import edu.uic.cs342.GameLogic.Dealer;
import edu.uic.cs342.GameLogic.Player;
import edu.uic.cs342.GameLogic.ThreeCardLogic;
import edu.uic.cs342.Service.DefaultGameRules;
import edu.uic.cs342.Service.GameService;
import edu.uic.cs342.cards.Card;
import edu.uic.cs342.cards.Deck;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

public class GameCoordinator {

    public interface Host {
        void send(String clientId, String line);
        void disconnect(String clientId);
        void log(String message);
        void playerNamed(String clientId, String name);
    }

    private static final int STARTING_BALANCE = 100;
    private static final int MIN_BET = 5;
    private static final int MAX_BET = 25;
    private static final int MAX_NAME_LENGTH = 20;

    private final Host host;
    private final Map<String, Session> sessions = new ConcurrentHashMap<>();

    public GameCoordinator(Host host) {
        this.host = host;
    }

    private static final class Session {
        final String clientId;
        String name;
        Player player;
        Dealer dealer;
        GameService game;

        Session(String clientId) {
            this.clientId = clientId;
        }
    }

    public void clientConnected(String clientId) {
        sessions.putIfAbsent(clientId, new Session(clientId));
    }

    public void clientDisconnected(String clientId) {
        Session s = sessions.remove(clientId);
        if (s != null && s.name != null) {
            host.log(s.name + " (" + clientId + ") left the game.");
        }
    }

    public void handleMessage(String clientId, String line) {
        Session s = sessions.computeIfAbsent(clientId, Session::new);
        String[] parts = line.trim().split("\\|", -1);
        String command = parts[0].toUpperCase(Locale.ROOT);

        synchronized (s) {
            try {
                switch (command) {
                    case "JOIN"      -> handleJoin(s, parts);
                    case "BET"       -> handleBet(s, parts);
                    case "PLAY"      -> handleDecision(s, parts, true);
                    case "FOLD"      -> handleDecision(s, parts, false);
                    case "NEW_ROUND" -> handleNewRound(s, parts);
                    case "QUIT"      -> handleQuit(s);
                    default          -> sendError(s, "Unknown command");
                }
            } catch (IllegalStateException | IllegalArgumentException e) {
                host.log("Rejected request from " + clientId + ": " + e.getMessage());
                sendError(s, "That action is not allowed right now");
            }
        }
    }

    private void handleJoin(Session s, String[] parts) {
        if (s.game != null) {
            sendError(s, "Already joined");
            return;
        }
        if (parts.length != 2) {
            sendError(s, "Usage: JOIN|name");
            return;
        }
        String name = parts[1].trim();
        if (name.isEmpty() || name.length() > MAX_NAME_LENGTH) {
            sendError(s, "Name must be 1-" + MAX_NAME_LENGTH + " characters");
            return;
        }

        Player player = new Player(STARTING_BALANCE);
        Dealer dealer = new Dealer(new Deck());
        GameService game = new GameService(player, dealer, new DefaultGameRules());
        game.startGame();

        s.name = name;
        s.player = player;
        s.dealer = dealer;
        s.game = game;

        send(s, "WELCOME|" + s.clientId);
        host.playerNamed(s.clientId, name);
        host.log(name + " joined as client " + s.clientId + ".");
        sendState(s);
    }

    private void handleBet(Session s, String[] parts) {
        if (!requireJoined(s)) {
            return;
        }
        if (parts.length != 3) {
            sendError(s, "Usage: BET|ante|pairplus");
            return;
        }

        int ante;
        int pairPlus;
        try {
            ante = Integer.parseInt(parts[1].trim());
            pairPlus = Integer.parseInt(parts[2].trim());
        } catch (NumberFormatException e) {
            sendError(s, "Bet amounts must be whole numbers");
            return;
        }

        if (s.game.getState() != GameService.GameStates.WAGERING) {
            sendError(s, "Not accepting bets right now");
            return;
        }
        if (ante < MIN_BET || ante > MAX_BET || pairPlus < MIN_BET || pairPlus > MAX_BET) {
            sendError(s, "Bets must be between " + MIN_BET + " and " + MAX_BET);
            return;
        }

        if (ante * 2 + pairPlus > s.player.getAmount()) {
            sendError(s, "Not enough funds for that bet");
            return;
        }

        s.game.wagers(ante, pairPlus);

        send(s, "CARDS|PLAYER|" + encode(s.player.getHand()) + "|" + rankOf(s.player.getHand()));
        sendState(s);
    }

    private void handleDecision(Session s, String[] parts, boolean play) {
        if (!requireJoined(s)) {
            return;
        }
        if (parts.length != 1) {
            sendError(s, "Usage: " + parts[0].toUpperCase(Locale.ROOT));
            return;
        }
        if (s.game.getState() != GameService.GameStates.DECIDING) {
            sendError(s, "No hand to " + (play ? "play" : "fold"));
            return;
        }

        if (play) {
            s.game.play(s.player);
        } else {
            s.game.fold(s.player);
        }

        List<Card> dealerHand = s.dealer.getHand();
        send(s, "CARDS|DEALER|" + encode(dealerHand) + "|" + rankOf(dealerHand)
                + "|" + s.dealer.qualify());
        sendResult(s);
        sendState(s);
    }

    private void handleNewRound(Session s, String[] parts) {
        if (!requireJoined(s)) {
            return;
        }
        if (s.game.getState() != GameService.GameStates.RESULTS) {
            sendError(s, "The current round is not finished");
            return;
        }
        s.game.continueNextRound();
        sendState(s);
    }

    private void handleQuit(Session s) {
        send(s, "GOODBYE");
        host.disconnect(s.clientId);
    }


    private void sendState(Session s) {
        send(s, "STATE|" + s.game.getState() + "|" + s.player.getAmount()
                + "|" + s.player.getWinnings());
    }

    private void sendResult(Session s) {
        Player p = s.player;

        String outcome;
        if (p.getFolded()) {
            outcome = "FOLD";
        } else if (!s.dealer.qualify()) {
            outcome = "DEALER_NO_QUALIFY";
        } else if (p.getDidWin() == 1) {
            outcome = "WIN";
        } else if (p.getDidWin() == -1) {
            outcome = "LOSE";
        } else {
            outcome = "PUSH";
        }

        int anteResult = p.getAnte();
        int playResult = p.getPlayWager();
        int pairPlusResult = p.getPairPlusWager();
        int net = anteResult + playResult + pairPlusResult;

        send(s, "RESULT|" + outcome + "|" + anteResult + "|" + playResult + "|" + pairPlusResult
                + "|" + net + "|" + p.getAmount() + "|" + p.getWinnings());
    }

    private boolean requireJoined(Session s) {
        if (s.game == null) {
            sendError(s, "Send JOIN|name first");
            return false;
        }
        return true;
    }

    private void sendError(Session s, String message) {
        send(s, "ERROR|" + message);
    }

    private void send(Session s, String line) {
        host.send(s.clientId, line);
    }


    private static String encode(List<Card> hand) {
        return hand.stream()
                .map(c -> c.rank() + ":" + c.suit())
                .collect(Collectors.joining(","));
    }

    private static String rankOf(List<Card> hand) {
        return ThreeCardLogic.evalHand(hand).name();
    }
}
