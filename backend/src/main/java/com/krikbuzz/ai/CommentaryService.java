package com.krikbuzz.ai;

import com.krikbuzz.ball.Ball;
import com.krikbuzz.ball.BallRepository;
import com.krikbuzz.ball.ScoreCalculator;
import com.krikbuzz.match.Innings;
import com.krikbuzz.match.InningsRepository;
import com.krikbuzz.match.Match;
import com.krikbuzz.match.MatchRepository;
import com.krikbuzz.realtime.MatchEventPublisher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ExecutorService;

/**
 * FR-019: one line of AI commentary per ball, generated asynchronously from the
 * persisted delivery context. A slow or unavailable AI provider can never block
 * the ball feed.
 */
@Service
public class CommentaryService {

    private static final Logger log = LoggerFactory.getLogger(CommentaryService.class);

    private final AiService aiService;
    private final BallRepository ballRepository;
    private final InningsRepository inningsRepository;
    private final MatchRepository matchRepository;
    private final MatchEventPublisher publisher;
    private final ExecutorService aiExecutor;
    private final boolean commentaryEnabled;

    public CommentaryService(AiService aiService,
                             BallRepository ballRepository,
                             InningsRepository inningsRepository,
                             MatchRepository matchRepository,
                             MatchEventPublisher publisher,
                             @Qualifier("aiExecutor") ExecutorService aiExecutor,
                             @Value("${krikbuzz.ai.commentary-enabled:true}") boolean commentaryEnabled) {
        this.aiService = aiService;
        this.ballRepository = ballRepository;
        this.inningsRepository = inningsRepository;
        this.matchRepository = matchRepository;
        this.publisher = publisher;
        this.aiExecutor = aiExecutor;
        this.commentaryEnabled = commentaryEnabled;
    }

    /** Enqueue commentary work for a freshly committed ball. Never blocks the caller. */
    public void enqueueCommentary(Ball ball) {
        if (!commentaryEnabled) {
            return;
        }
        aiExecutor.submit(() -> {
            try {
                long start = System.currentTimeMillis();
                Match match = matchRepository.findById(ball.getMatchId()).orElse(null);
                Innings innings = inningsRepository
                        .findByMatchIdAndInningsNo(ball.getMatchId(), ball.getInningsNo()).orElse(null);

                MatchScore score = new MatchScore(
                        ball.getMatchId(),
                        match == null ? "Match" : match.getTitle(),
                        innings == null ? "Team" : innings.getBattingTeam(),
                        innings == null ? "Team" : innings.getBowlingTeam(),
                        ball.getInningsNo(),
                        innings == null ? 0 : innings.getTotalRuns(),
                        innings == null ? 0 : innings.getWickets(),
                        innings == null ? "0" : ScoreCalculator.overs(innings.getLegalBalls()),
                        innings == null ? 0.0
                                : ScoreCalculator.runRate(innings.getTotalRuns(), innings.getLegalBalls()),
                        ball.getBatter(),
                        ball.getBowler());

                AiDtos.CommentaryResult result = aiService.generateCommentary(ball, score);
                long latency = System.currentTimeMillis() - start;

                // Attach the commentary to the stored ball and broadcast it separately.
                ballRepository.findById(ball.getId()).ifPresent(stored -> {
                    stored.setCommentary(result.content());
                    ballRepository.save(stored);
                });
                aiService.recordOutput(ball.getMatchId(), ball.getSeq(), "COMMENTARY",
                        result.content(), result.provider(), result.model(), "OK", latency);

                publisher.broadcast(ball.getMatchId(), Map.of(
                        "type", "commentary",
                        "matchId", ball.getMatchId(),
                        "seq", ball.getSeq(),
                        "content", result.content(),
                        "provider", result.provider()));
            } catch (Exception ex) {
                // AI commentary is optional; never let it affect the live feed.
                log.warn("Commentary generation failed for ball seq {}: {}", ball.getSeq(), ex.getMessage());
            }
        });
    }
}
