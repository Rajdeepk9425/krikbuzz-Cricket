package com.krikbuzz.ai;

import com.krikbuzz.ball.Ball;
import com.krikbuzz.ball.BallRepository;
import com.krikbuzz.ball.ScoreCalculator;
import com.krikbuzz.match.Innings;
import com.krikbuzz.match.InningsRepository;
import com.krikbuzz.match.Match;
import com.krikbuzz.match.MatchRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * FR-020/FR-021: grounded 'Ask the match'. All facts are computed from stored
 * match data first; the model only receives the compact facts object and must
 * not be the source of numeric truth.
 */
@Service
public class MatchQaService {

    private final MatchRepository matchRepository;
    private final InningsRepository inningsRepository;
    private final BallRepository ballRepository;
    private final AiService aiService;

    public MatchQaService(MatchRepository matchRepository,
                          InningsRepository inningsRepository,
                          BallRepository ballRepository,
                          AiService aiService) {
        this.matchRepository = matchRepository;
        this.inningsRepository = inningsRepository;
        this.ballRepository = ballRepository;
        this.aiService = aiService;
    }

    @Transactional(readOnly = true)
    public AiDtos.QaResult answer(String matchId, String question) {
        Match match = matchRepository.findById(matchId).orElse(null);
        if (match == null) {
            return refusal("Match not found", "fallback");
        }
        int inningsNo = match.getCurrentInnings() == null ? 1 : match.getCurrentInnings();
        Innings innings = inningsRepository.findByMatchIdAndInningsNo(matchId, inningsNo).orElse(null);
        List<Ball> balls = ballRepository.findByMatchIdAndInningsNoOrderBySeqAsc(matchId, inningsNo);

        Map<String, Object> facts = buildFacts(match, innings, balls);
        long start = System.currentTimeMillis();
        AiDtos.QaResult result = aiService.answerQuestion(question, facts);
        long latency = System.currentTimeMillis() - start;
        aiService.recordOutput(matchId, null, "QA", result.answer(),
                result.provider(), result.model(), result.grounded() ? "OK" : "REFUSAL", latency);
        return result;
    }

    private Map<String, Object> buildFacts(Match match, Innings innings, List<Ball> balls) {
        Map<String, Object> facts = new LinkedHashMap<>();
        facts.put("matchTitle", match.getTitle());
        facts.put("matchId", match.getId());
        facts.put("venue", match.getVenue());
        facts.put("format", match.getFormat());
        if (innings != null) {
            facts.put("innings", innings.getInningsNo());
            facts.put("battingTeam", innings.getBattingTeam());
            facts.put("bowlingTeam", innings.getBowlingTeam());
            facts.put("runs", innings.getTotalRuns());
            facts.put("wickets", innings.getWickets());
            facts.put("overs", ScoreCalculator.overs(innings.getLegalBalls()));
            facts.put("legalBalls", innings.getLegalBalls());
            facts.put("runRate", ScoreCalculator.runRate(innings.getTotalRuns(), innings.getLegalBalls()));
            if (innings.getTargetRuns() != null) {
                facts.put("targetRuns", innings.getTargetRuns());
                facts.put("requiredRuns", Math.max(0, innings.getTargetRuns() - innings.getTotalRuns()));
            }
        } else {
            facts.put("innings", 1);
            facts.put("runs", 0);
            facts.put("wickets", 0);
            facts.put("overs", "0");
            facts.put("runRate", 0.0);
        }

        facts.put("extras", balls.stream().mapToInt(Ball::getExtras).sum());

        Ball last = balls.isEmpty() ? null : balls.get(balls.size() - 1);
        facts.put("batter", last != null ? last.getBatter() : match.getBattingTeam());
        facts.put("bowler", last != null ? last.getBowler() : match.getBowlingTeam());

        balls.stream()
                .collect(java.util.stream.Collectors.groupingBy(
                        Ball::getBatter, java.util.stream.Collectors.summingInt(Ball::getBatterRuns)))
                .entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .ifPresent(e -> {
                    facts.put("topScorer", e.getKey());
                    facts.put("topScorerRuns", e.getValue());
                });

        balls.stream()
                .filter(b -> Boolean.TRUE.equals(b.getWicket()))
                .collect(java.util.stream.Collectors.groupingBy(
                        Ball::getBowler, java.util.stream.Collectors.counting()))
                .entrySet().stream()
                .max(Comparator.comparingLong(Map.Entry::getValue))
                .ifPresent(e -> {
                    facts.put("topWicketTaker", e.getKey());
                    facts.put("topWicketTakerWickets", e.getValue());
                });
        return facts;
    }

    private AiDtos.QaResult refusal(String reason, String provider) {
        return new AiDtos.QaResult(
                "I cannot answer that from the match data currently available.", provider, "local", false);
    }
}
