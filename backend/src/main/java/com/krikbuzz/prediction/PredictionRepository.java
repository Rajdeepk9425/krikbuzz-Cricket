package com.krikbuzz.prediction;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PredictionRepository extends JpaRepository<Prediction, UUID> {

    Optional<Prediction> findByUserIdAndMatchIdAndInningsNoAndOverNo(
            UUID userId, String matchId, Integer inningsNo, Integer overNo);

    List<Prediction> findByMatchIdAndInningsNoAndOverNo(
            String matchId, Integer inningsNo, Integer overNo);

    List<Prediction> findByMatchIdAndUserIdOrderByCreatedAtDesc(String matchId, UUID userId);

    List<Prediction> findByMatchIdOrderByCreatedAtAsc(String matchId);
}
