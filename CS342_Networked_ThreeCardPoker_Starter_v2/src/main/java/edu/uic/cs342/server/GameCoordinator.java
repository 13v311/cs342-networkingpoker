package edu.uic.cs342.server;

// Add your server package line here, e.g. package edu.uic.cs342.server;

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

/**
 * Server-side game logic. Each connected client gets its own Player, Dealer, Deck and
 * GameService (everyone plays their own hand against the dealer), and the server is the
 * only place where cards are dealt and money is paid out. Clients only send intent.
 *
 * No JavaFX and no sockets here: it talks to the outside world through {@link Host}.
 *
 * Client -> server:  JOIN|name   BET|ante|pairplus   PLAY   FOLD   NEW_ROUND   QUIT
 * Server -> client:  WELCOME|id
 *                    STATE|phase|balance|totalWinnings
 *                    CARDS|PLAYER|c1,c2,c3|handRank
 *                    CARDS|DEALER|c1,c2,c3|handRank|dealerQualifies
 *                    RESULT|outcome|anteResult|playResult|pairPlusResult|net|balance|totalWinnings
 *                    ERROR|message
 *                    GOODBYE
 * A card is RANK:SUIT using the enum names, e.g. ACE:SPADES or TEN:HEARTS.
 */
public class GameCoordinator {

    /** How the coordinator reaches the network and the UI. Called from network threads. */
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

    /** One connected client and the game that belongs to them. */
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

    // ---- lifecycle ----

    public void clientConnected(String clientId) {
        sessions.putIfAbsent(clientId, new Session(clientId));
    }

    public void clientDisconnected(String clientId) {
        Session s = sessions.remove(clientId);
        if (s != null && s.name != null) {
            host.log(s.name + " (" + clientId + ") left the game.");
        }
    }

    // ---- incoming messages ----

    public void handleMessage(String clientId, String line) {
        // A message can beat onClientConnected, so create the session on demand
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
                // GameService/Player refused the action: log the details, tell the client briefly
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
        game.startGame(); // WAITING -> WAGERING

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
        // The play wager equals the ante, so the player must be able to cover both
        if (ante * 2 + pairPlus > s.player.getAmount()) {
            sendError(s, "Not enough funds for that bet");
            return;
        }

        s.game.wagers(ante, pairPlus); // deals the player's hand, WAGERING -> DECIDING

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
        // GameService has already run the showdown and paid out; now report it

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
        s.game.continueNextRound(); // RESULTS -> WAGERING
        sendState(s);
    }

    private void handleQuit(Session s) {
        send(s, "GOODBYE");
        host.disconnect(s.clientId);
    }

    // ---- outgoing messages ----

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
            outcome = "DEALER_NO_QUALIFY"; // ante pays 1:1, play wager returned
        } else if (p.getDidWin() == 1) {
            outcome = "WIN";
        } else if (p.getDidWin() == -1) {
            outcome = "LOSE";
        } else {
            outcome = "PUSH";
        }

        // After the showdown, GameService stores the signed results on the player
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
        send(s, "ERROR|" + message); // keep messages free of '|' and newlines
    }

    private void send(Session s, String line) {
        host.send(s.clientId, line);
    }

    // ---- encoding helpers ----

    private static String encode(List<Card> hand) {
        return hand.stream()
                .map(c -> c.rank() + ":" + c.suit())
                .collect(Collectors.joining(","));
    }

    private static String rankOf(List<Card> hand) {
        return ThreeCardLogic.evalHand(hand).name();
    }
}
