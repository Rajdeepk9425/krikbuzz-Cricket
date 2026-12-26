package com.krikbuzz.match;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "innings", uniqueConstraints = @UniqueConstraint(columnNames = {"match_id", "innings_no"}))
@Getter
@Setter
@NoArgsConstructor
public class Innings {

    @Id
    private UUID id;

    @Column(name = "match_id", nullable = false)
    private String matchId;

    @Column(name = "innings_no", nullable = false)
    private Integer inningsNo;

    @Column(name = "batting_team", nullable = false, length = 64)
    private String battingTeam;

    @Column(name = "bowling_team", nullable = false, length = 64)
    private String bowlingTeam;

    @Column(name = "total_runs", nullable = false)
    private Integer totalRuns = 0;

    @Column(nullable = false)
    private Integer wickets = 0;

    @Column(name = "legal_balls", nullable = false)
    private Integer legalBalls = 0;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private InningsStatus status = InningsStatus.IN_PROGRESS;

    @Column(name = "target_runs")
    private Integer targetRuns;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        if (id == null) {
            id = UUID.randomUUID();
        }
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }
}
