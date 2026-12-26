package com.krikbuzz.simulator;

import com.krikbuzz.ball.BallService;
import com.krikbuzz.ball.ExtraType;
import com.krikbuzz.ball.MatchSequence;
import com.krikbuzz.ball.MatchSequenceRepository;
import com.krikbuzz.match.Innings;
import com.krikbuzz.match.InningsRepository;
import com.krikbuzz.match.Match;
import com.krikbuzz.match.MatchRepository;
import com.krikbuzz.match.MatchStatus;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * FR-009 / NFR-002: the always-live demo match simulator. Generates at least one
 * delivery every three seconds and loops indefinitely so the product can be
 * evaluated without an external cricket data provider.
 */
@Component
public class DemoSimulator {

    private static final Logger log = LoggerFactory.getLogger(DemoSimulator.class);

    public static final String DEMO_MATCH_ID = "demo";

    private static final List<String> BATTERS = List.of(
            "Rohit Sharma", "Virat Kohli", "Suryakumar Yadav", "Rishabh Pant",
            "Hardik Pandya", "Shivam Dube", "Jitesh Sharma", "Rinku Singh");
    private static final List<String> BOWLERS = List.of(
            "Pat Cummins", "Jasprit Bumrah", "Josh Hazlewood", "Adam Zampa",
            "Mitchell Starc", "Glenn Maxwell", "Cameron Green", "Spencer Johnson");

    private final BallService ballService;
    private final MatchRepository matchRepository;
    private final InningsRepository inningsRepository;
    private final MatchSequenceRepository sequenceRepository;

    private final boolean enabled;
    private final long intervalMs;

    private final AtomicBoolean running = new AtomicBoolean(false);
    private volatile Instant lastBallAt;

    public DemoSimulator(BallService ballService,
                         MatchRepository matchRepository,
                         InningsRepository inningsRepository,
                         MatchSequenceRepository sequenceRepository,
                         @Value("${krikbuzz.simulator.enabled:true}") boolean enabled,
                         @Value("${krikbuzz.simulator.interval-ms:2500}") long intervalMs) {
        this.ballService = ballService;
        this.matchRepository = matchRepository;
        this.inningsRepository = inningsRepository;
        this.sequenceRepository = sequenceRepository;
        this.enabled = enabled;
        this.intervalMs = intervalMs;
    }

    @PostConstruct
    void startOnBoot() {
        if (enabled) {
            start();
            log.info("Demo simulator started for match '{}' (interval {} ms)", DEMO_MATCH_ID, intervalMs);
        }
    }

    @Scheduled(fixedDelayString = "${krikbuzz.simulator.interval-ms:2500}")
    public void tick() {
        if (!enabled || !running.get()) {
            return;
        }
        try {
            deliverOne();
        } catch (Exception ex) {
            // Never let a simulation error stop the loop.
            log.warn("Simulator delivery failed: {}", ex.getMessage());
        }
    }

    public void start() {
        running.set(true);
    }

    public void stop() {
        running.set(false);
    }

    public boolean isRunning() {
        return running.get();
    }

    public Instant getLastBallAt() {
        return lastBallAt;
    }

    public long getIntervalMs() {
        return intervalMs;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public java.util.Map<String, Object> status() {
        java.util.Map<String, Object> status = new java.util.LinkedHashMap<>();
        status.put("matchId", DEMO_MATCH_ID);
        status.put("running", running.get());
        status.put("enabled", enabled);
        status.put("intervalMs", intervalMs);
        status.put("lastBallAt", lastBallAt == null ? null : lastBallAt.toString());
        return status;
    }

    private void deliverOne() {
        Match match = matchRepository.findById(DEMO_MATCH_ID).orElse(null);
        if (match == null) {
            return;
        }
        Innings innings = inningsRepository
                .findByMatchIdAndInningsNo(DEMO_MATCH_ID, match.getCurrentInnings())
                .orElse(null);
        if (innings == null || innings.getStatus() == com.krikbuzz.match.InningsStatus.COMPLETED) {
            startNextInnings(match);
            innings = inningsRepository
                    .findByMatchIdAndInningsNo(DEMO_MATCH_ID, match.getCurrentInnings())
                    .orElse(null);
            if (innings == null) {
                return;
            }
        }
        if (innings.getLegalBalls() >= 120 || innings.getWickets() >= 10) {
            completeInnings(match, innings);
            startNextInnings(match);
            return;
        }

        String batter = BATTERS.get(ThreadLocalRandom.current().nextInt(BATTERS.size()));
        String bowler = BOWLERS.get(ThreadLocalRandom.current().nextInt(BOWLERS.size()));
        Delivery delivery = generateDelivery();

        ballService.addBall(DEMO_MATCH_ID, innings.getInningsNo(), batter, bowler,
                delivery.runs(), delivery.extraType(), delivery.wicket());
        lastBallAt = Instant.now();
    }

    /** Weighted random delivery generator: plausible T20 outcomes incl. extras and wickets. */
    private Delivery generateDelivery() {
        int roll = ThreadLocalRandom.current().nextInt(100);
        if (roll < 24) {
            return new Delivery(0, ExtraType.NONE, false);
        }
        if (roll < 44) {
            return new Delivery(1, ExtraType.NONE, false);
        }
        if (roll < 54) {
            return new Delivery(2, ExtraType.NONE, false);
        }
        if (roll < 61) {
            return new Delivery(3, ExtraType.NONE, false);
        }
        if (roll < 73) {
            return new Delivery(4, ExtraType.NONE, false);
        }
        if (roll < 81) {
            return new Delivery(6, ExtraType.NONE, false);
        }
        if (roll < 90) {
            return new Delivery(0, ExtraType.WIDE, false);
        }
        if (roll < 95) {
            return new Delivery(0, ExtraType.NO_BALL, false);
        }
        return new Delivery(0, ExtraType.NONE, true);
    }

    private void completeInnings(Match match, Innings innings) {
        innings.setStatus(com.krikbuzz.match.InningsStatus.COMPLETED);
        inningsRepository.save(innings);
    }

    private void startNextInnings(Match match) {
        int nextNo = (match.getCurrentInnings() == null ? 1 : match.getCurrentInnings()) + 1;
        int previousRuns = inningsRepository.findByMatchIdAndInningsNo(DEMO_MATCH_ID, nextNo - 1)
                .map(Innings::getTotalRuns)
                .orElse(0);

        Innings next = new Innings();
        next.setMatchId(DEMO_MATCH_ID);
        next.setInningsNo(nextNo);
        next.setBattingTeam(match.getBowlingTeam());
        next.setBowlingTeam(match.getBattingTeam());
        next.setTargetRuns(previousRuns + 1);
        next.setStatus(com.krikbuzz.match.InningsStatus.IN_PROGRESS);
        inningsRepository.save(next);

        match.setCurrentInnings(nextNo);
        match.setBattingTeam(next.getBattingTeam());
        match.setBowlingTeam(next.getBowlingTeam());
        match.setTargetRuns(next.getTargetRuns());
        match.setStatus(MatchStatus.LIVE);
        matchRepository.save(match);

        sequenceRepository.findById(DEMO_MATCH_ID)
                .orElseGet(() -> sequenceRepository.save(new MatchSequence(DEMO_MATCH_ID, 1L)));
        log.info("Demo match moved to innings {}", nextNo);
    }

    private record Delivery(int runs, ExtraType extraType, boolean wicket) {
    }
}
