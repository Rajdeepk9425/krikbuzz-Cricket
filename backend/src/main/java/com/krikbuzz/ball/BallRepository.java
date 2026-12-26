package com.krikbuzz.ball;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BallRepository extends JpaRepository<Ball, UUID> {

    List<Ball> findByMatchIdOrderBySeqAsc(String matchId);

    List<Ball> findByMatchIdAndSeqGreaterThanOrderBySeqAsc(String matchId, Long seq);

    List<Ball> findByMatchIdAndInningsNoOrderBySeqAsc(String matchId, Integer inningsNo);

    Optional<Ball> findFirstByMatchIdAndInningsNoOrderBySeqDesc(String matchId, Integer inningsNo);

    long countByMatchId(String matchId);
}
