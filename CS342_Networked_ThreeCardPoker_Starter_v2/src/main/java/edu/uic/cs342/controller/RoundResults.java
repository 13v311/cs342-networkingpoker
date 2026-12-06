package edu.uic.cs342.controller;



public record RoundResults(String outcome,
                          int anteResult,
                          int playResult,
                          int pairPlusResult,
                          int net,
                          int balance,
                          int totalWinnings,
                          String playerHandRank,
                          String dealerHandRank,
                          boolean dealerQualifies) {

    /** Formats an amount like $85 or -$15. */
    public static String money(int amount) {
        return amount < 0 ? "-$" + (-amount) : "$" + amount;
    }

    /** Turns the server's HIGH_CARD / THREE_OF_KIND style names into display text. */
    public static String prettyRank(String rank) {
        return switch (rank) {
            case "HIGH_CARD" -> "High Card";
            case "PAIR" -> "Pair";
            case "FLUSH" -> "Flush";
            case "STRAIGHT" -> "Straight";
            case "THREE_OF_KIND" -> "Three of a Kind";
            case "STRAIGHT_FLUSH" -> "Straight Flush";
            default -> rank;
        };
    }
}
