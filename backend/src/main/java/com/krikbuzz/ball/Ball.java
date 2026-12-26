package com.krikbuzz.ball;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

/** Immutable event record: once persisted, a ball is never modified. */
@Entity
@Table(name = "balls", uniqueConstraints = @UniqueConstraint(columnNames = {"match_id", "seq"}))
@Getter
@Setter
@NoArgsConstructor
public class Ball {

    @Id
    private UUID id;

    @Column(name = "match_id", nullable = false, length = 64)
    private String matchId;

    @Column(name = "innings_no", nullable = false)
    private Integer inningsNo;

    /** Monotonically increasing sequence number within the match. */
    @Column(nullable = false)
    private Long seq;

    @Column(name = "over_no", nullable = false)
    private Integer overNo;

    @Column(name = "ball_in_over", nullable = false)
    private Integer ballInOver;

    @Column(nullable = false, length = 120)
    private String batter;

    @Column(nullable = false, length = 120)
    private String bowler;

    @Column(name = "batter_runs", nullable = false)
    private Integer batterRuns = 0;

    @Column(nullable = false)
    private Integer extras = 0;

    @Enumerated(EnumType.STRING)
    @Column(name = "extra_type", nullable = false, length = 20)
    private ExtraType extraType = ExtraType.NONE;

    @Column(nullable = false)
    private Boolean wicket = false;

    @Column(nullable = false)
    private Boolean legal = true;

    @Column(columnDefinition = "TEXT")
    private String commentary;

    @Column(name = "occurred_at", nullable = false, updatable = false)
    private Instant occurredAt;

    @PrePersist
    void onCreate() {
        if (id == null) {
            id = UUID.randomUUID();
        }
        if (occurredAt == null) {
            occurredAt = Instant.now();
        }
    }

    /** Total runs added by this delivery (batter runs + extras). */
    public int totalRuns() {
        return (batterRuns == null ? 0 : batterRuns) + (extras == null ? 0 : extras);
    }
}
