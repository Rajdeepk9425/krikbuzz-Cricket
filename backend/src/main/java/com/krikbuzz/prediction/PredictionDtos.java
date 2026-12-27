package com.krikbuzz.prediction;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.UUID;

public final class PredictionDtos {

    private PredictionDtos() {
    }

    public record PredictionRequest(
            @NotNull Integer innings,
            @NotNull Integer over,
            @NotBlank String bucket) {
    }

    public record PredictionView(
            UUID id,
            int innings,
            int over,
            String bucket,
            int points,
            String status,
            Instant createdAt,
            Instant scoredAt) {

        public static PredictionView from(Prediction p) {
            return new PredictionView(
                    p.getId(),
                    p.getInningsNo(),
                    p.getOverNo(),
                    p.getBucket().label(),
                    p.getPoints(),
                    p.getStatus().name(),
                    p.getCreatedAt(),
                    p.getScoredAt());
        }
    }

    public record LeaderboardRow(
            int rank,
            UUID userId,
            String userName,
            int totalPoints,
            int correctCount,
            int predictionCount,
            double accuracy) {
    }

    /** State the prediction UI needs: current/next over, lock countdown, my points. */
    public record PredictionState(
            int currentOver,
            int nextOver,
            long locksInSeconds,
            boolean open,
            int myPoints,
            Integer myRank,
            String myUserName) {
    }
}
