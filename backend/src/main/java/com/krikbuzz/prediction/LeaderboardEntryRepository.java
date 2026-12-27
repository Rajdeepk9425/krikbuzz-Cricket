package com.krikbuzz.prediction;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LeaderboardEntryRepository extends JpaRepository<LeaderboardEntry, UUID> {

    Optional<LeaderboardEntry> findByMatchIdAndUserId(String matchId, UUID userId);

    List<LeaderboardEntry> findByMatchIdOrderByTotalPointsDescCorrectCountDescUserNameAsc(String matchId);
}
