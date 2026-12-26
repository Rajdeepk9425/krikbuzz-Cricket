package com.krikbuzz.prediction;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class BucketTest {

    @Test
    void mapsRunsToBuckets() {
        assertThat(Bucket.forRuns(0)).isEqualTo(Bucket.ZERO_TO_FIVE);
        assertThat(Bucket.forRuns(5)).isEqualTo(Bucket.ZERO_TO_FIVE);
        assertThat(Bucket.forRuns(6)).isEqualTo(Bucket.SIX_TO_TEN);
        assertThat(Bucket.forRuns(10)).isEqualTo(Bucket.SIX_TO_TEN);
        assertThat(Bucket.forRuns(11)).isEqualTo(Bucket.ELEVEN_PLUS);
        assertThat(Bucket.forRuns(30)).isEqualTo(Bucket.ELEVEN_PLUS);
    }

    @Test
    void scoresRightBucketTenAdjacentThree() {
        assertThat(Bucket.ZERO_TO_FIVE.pointsFor(Bucket.ZERO_TO_FIVE)).isEqualTo(10);
        assertThat(Bucket.ZERO_TO_FIVE.pointsFor(Bucket.SIX_TO_TEN)).isEqualTo(3);
        assertThat(Bucket.ZERO_TO_FIVE.pointsFor(Bucket.ELEVEN_PLUS)).isZero();

        assertThat(Bucket.SIX_TO_TEN.pointsFor(Bucket.SIX_TO_TEN)).isEqualTo(10);
        assertThat(Bucket.SIX_TO_TEN.pointsFor(Bucket.ZERO_TO_FIVE)).isEqualTo(3);
        assertThat(Bucket.SIX_TO_TEN.pointsFor(Bucket.ELEVEN_PLUS)).isEqualTo(3);

        assertThat(Bucket.ELEVEN_PLUS.pointsFor(Bucket.ELEVEN_PLUS)).isEqualTo(10);
        assertThat(Bucket.ELEVEN_PLUS.pointsFor(Bucket.SIX_TO_TEN)).isEqualTo(3);
        assertThat(Bucket.ELEVEN_PLUS.pointsFor(Bucket.ZERO_TO_FIVE)).isZero();
    }

    @Test
    void parsesLabels() {
        assertThat(Bucket.fromLabel("0-5")).contains(Bucket.ZERO_TO_FIVE);
        assertThat(Bucket.fromLabel("6-10")).contains(Bucket.SIX_TO_TEN);
        assertThat(Bucket.fromLabel("11+")).contains(Bucket.ELEVEN_PLUS);
        assertThat(Bucket.fromLabel("nonsense")).isEmpty();
        assertThat(Bucket.fromLabel(null)).isEmpty();
    }
}
