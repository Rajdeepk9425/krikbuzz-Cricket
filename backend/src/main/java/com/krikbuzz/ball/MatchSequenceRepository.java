package com.krikbuzz.ball;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;
import java.util.Optional;

public interface MatchSequenceRepository extends JpaRepository<MatchSequence, String> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from MatchSequence s where s.matchId = :matchId")
    Optional<MatchSequence> findForUpdate(@Param("matchId") String matchId);
}
