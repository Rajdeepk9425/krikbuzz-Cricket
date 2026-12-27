package com.krikbuzz.ball;

import java.time.Instant;

public final class BallDtos {

    private BallDtos() {
    }

    /**
     * Wire format for both the REST replay endpoint and the WebSocket feed.
     * type='ball' identifies live ball events; seq is monotonically increasing.
     */
    public record BallEvent(
            String type,
            String matchId,
            long seq,
            int innings,
            int over,
            int ballInOver,
            String batter,
            String bowler,
            int runs,
            int extras,
            String extraType,
            boolean wicket,
            boolean legal,
            String commentary,
            Instant occurredAt) {

        public static BallEvent from(Ball ball) {
            return new BallEvent(
                    "ball",
                    ball.getMatchId(),
                    ball.getSeq(),
                    ball.getInningsNo(),
                    ball.getOverNo(),
                    ball.getBallInOver(),
                    ball.getBatter(),
                    ball.getBowler(),
                    ball.getBatterRuns(),
                    ball.getExtras(),
                    ball.getExtraType().name(),
                    Boolean.TRUE.equals(ball.getWicket()),
                    Boolean.TRUE.equals(ball.getLegal()),
                    ball.getCommentary(),
                    ball.getOccurredAt());
        }
    }
}
