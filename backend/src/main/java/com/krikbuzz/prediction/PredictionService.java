package com.krikbuzz.prediction;

import com.krikbuzz.ball.Ball;
import com.krikbuzz.ball.BallRepository;
import com.krikbuzz.ball.ScoreCalculator;
import com.krikbuzz.common.BadRequestException;
import com.krikbuzz.common.ConflictException;
import com.krikbuzz.common.NotFoundException;
import com.krikbuzz.realtime.MatchEventPublisher;
import com.krikbuzz.realtime.PublishAfterCommit;
import com.krikbuzz.user.User;
import com.krikbuzz.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class PredictionService {

    private final PredictionRepository predictionRepository;
    private final LeaderboardService leaderboardService;
    private final BallRepository ballRepository;
    private final UserRepository userRepository;
    private final MatchEventPublisher publisher;

    public PredictionService(PredictionRepository predictionRepository,
                             LeaderboardService leaderboardService,
                             BallRepository ballRepository,
                             UserRepository userRepository,
                             MatchEventPublisher publisher) {
        this.predictionRepository = predictionRepository;
        this.leaderboardService = leaderboardService;
        this.ballRepository = ballRepository;
        this.userRepository = userRepository;
        this.publisher = publisher;
    }

    /**
     * FR-012/FR-013: one prediction per fan per over. Predictions may only be
     * submitted for the next over and lock the moment that over begins.
     */
    @Transactional
    public Prediction submit(UUID userId, String matchId, PredictionDtos.PredictionRequest request) {
        Bucket bucket = Bucket.fromLabel(request.bucket())
                .orElseThrow(() -> new BadRequestException("bucket must be one of: 0-5, 6-10, 11+"));
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found"));

        int currentOver = currentOver(matchId, request.innings());
        int nextOver = currentOver + 1;
        int requestedOver = request.over();

        if (requestedOver < nextOver) {
            throw new ConflictException("Over " + requestedOver + " has already started; predictions are locked");
        }
        if (requestedOver > nextOver) {
            throw new BadRequestException("Predictions can only be submitted for the next over (" + nextOver + ")");
        }

        predictionRepository.findByUserIdAndMatchIdAndInningsNoAndOverNo(
                        userId, matchId, request.innings(), requestedOver)
                .ifPresent(existing -> {
                    throw new ConflictException("You already have a prediction for over " + requestedOver);
                });

        Prediction prediction = new Prediction();
        prediction.setMatchId(matchId);
        prediction.setUserId(userId);
        prediction.setInningsNo(request.innings());
        prediction.setOverNo(requestedOver);
        prediction.setBucket(bucket);
        prediction.setStatus(PredictionStatus.PENDING);
        prediction = predictionRepository.save(prediction);

        PublishAfterCommit.run(() -> publisher.broadcast(matchId, Map.of(
                "type", "prediction",
                "matchId", matchId,
                "innings", prediction.getInningsNo(),
                "over", prediction.getOverNo(),
                "userId", user.getId().toString(),
                "userName", user.getName(),
                "bucket", bucket.label(),
                "status", prediction.getStatus().name())));
        return prediction;
    }

    /** Locks submissions for an over once its first legal delivery is bowled. */
    @Transactional
    public void lockOver(String matchId, int inningsNo, int overNo) {
        List<Prediction> pending = predictionRepository
                .findByMatchIdAndInningsNoAndOverNo(matchId, inningsNo, overNo).stream()
                .filter(p -> p.getStatus() == PredictionStatus.PENDING)
                .toList();
        pending.forEach(p -> p.setStatus(PredictionStatus.LOCKED));
        if (!pending.isEmpty()) {
            predictionRepository.saveAll(pending);
        }
    }

    /**
     * FR-014: when an over completes, score every prediction for it.
     * 10 points for the correct bucket, 3 for the adjacent bucket.
     */
    @Transactional
    public void scoreOverIfComplete(String matchId, int inningsNo, int overNo) {
        List<Ball> overBalls = ballRepository.findByMatchIdAndInningsNoOrderBySeqAsc(matchId, inningsNo)
                .stream()
                .filter(b -> b.getOverNo() != null && b.getOverNo() == overNo)
                .toList();
        boolean complete = overBalls.stream().anyMatch(b -> Boolean.TRUE.equals(b.getLegal()))
                && overBalls.stream().filter(b -> Boolean.TRUE.equals(b.getLegal())).count() == 6;
        if (!complete) {
            return;
        }
        int runs = ScoreCalculator.runsInOver(overBalls, overNo);
        Bucket actual = Bucket.forRuns(runs);

        List<Prediction> predictions = predictionRepository
                .findByMatchIdAndInningsNoAndOverNo(matchId, inningsNo, overNo).stream()
                .filter(p -> p.getStatus() != PredictionStatus.SCORED)
                .toList();
        for (Prediction prediction : predictions) {
            int points = prediction.getBucket().pointsFor(actual);
            boolean correct = points == 10;
            prediction.setPoints(points);
            prediction.setStatus(PredictionStatus.SCORED);
            prediction.setScoredAt(Instant.now());
            leaderboardService.addPoints(matchId, prediction.getUserId(),
                    userName(prediction.getUserId()), points, correct);
        }
        if (!predictions.isEmpty()) {
            predictionRepository.saveAll(predictions);
            PublishAfterCommit.run(() -> publisher.broadcast(matchId, Map.of(
                    "type", "over_scored",
                    "matchId", matchId,
                    "innings", inningsNo,
                    "over", overNo,
                    "actualBucket", actual.label(),
                    "runs", runs)));
        }
    }

    @Transactional(readOnly = true)
    public List<PredictionDtos.PredictionView> myPredictions(UUID userId, String matchId) {
        return predictionRepository.findByMatchIdAndUserIdOrderByCreatedAtDesc(matchId, userId)
                .stream()
                .map(PredictionDtos.PredictionView::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public int currentOver(String matchId, int inningsNo) {
        return ballRepository.findByMatchIdAndInningsNoOrderBySeqAsc(matchId, inningsNo).stream()
                .map(Ball::getOverNo)
                .filter(java.util.Objects::nonNull)
                .max(Integer::compareTo)
                .orElse(0);
    }

    @Transactional(readOnly = true)
    public PredictionDtos.PredictionState state(UUID userId, String matchId, int inningsNo) {
        int currentOver = currentOver(matchId, inningsNo);
        int nextOver = currentOver + 1;
        int myPoints = leaderboardService.totalPoints(matchId, userId);
        Integer myRank = leaderboardService.rankOf(matchId, userId).map(PredictionDtos.LeaderboardRow::rank).orElse(null);
        String userName = userRepository.findById(userId).map(User::getName).orElse("You");
        // Submission is open until the over begins (first delivery); the server
        // enforces the lock, the UI countdown is driven by the simulator status.
        return new PredictionDtos.PredictionState(
                currentOver, nextOver, 0L, true, myPoints, myRank, userName);
    }

    private String userName(UUID userId) {
        return userRepository.findById(userId).map(User::getName).orElse("Fan");
    }
}
