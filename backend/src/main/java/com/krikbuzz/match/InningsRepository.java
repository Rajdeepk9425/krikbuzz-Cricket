package com.krikbuzz.match;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InningsRepository extends JpaRepository<Innings, UUID> {

    List<Innings> findByMatchIdOrderByInningsNoAsc(String matchId);

    Optional<Innings> findByMatchIdAndInningsNo(String matchId, Integer inningsNo);
}
