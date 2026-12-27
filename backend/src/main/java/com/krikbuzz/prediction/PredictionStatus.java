package com.krikbuzz.prediction;

public enum PredictionStatus {
    /** Submitted, waiting for the over to begin. */
    PENDING,
    /** Over has begun; submissions for it are locked. */
    LOCKED,
    /** Over completed and the prediction was scored. */
    SCORED
}
