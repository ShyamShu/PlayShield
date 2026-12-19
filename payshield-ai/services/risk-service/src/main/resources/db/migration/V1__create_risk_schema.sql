CREATE TABLE processed_events (
    event_id     UUID         PRIMARY KEY,
    topic        VARCHAR(100) NOT NULL,
    processed_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- Risk Service's own projection of transactions, built from events only
CREATE TABLE transaction_history (
    transaction_id   UUID          PRIMARY KEY,
    event_id         UUID          NOT NULL,
    customer_ref     VARCHAR(64)   NOT NULL,
    merchant_ref     VARCHAR(64)   NOT NULL,
    amount           NUMERIC(19,4) NOT NULL CHECK (amount > 0),
    currency         CHAR(3)       NOT NULL,
    transaction_type VARCHAR(20)   NOT NULL,
    payment_status   VARCHAR(20)   NOT NULL,
    channel          VARCHAR(20)   NOT NULL,
    device_ref       VARCHAR(64),
    occurred_at      TIMESTAMPTZ   NOT NULL,
    event_created_at TIMESTAMPTZ   NOT NULL,
    received_at      TIMESTAMPTZ   NOT NULL DEFAULT now()
);
CREATE INDEX ix_history_customer_time ON transaction_history (customer_ref, occurred_at DESC);
CREATE INDEX ix_history_occurred_at   ON transaction_history (occurred_at);

CREATE TABLE ruleset_versions (
    version_no       INTEGER      PRIMARY KEY,
    medium_threshold INTEGER      NOT NULL,
    high_threshold   INTEGER      NOT NULL,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    created_by       UUID,
    change_reason    VARCHAR(500),
    CONSTRAINT ck_ruleset_thresholds CHECK (
        medium_threshold > 0 AND high_threshold > medium_threshold AND high_threshold <= 100)
);

CREATE TABLE rule_definitions (
    code        VARCHAR(50)   PRIMARY KEY,
    name        VARCHAR(100)  NOT NULL,
    description VARCHAR(1000) NOT NULL
);

-- Immutable: one row per rule per ruleset version (full snapshot)
CREATE TABLE rule_versions (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    ruleset_version INTEGER     NOT NULL REFERENCES ruleset_versions (version_no),
    rule_code       VARCHAR(50) NOT NULL REFERENCES rule_definitions (code),
    active          BOOLEAN     NOT NULL,
    severity        VARCHAR(10) NOT NULL,
    points          INTEGER     NOT NULL,
    params          JSONB       NOT NULL,
    CONSTRAINT ck_rule_severity CHECK (severity IN ('LOW', 'MEDIUM', 'HIGH')),
    CONSTRAINT ck_rule_points   CHECK (points BETWEEN 0 AND 100),
    CONSTRAINT uq_rule_per_ruleset UNIQUE (ruleset_version, rule_code)
);

CREATE TABLE risk_results (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    transaction_id  UUID        NOT NULL,
    source_event_id UUID        NOT NULL,
    customer_ref    VARCHAR(64) NOT NULL,
    score           INTEGER     NOT NULL,
    category        VARCHAR(10) NOT NULL,
    ruleset_version INTEGER     NOT NULL REFERENCES ruleset_versions (version_no),
    limitations     JSONB       NOT NULL DEFAULT '[]'::jsonb,
    correlation_id  VARCHAR(64),
    evaluated_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_risk_score    CHECK (score BETWEEN 0 AND 100),
    CONSTRAINT ck_risk_category CHECK (category IN ('LOW', 'MEDIUM', 'HIGH')),
    CONSTRAINT uq_risk_transaction UNIQUE (transaction_id),
    CONSTRAINT uq_risk_source_event UNIQUE (source_event_id)
);
CREATE INDEX ix_risk_category_time ON risk_results (category, evaluated_at DESC);
CREATE INDEX ix_risk_customer      ON risk_results (customer_ref);

CREATE TABLE triggered_rules (
    id             UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    risk_result_id UUID        NOT NULL REFERENCES risk_results (id) ON DELETE CASCADE,
    rule_code      VARCHAR(50) NOT NULL REFERENCES rule_definitions (code),
    severity       VARCHAR(10) NOT NULL,
    points         INTEGER     NOT NULL,
    evidence       JSONB       NOT NULL,
    -- a rule can count at most once per result
    CONSTRAINT uq_triggered_once UNIQUE (risk_result_id, rule_code)
);

CREATE TABLE outbox_events (
    id             UUID         PRIMARY KEY,
    aggregate_type VARCHAR(50)  NOT NULL,
    aggregate_id   UUID         NOT NULL,
    partition_key  VARCHAR(100) NOT NULL,
    event_type     VARCHAR(100) NOT NULL,
    schema_version INTEGER      NOT NULL CHECK (schema_version > 0),
    correlation_id VARCHAR(64),
    payload        JSONB        NOT NULL,
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    published_at   TIMESTAMPTZ,
    attempts       INTEGER      NOT NULL DEFAULT 0
);
CREATE INDEX ix_outbox_unpublished ON outbox_events (created_at) WHERE published_at IS NULL;