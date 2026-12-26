package com.krikbuzz.ai;

/** Compact, ball-grounded view of the match used as AI context. */
public record MatchScore(
        String matchId,
        String title,
        String battingTeam,
        String bowlingTeam,
        int innings,
        int runs,
        int wickets,
        String overs,
        double runRate,
        String batter,
        String bowler) {
}
