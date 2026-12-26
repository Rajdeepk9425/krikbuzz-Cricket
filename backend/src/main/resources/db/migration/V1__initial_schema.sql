-- Krikbuzz Live - initial schema (PostgreSQL 14+)
-- Version-controlled via Flyway. Database is the source of truth for all state.

CREATE TABLE users (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name          VARCHAR(120) NOT NULL,
    email         VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role          VARCHAR(20)  NOT NULL DEFAULT 'FAN',
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE matches (
    id              VARCHAR(64) PRIMARY KEY,
    title           VARCHAR(255) NOT NULL,
    status          VARCHAR(20)  NOT NULL DEFAULT 'LIVE',
    current_innings INT          NOT NULL DEFAULT 1,
    batting_team    VARCHAR(64),
    bowling_team    VARCHAR(64),
    venue           VARCHAR(255),
    format          VARCHAR(32)  NOT NULL DEFAULT 'T20',
    target_runs     INT,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE innings (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    match_id      VARCHAR(64) NOT NULL REFERENCES matches (id) ON DELETE CASCADE,
    innings_no    INT         NOT NULL,
    batting_team  VARCHAR(64) NOT NULL,
    bowling_team  VARCHAR(64) NOT NULL,
    total_runs    INT         NOT NULL DEFAULT 0,
    wickets       INT         NOT NULL DEFAULT 0,
    legal_balls   INT         NOT NULL DEFAULT 0,
    status        VARCHAR(20) NOT NULL DEFAULT 'IN_PROGRESS',
    target_runs   INT,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (match_id, innings_no)
);

-- Atomic per-match sequence allocation so concurrent writers cannot reuse a seq.
CREATE TABLE match_sequences (
    match_id  VARCHAR(64) PRIMARY KEY REFERENCES matches (id) ON DELETE CASCADE,
    next_seq  BIGINT NOT NULL DEFAULT 1
);

CREATE TABLE balls (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    match_id     VARCHAR(64)  NOT NULL REFERENCES matches (id) ON DELETE CASCADE,
    innings_no   INT          NOT NULL,
    seq          BIGINT       NOT NULL,
    over_no      INT          NOT NULL,
    ball_in_over INT          NOT NULL,
    batter       VARCHAR(120) NOT NULL,
    bowler       VARCHAR(120) NOT NULL,
    batter_runs  INT          NOT NULL DEFAULT 0,
    extras       INT          NOT NULL DEFAULT 0,
    extra_type   VARCHAR(20)  NOT NULL DEFAULT 'NONE',
    wicket       BOOLEAN      NOT NULL DEFAULT FALSE,
    legal        BOOLEAN      NOT NULL DEFAULT TRUE,
    commentary   TEXT,
    occurred_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    UNIQUE (match_id, seq)
);

CREATE INDEX idx_balls_match_seq ON balls (match_id, seq);
CREATE INDEX idx_balls_match_innings_over ON balls (match_id, innings_no, over_no);

CREATE TABLE predictions (
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    match_id   VARCHAR(64) NOT NULL REFERENCES matches (id) ON DELETE CASCADE,
    user_id    UUID        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    innings_no INT         NOT NULL,
    over_no    INT         NOT NULL,
    bucket     VARCHAR(10) NOT NULL,
    points     INT         NOT NULL DEFAULT 0,
    status     VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    scored_at  TIMESTAMPTZ,
    UNIQUE (user_id, match_id, innings_no, over_no)
);

CREATE INDEX idx_predictions_match_over ON predictions (match_id, innings_no, over_no);

CREATE TABLE chat_messages (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    match_id          VARCHAR(64)  NOT NULL REFERENCES matches (id) ON DELETE CASCADE,
    user_id           UUID         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    user_name         VARCHAR(120) NOT NULL,
    text              VARCHAR(1000) NOT NULL,
    moderation_status VARCHAR(20)  NOT NULL DEFAULT 'APPROVED',
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_chat_match_created ON chat_messages (match_id, created_at);

-- AI outputs are informational only; never authoritative for scores.
CREATE TABLE ai_outputs (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    match_id    VARCHAR(64) NOT NULL,
    related_seq BIGINT,
    output_type VARCHAR(20) NOT NULL,
    content     TEXT        NOT NULL,
    provider    VARCHAR(40) NOT NULL,
    model       VARCHAR(80),
    status      VARCHAR(20) NOT NULL,
    latency_ms  INT,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_ai_outputs_match ON ai_outputs (match_id, created_at);

CREATE TABLE leaderboard_entries (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    match_id         VARCHAR(64)  NOT NULL REFERENCES matches (id) ON DELETE CASCADE,
    user_id          UUID         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    user_name        VARCHAR(120) NOT NULL,
    total_points     INT          NOT NULL DEFAULT 0,
    correct_count    INT          NOT NULL DEFAULT 0,
    prediction_count INT          NOT NULL DEFAULT 0,
    updated_at       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    UNIQUE (match_id, user_id)
);

-- Always-live demo match (challenge requirement: match id must be 'demo').
INSERT INTO matches (id, title, status, current_innings, batting_team, bowling_team, venue, format, target_runs)
VALUES ('demo', 'Krikbuzz Demo: India vs Australia', 'LIVE', 1, 'India', 'Australia', 'Krikbuzz Arena', 'T20', 206);

INSERT INTO innings (match_id, innings_no, batting_team, bowling_team, target_runs, status)
VALUES ('demo', 1, 'India', 'Australia', 206, 'IN_PROGRESS');

INSERT INTO match_sequences (match_id, next_seq) VALUES ('demo', 1);
