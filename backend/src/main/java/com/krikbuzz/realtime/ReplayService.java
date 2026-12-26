package com.krikbuzz.realtime;

import com.krikbuzz.ball.Ball;
import com.krikbuzz.ball.BallRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Replay / catch-up: returns every persisted ball with seq greater than since, in order. */
@Service
public class ReplayService {

    private final BallRepository ballRepository;

    public ReplayService(BallRepository ballRepository) {
        this.ballRepository = ballRepository;
    }

    @Transactional(readOnly = true)
    public List<Ball> replay(String matchId, long since) {
        return ballRepository.findByMatchIdAndSeqGreaterThanOrderBySeqAsc(matchId, since);
    }

    /** Highest contiguous seq persisted for the match (0 when no balls exist). */
    @Transactional(readOnly = true)
    public long highWaterMark(String matchId) {
        return ballRepository.findByMatchIdOrderBySeqAsc(matchId).stream()
                .map(Ball::getSeq)
                .max(Long::compareTo)
                .orElse(0L);
    }
}
