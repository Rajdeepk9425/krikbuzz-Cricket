package com.krikbuzz.ball;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ScoreCalculatorTest {

    private Ball ball(int runs, ExtraType extra, boolean wicket, boolean legal, int over, int ballInOver) {
        Ball ball = new Ball();
        ball.setBatter("Batter");
        ball.setBowler("Bowler");
        ball.setBatterRuns(runs);
        ball.setExtraType(extra);
        ball.setExtras(extra == ExtraType.NONE ? 0 : 1);
        ball.setWicket(wicket);
        ball.setLegal(legal);
        ball.setOverNo(over);
        ball.setBallInOver(ballInOver);
        return ball;
    }

    @Test
    void countsRunsIncludingExtras() {
        List<Ball> balls = List.of(
                ball(1, ExtraType.NONE, false, true, 1, 1),
                ball(0, ExtraType.WIDE, false, false, 1, 1),   // +1 extra
                ball(4, ExtraType.NONE, false, true, 1, 2),
                ball(0, ExtraType.NO_BALL, false, false, 1, 2) // +1 extra
        );
        assertThat(ScoreCalculator.totalRuns(balls)).isEqualTo(7);
    }

    @Test
    void countsWicketsAndLegalBalls() {
        List<Ball> balls = List.of(
                ball(0, ExtraType.NONE, false, true, 1, 1),
                ball(0, ExtraType.WIDE, false, false, 1, 1),   // illegal
                ball(0, ExtraType.NONE, true, true, 1, 2),
                ball(0, ExtraType.NO_BALL, false, false, 1, 2) // illegal
        );
        assertThat(ScoreCalculator.wickets(balls)).isEqualTo(1);
        assertThat(ScoreCalculator.legalBalls(balls)).isEqualTo(2);
    }

    @Test
    void formatsOversAsCompletedOversPlusBalls() {
        assertThat(ScoreCalculator.overs(0)).isEqualTo("0");
        assertThat(ScoreCalculator.overs(1)).isEqualTo("0.1");
        assertThat(ScoreCalculator.overs(6)).isEqualTo("1");
        assertThat(ScoreCalculator.overs(7)).isEqualTo("1.1");
        assertThat(ScoreCalculator.overs(26)).isEqualTo("4.2");
        assertThat(ScoreCalculator.overs(120)).isEqualTo("20");
    }

    @Test
    void computesRunRate() {
        assertThat(ScoreCalculator.runRate(0, 0)).isEqualTo(0.0);
        // 30 runs in 5 legal balls (5/6 of an over) -> 36.0 runs per over.
        assertThat(ScoreCalculator.runRate(30, 5)).isEqualTo(36.0);
        // 24 runs in 6 legal balls (1 over) -> 24.0.
        assertThat(ScoreCalculator.runRate(24, 6)).isEqualTo(24.0);
    }

    @Test
    void sumsRunsForAnOver() {
        List<Ball> balls = List.of(
                ball(1, ExtraType.NONE, false, true, 3, 1),
                ball(4, ExtraType.NONE, false, true, 3, 2),
                ball(0, ExtraType.WIDE, false, false, 3, 2),
                ball(2, ExtraType.NONE, false, true, 4, 1)
        );
        assertThat(ScoreCalculator.runsInOver(balls, 3)).isEqualTo(6);
    }

    @Test
    void computesOverAndBallInOver() {
        // 5 legal balls bowled; next legal delivery is ball 6 of over 1.
        assertThat(ScoreCalculator.overForLegalBalls(5)).isEqualTo(1);
        assertThat(ScoreCalculator.ballInOverForLegal(6)).isEqualTo(6);
        // After 6 legal balls, the next legal delivery starts over 2, ball 1.
        assertThat(ScoreCalculator.overForLegalBalls(6)).isEqualTo(2);
        assertThat(ScoreCalculator.ballInOverForLegal(7)).isEqualTo(1);
        // An illegal delivery does not advance the ball-in-over counter.
        assertThat(ScoreCalculator.ballInOverForIllegal(3)).isEqualTo(3);
    }
}
