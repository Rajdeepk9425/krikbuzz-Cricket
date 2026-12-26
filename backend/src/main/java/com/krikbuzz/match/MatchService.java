package com.krikbuzz.match;

import com.krikbuzz.ball.Ball;
import com.krikbuzz.ball.BallRepository;
import com.krikbuzz.ball.ScoreCalculator;
import com.krikbuzz.common.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class MatchService {

    private final MatchRepository matchRepository;
    private final InningsRepository inningsRepository;
    private final BallRepository ballRepository;

    public MatchService(MatchRepository matchRepository,
                        InningsRepository inningsRepository,
                        BallRepository ballRepository) {
        this.matchRepository = matchRepository;
        this.inningsRepository = inningsRepository;
        this.ballRepository = ballRepository;
    }

    @Transactional(readOnly = true)
    public Match getMatch(String id) {
        return matchRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Match not found: " + id));
    }

    @Transactional(readOnly = true)
    public List<MatchDtos.MatchSummary> listMatches() {
        return matchRepository.findAllByOrderByCreatedAtAsc().stream()
                .map(this::summary)
                .toList();
    }

    @Transactional(readOnly = true)
    public MatchDtos.MatchSummary summary(String id) {
        return summary(getMatch(id));
    }

    @Transactional(readOnly = true)
    public MatchDtos.MatchSummary summary(Match match) {
        int inningsNo = match.getCurrentInnings() == null ? 1 : match.getCurrentInnings();
        Innings innings = inningsRepository.findByMatchIdAndInningsNo(match.getId(), inningsNo)
                .orElse(null);
        MatchDtos.Score score = null;
        if (innings != null) {
            score = new MatchDtos.Score(
                    innings.getBattingTeam(),
                    innings.getTotalRuns(),
                    innings.getWickets(),
                    ScoreCalculator.overs(innings.getLegalBalls()),
                    ScoreCalculator.runRate(innings.getTotalRuns(), innings.getLegalBalls()));
        }
        return new MatchDtos.MatchSummary(
                match.getId(),
                match.getTitle(),
                match.getStatus().name(),
                match.getFormat(),
                match.getVenue(),
                match.getBattingTeam(),
                match.getBowlingTeam(),
                inningsNo,
                match.getTargetRuns(),
                score);
    }

    @Transactional
    public Match createMatch(MatchDtos.MatchCreateRequest request) {
        Match match = new Match();
        match.setId("m-" + java.util.UUID.randomUUID().toString().substring(0, 8));
        match.setTitle(request.title());
        match.setStatus(MatchStatus.UPCOMING);
        match.setFormat(request.format());
        match.setVenue(request.venue());
        match.setBattingTeam(request.battingTeam());
        match.setBowlingTeam(request.bowlingTeam());
        match.setTargetRuns(request.targetRuns());
        match.setCurrentInnings(1);
        match = matchRepository.save(match);

        Innings innings = new Innings();
        innings.setMatchId(match.getId());
        innings.setInningsNo(1);
        innings.setBattingTeam(request.battingTeam());
        innings.setBowlingTeam(request.bowlingTeam());
        innings.setTargetRuns(request.targetRuns());
        inningsRepository.save(innings);
        return match;
    }

    /** Scoreboard snapshot used by REST responses and the WebSocket snapshot event. */
    @Transactional(readOnly = true)
    public Map<String, Object> scoreboard(String matchId) {
        Match match = getMatch(matchId);
        List<Innings> inningsList = inningsRepository.findByMatchIdOrderByInningsNoAsc(matchId);

        Map<String, Object> board = new LinkedHashMap<>();
        board.put("matchId", match.getId());
        board.put("title", match.getTitle());
        board.put("status", match.getStatus().name());
        board.put("format", match.getFormat());
        board.put("venue", match.getVenue());
        board.put("battingTeam", match.getBattingTeam());
        board.put("bowlingTeam", match.getBowlingTeam());
        board.put("targetRuns", match.getTargetRuns());

        List<Map<String, Object>> inningsViews = new ArrayList<>();
        for (Innings innings : inningsList) {
            Map<String, Object> view = new LinkedHashMap<>();
            view.put("innings", innings.getInningsNo());
            view.put("battingTeam", innings.getBattingTeam());
            view.put("bowlingTeam", innings.getBowlingTeam());
            view.put("runs", innings.getTotalRuns());
            view.put("wickets", innings.getWickets());
            view.put("overs", ScoreCalculator.overs(innings.getLegalBalls()));
            view.put("legalBalls", innings.getLegalBalls());
            view.put("runRate", ScoreCalculator.runRate(innings.getTotalRuns(), innings.getLegalBalls()));
            view.put("targetRuns", innings.getTargetRuns());
            view.put("status", innings.getStatus().name());
            if (innings.getTargetRuns() != null) {
                view.put("requiredRuns", Math.max(0, innings.getTargetRuns() - innings.getTotalRuns()));
            }
            inningsViews.add(view);
        }
        board.put("innings", inningsViews);

        List<Ball> balls = ballRepository.findByMatchIdOrderBySeqAsc(matchId);
        if (!balls.isEmpty()) {
            Ball last = balls.get(balls.size() - 1);
            board.put("batter", last.getBatter());
            board.put("bowler", last.getBowler());
            board.put("lastSeq", last.getSeq());
        }
        board.put("totalBalls", balls.size());
        return board;
    }
}
