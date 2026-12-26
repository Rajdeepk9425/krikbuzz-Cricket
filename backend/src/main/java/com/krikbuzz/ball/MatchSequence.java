package com.krikbuzz.ball;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Atomic per-match sequence allocator. The row is locked with SELECT ... FOR UPDATE
 * so concurrent writers can never reuse a seq value.
 */
@Entity
@Table(name = "match_sequences")
@Getter
@Setter
@NoArgsConstructor
public class MatchSequence {

    @Id
    @Column(name = "match_id", length = 64)
    private String matchId;

    @Column(name = "next_seq", nullable = false)
    private Long nextSeq = 1L;

    public MatchSequence(String matchId, Long nextSeq) {
        this.matchId = matchId;
        this.nextSeq = nextSeq;
    }
}
