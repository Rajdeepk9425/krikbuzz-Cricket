package com.krikbuzz.prediction;

import java.util.Optional;

/** Prediction range for the next over: 0-5, 6-10 or 11+ runs. */
public enum Bucket {
    ZERO_TO_FIVE("0-5"),
    SIX_TO_TEN("6-10"),
    ELEVEN_PLUS("11+");

    private final String label;

    Bucket(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public static Optional<Bucket> fromLabel(String label) {
        if (label == null) {
            return Optional.empty();
        }
        String normalized = label.trim();
        for (Bucket bucket : values()) {
            if (bucket.label.equals(normalized) || bucket.name().equalsIgnoreCase(normalized)) {
                return Optional.of(bucket);
            }
        }
        return Optional.empty();
    }

    /** The bucket a given number of runs falls into. */
    public static Bucket forRuns(int runs) {
        if (runs <= 5) {
            return ZERO_TO_FIVE;
        }
        if (runs <= 10) {
            return SIX_TO_TEN;
        }
        return ELEVEN_PLUS;
    }

    /** Adjacent buckets are 0-5 <-> 6-10 and 6-10 <-> 11+. */
    public boolean adjacentTo(Bucket other) {
        if (other == null) {
            return false;
        }
        return (this == ZERO_TO_FIVE && other == SIX_TO_TEN)
                || (this == SIX_TO_TEN && other == ZERO_TO_FIVE)
                || (this == SIX_TO_TEN && other == ELEVEN_PLUS)
                || (this == ELEVEN_PLUS && other == SIX_TO_TEN);
    }

    /** 10 points for the right bucket, 3 for the adjacent one, 0 otherwise. */
    public int pointsFor(Bucket actual) {
        if (actual == null) {
            return 0;
        }
        if (this == actual) {
            return 10;
        }
        return adjacentTo(actual) ? 3 : 0;
    }
}
