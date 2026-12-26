package com.krikbuzz.ai.providers;

import com.krikbuzz.ai.AiDtos;
import com.krikbuzz.ai.AiProvider;
import com.krikbuzz.ai.MatchScore;
import com.krikbuzz.ball.Ball;
import com.krikbuzz.ball.ExtraType;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Deterministic local provider. Used when no AI API key is configured and as
 * the graceful-degradation target whenever a remote provider fails, so the
 * live feed, commentary and moderation always keep working (NFR-004).
 */
public class FallbackAiProvider implements AiProvider {

    private static final List<String> ABUSE_WORDS = List.of(
            "fuck", "shit", "bitch", "asshole", "bastard", "dickhead", "idiot",
            "stupid", "moron", "hate", "kill", "rape", "nazi");

    @Override
    public String name() {
        return "fallback";
    }

    @Override
    public String model() {
        return "local-deterministic";
    }

    @Override
    public AiDtos.CommentaryResult generateCommentary(Ball ball, MatchScore score) {
        String batter = ball.getBatter();
        String bowler = ball.getBowler();
        String line;
        if (Boolean.TRUE.equals(ball.getWicket())) {
            line = batter + " is out! " + bowler + " strikes and the Krikbuzz crowd erupts.";
        } else if (ball.getExtraType() == ExtraType.WIDE) {
            line = "Wide from " + bowler + ", an extra run for the batting side.";
        } else if (ball.getExtraType() == ExtraType.NO_BALL) {
            line = "No-ball from " + bowler + "; the batter gets a free hit.";
        } else if (ball.getExtraType() == ExtraType.BYE || ball.getExtraType() == ExtraType.LEG_BYE) {
            line = "Byes! " + batter + " and partner take a quick single off the leg side.";
        } else {
            line = switch (ball.getBatterRuns()) {
                case 0 -> bowler + " to " + batter + ": a disciplined dot ball, no run.";
                case 1 -> batter + " takes a single off " + bowler + ", keeping the strike.";
                case 2 -> batter + " scampers two more; excellent running between the wickets.";
                case 3 -> batter + " clips it away for a well-worked three.";
                case 4 -> batter + " times it perfectly — a beautiful boundary through the covers!";
                case 6 -> batter + " launches it over the rope for a massive six!";
                default -> batter + " takes " + ball.getBatterRuns() + " runs off that delivery.";
            };
        }
        return new AiDtos.CommentaryResult(line, name(), model());
    }

    @Override
    public AiDtos.QaResult answerQuestion(String question, Map<String, Object> facts) {
        String q = question == null ? "" : question.toLowerCase(Locale.ROOT);

        // Grounded answers only: every value comes from the supplied facts object.
        if (q.contains("run rate") || q.contains("run-rate") || q.contains("rr")) {
            return answer(String.valueOf(facts.get("runRate")) + " runs per over is the current run rate.", facts);
        }
        if (q.contains("wicket") || q.contains("wickets")) {
            return answer(String.valueOf(facts.get("wickets")) + " wickets have fallen in this innings.", facts);
        }
        if ((q.contains("batting") || q.contains("batsman") || q.contains("batting right"))
                && facts.get("batter") != null) {
            return answer(String.valueOf(facts.get("batter")) + " is currently at the crease.", facts);
        }
        if (q.contains("bowler") || q.contains("bowling")) {
            return answer(String.valueOf(facts.get("bowler")) + " is the bowler in action right now.", facts);
        }
        if ((q.contains("score") || q.contains("runs") || q.contains("how many"))
                && (q.contains("run") || q.contains("score"))) {
            return answer("The score is " + facts.get("runs") + "/" + facts.get("wickets")
                    + " in " + facts.get("overs") + " overs.", facts);
        }
        if (q.contains("top") || q.contains("highest") || q.contains("leading") || q.contains("scorer")) {
            if (facts.get("topScorer") != null) {
                return answer(String.valueOf(facts.get("topScorer")) + " is the leading run scorer with "
                        + facts.get("topScorerRuns") + " runs.", facts);
            }
        }
        if (q.contains("extra")) {
            return answer(String.valueOf(facts.get("extras")) + " runs have come as extras in this innings.", facts);
        }
        if (q.contains("target") || q.contains("need") || q.contains("required")) {
            if (facts.get("requiredRuns") != null) {
                return answer("The batting side needs " + facts.get("requiredRuns")
                        + " more runs to win from the required run rate.", facts);
            }
        }
        return refusal(facts);
    }

    @Override
    public AiDtos.ModerationResult moderate(String text) {
        String lower = text == null ? "" : text.toLowerCase(Locale.ROOT);
        for (String word : ABUSE_WORDS) {
            if (lower.contains(word)) {
                return AiDtos.ModerationResult.block(
                        "Abusive language is not allowed in Krikbuzz chat.", "ABUSE", name());
            }
        }
        return AiDtos.ModerationResult.allow(name());
    }

    private AiDtos.QaResult answer(String text, Map<String, Object> facts) {
        return new AiDtos.QaResult(text, name(), model(), true);
    }

    private AiDtos.QaResult refusal(Map<String, Object> facts) {
        return new AiDtos.QaResult(
                "I cannot answer that from the match data currently available.",
                name(), model(), false);
    }
}
