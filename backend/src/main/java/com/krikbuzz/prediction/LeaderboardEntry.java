package com.krikbuzz.prediction;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
@Table(name = "leaderboard_entries",
        uniqueConstraints = @UniqueConstraint(columnNames = {"match_id", "user_id"}))
@Getter
@Setter
@NoArgsConstructor
public class LeaderboardEntry {

    @Id
    private UUID id;

    @Column(name = "match_id", nullable = false, length = 64)
    private String matchId;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "user_name", nullable = false, length = 120)
    private String userName;

    @Column(name = "total_points", nullable = false)
    private Integer totalPoints = 0;

    @Column(name = "correct_count", nullable = false)
    private Integer correctCount = 0;

    @Column(name = "prediction_count", nullable = false)
    private Integer predictionCount = 0;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        if (id == null) {
            id = UUID.randomUUID();
        }
        updatedAt = Instant.now();
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }
}
