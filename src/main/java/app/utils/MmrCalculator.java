package app.utils;

import app.entities.enums.Result;

// Elo rating calculation (the system FIDE uses, and the base of Lichess's and Chess.com's ratings).
public final class MmrCalculator {

    // how much one game can move a rating
    public static final double K_FACTOR = 32;

    private MmrCalculator() {}

    // the chance (0-1) that a player with `rating` scores against one with `opponentRating`:
    // equal ratings give 0.5, 400 points stronger gives about 0.91
    public static double expectedScore(double rating, double opponentRating) {
        return 1 / (1 + Math.pow(10, (opponentRating - rating) / 400.0));
    }

    // the player's new rating after one game, rounded to a whole number like FIDE ratings
    public static double newRating(double rating, double opponentRating, Result result) {
        double change = K_FACTOR * (scoreFor(result) - expectedScore(rating, opponentRating));
        return Math.round(rating + change);
    }

    // a win counts 1, a draw 0.5 and a loss 0
    public static double scoreFor(Result result) {
        return switch (result) {
            case WIN -> 1.0;
            case DRAW -> 0.5;
            case LOSS -> 0.0;
        };
    }
}
