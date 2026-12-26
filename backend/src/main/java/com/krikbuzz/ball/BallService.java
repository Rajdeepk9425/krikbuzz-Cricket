package com.krikbuzz.ball;

import com.krikbuzz.common.NotFoundException;
import com.krikbuzz.match.Innings;
import com.krikbuzz.match.InningsRepository;
import com.krikbuzz.match.MatchRepository;
import com.krikbuzz.prediction.PredictionService;
import com.krikbuzz.realtime.MatchEventPublisher;
import com.krikbuzz.realtime.PublishAfterCommit;
import com.krikbuzz.ai.CommentaryService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class BallService {

    private final MatchRepository matchRepository;
    private final InningsRepository inningsRepository;
    private final MatchSequenceRepository sequenceRepository;
    private final BallRepository ballRepository;
    private final PredictionService predictionService;
    private final CommentaryService commentaryService;
    private final MatchEventPublisher publisher;

    public BallService(MatchRepository matchRepository,
                       InningsRepository inningsRepository,
                       MatchSequenceRepository sequenceRepository,
                       BallRepository ballRepository,
                       PredictionService predictionService,
                       CommentaryService commentaryService,
                       MatchEventPublisher publisher) {
        this.matchRepository = matchRepository;
        this.inningsRepository = inningsRepository;
        this.sequenceRepository = sequenceRepository;
        this.ballRepository = ballRepository;
        this.predictionService = predictionService;
        this.commentaryService = commentaryService;
        this.publisher = publisher;
    }

    /**
     * Validates and persists a delivery transactionally: allocate seq atomically,
     * update innings totals, then (after commit) broadcast the ball event and
     * request AI commentary asynchronously. AI work never blocks the feed.
     */
    @Transactional
    public Ball addBall(String matchId, int inningsNo, String batter, String bowler,
                        int batterRuns, ExtraType extraType, boolean wicket) {
        if (matchRepository.findById(matchId).isEmpty()) {
            throw new NotFoundException("Match not found: " + matchId);
        }
        Innings innings = inningsRepository.findByMatchIdAndInningsNo(matchId, inningsNo)
                .orElseThrow(() -> new NotFoundException("Innings not found: " + matchId + " #" + inningsNo));

        MatchSequence sequence = sequenceRepository.findForUpdate(matchId)
                .orElseGet(() -> sequenceRepository.save(new MatchSequence(matchId, 1L)));
        long seq = sequence.getNextSeq();
        sequence.setNextSeq(seq + 1);
        sequenceRepository.save(sequence);

        boolean legal = extraType != ExtraType.WIDE && extraType != ExtraType.NO_BALL;
        int legalBalls = innings.getLegalBalls();
        int overNo;
        int ballInOver;
        if (legal) {
            int newLegal = legalBalls + 1;
            overNo = ScoreCalculator.overForLegalBalls(newLegal - 1);
            ballInOver = ScoreCalculator.ballInOverForLegal(newLegal);
            innings.setLegalBalls(newLegal);
        } else {
            overNo = ScoreCalculator.overForLegalBalls(legalBalls);
            ballInOver = ScoreCalculator.ballInOverForIllegal(legalBalls);
        }

        Ball ball = new Ball();
        ball.setMatchId(matchId);
        ball.setInningsNo(inningsNo);
        ball.setSeq(seq);
        ball.setOverNo(overNo);
        ball.setBallInOver(ballInOver);
        ball.setBatter(batter);
        ball.setBowler(bowler);
        ball.setBatterRuns(batterRuns);
        ball.setExtras(extraType == ExtraType.NONE ? 0 : extrasFor(extraType));
        ball.setExtraType(extraType);
        ball.setWicket(wicket && legal);
        ball.setLegal(legal);
        ball = ballRepository.save(ball);

        innings.setTotalRuns(innings.getTotalRuns() + ball.totalRuns());
        innings.setWickets(innings.getWickets() + (Boolean.TRUE.equals(ball.getWicket()) ? 1 : 0));
        inningsRepository.save(innings);

        PublishAfterCommit.run(() -> publisher.broadcast(matchId, BallDtos.BallEvent.from(ball)));
        PublishAfterCommit.run(() -> commentaryService.enqueueCommentary(ball));

        // FR-013: lock predictions for an over the moment it begins.
        if (legal && ballInOver == 1) {
            predictionService.lockOver(matchId, inningsNo, overNo);
        }

        // Score predictions as soon as an over completes (same transaction).
        if (legal && innings.getLegalBalls() % 6 == 0) {
            predictionService.scoreOverIfComplete(matchId, inningsNo, overNo);
        }
        return ball;
    }

    @Transactional(readOnly = true)
    public List<BallDtos.BallEvent> listBalls(String matchId, long since) {
        return ballRepository.findByMatchIdAndSeqGreaterThanOrderBySeqAsc(matchId, since)
                .stream()
                .map(BallDtos.BallEvent::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Ball> inningsBalls(String matchId, int inningsNo) {
        return ballRepository.findByMatchIdAndInningsNoOrderBySeqAsc(matchId, inningsNo);
    }

    @Transactional(readOnly = true)
    public long countBalls(String matchId) {
        return ballRepository.countByMatchId(matchId);
    }

    private int extrasFor(ExtraType extraType) {
        return switch (extraType) {
            case WIDE, NO_BALL -> 1;
            case BYE, LEG_BYE -> 1;
            case NONE -> 0;
        };
    }
}
