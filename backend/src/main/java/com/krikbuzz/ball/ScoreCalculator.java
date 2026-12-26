package com.krikbuzz.ball;

import java.util.List;

/**
 * Single source of truth for cricket scoring rules. All score maths for the
 * demo engine lives here and is unit tested; the UI never calculates scores.
 */
public final class ScoreCalculator {

    private ScoreCalculator() {
    }

    /** Total runs = batter runs + all extras for every delivery. */
    public static int totalRuns(List<Ball> balls) {
        return balls.stream().mapToInt(Ball::totalRuns).sum();
    }

    /** Wickets = number of wicket events. */
    public static int wickets(List<Ball> balls) {
        return (int) balls.stream().filter(b -> Boolean.TRUE.equals(b.getWicket())).count();
    }

    /** Legal balls = deliveries that count toward the over (wides/no-balls excluded). */
    public static int legalBalls(List<Ball> balls) {
        return (int) balls.stream().filter(b -> Boolean.TRUE.equals(b.getLegal())).count();
    }

    /**
     * Overs display: completed overs plus remaining legal balls, e.g. 26 legal
     * balls -> "4.2". A mathematical decimal is never implied.
     */
    public static String overs(int legalBalls) {
        if (legalBalls <= 0) {
            return "0";
        }
        int completed = legalBalls / 6;
        int remaining = legalBalls % 6;
        return remaining == 0 ? String.valueOf(completed) : completed + "." + remaining;
    }

    /** Runs per over; 0.00 when no legal balls have been bowled. */
    public static double runRate(int totalRuns, int legalBalls) {
        if (legalBalls <= 0) {
            return 0.0;
        }
        double perOver = totalRuns / (legalBalls / 6.0);
        return Math.round(perOver * 100.0) / 100.0;
    }

    /** Runs scored across all deliveries of a given over (extras included). */
    public static int runsInOver(List<Ball> balls, int overNo) {
        return balls.stream()
                .filter(b -> b.getOverNo() != null && b.getOverNo() == overNo)
                .mapToInt(Ball::totalRuns)
                .sum();
    }

    /** Over number a delivery belongs to, given the legal-ball count before it. */
    public static int overForLegalBalls(int legalBallsBefore) {
        return legalBallsBefore / 6 + 1;
    }

    /** Ball-in-over for a legal delivery that brings the count to newLegal (1..6). */
    public static int ballInOverForLegal(int newLegal) {
        return newLegal % 6 == 0 ? 6 : newLegal % 6;
    }

    /** Ball-in-over for an illegal delivery (wide/no-ball): legal balls so far in the over (0..5). */
    public static int ballInOverForIllegal(int legalBallsSoFar) {
        return legalBallsSoFar % 6;
    }
}
