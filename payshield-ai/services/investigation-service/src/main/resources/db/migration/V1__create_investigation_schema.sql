-- =====================================================================
-- Inbox: one row per consumed event (idempotent consumer)
-- =====================================================================
CREATE TABLE processed_events (
    event_id     UUID         PRIMARY KEY,
    topic        VARCHAR(100) NOT NULL,
    processed_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- =====================================================================
-- Alerts: immutable record of a qualifying risk evaluation.
-- Snapshot and evidence are copied from the event, because this service
-- must never read the Risk Service's database.
-- =====================================================================
CREATE TABLE alerts (
    id                   UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    transaction_id       UUID         NOT NULL,
    risk_result_id       UUID         NOT NULL,
    source_event_id      UUID         NOT NULL,
    customer_ref         VARCHAR(64)  NOT NULL,
    risk_score           INTEGER      NOT NULL,
    risk_category        VARCHAR(10)  NOT NULL,
    ruleset_version      INTEGER      NOT NULL,
    transaction_snapshot JSONB        NOT NULL,
    triggered_rules      JSONB        NOT NULL,
    limitations          JSONB        NOT NULL DEFAULT '[]'::jsonb,
    evaluated_at         TIMESTAMPTZ  NOT NULL,
    correlation_id       VARCHAR(64),
    created_at           TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT uq_alerts_transaction  UNIQUE (transaction_id),
    CONSTRAINT uq_alerts_source_event UNIQUE (source_event_id),
    CONSTRAINT ck_alerts_score    CHECK (risk_score BETWEEN 0 AND 100),
    CONSTRAINT ck_alerts_category CHECK (risk_category IN ('LOW', 'MEDIUM', 'HIGH'))
);

CREATE INDEX ix_alerts_category_created ON alerts (risk_category, created_at DESC);
CREATE INDEX ix_alerts_customer         ON alerts (customer_ref);
CREATE INDEX ix_alerts_created          ON alerts (created_at DESC);

-- =====================================================================
-- Cases: the mutable workflow object. One case per alert (decision D5).
-- =====================================================================
CREATE TABLE cases (
    id          UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    alert_id    UUID         NOT NULL REFERENCES alerts (id),
    status      VARCHAR(20)  NOT NULL DEFAULT 'OPEN',
    outcome     VARCHAR(30),
    assigned_to UUID,
    version     BIGINT       NOT NULL DEFAULT 0,      -- optimistic locking
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    resolved_at TIMESTAMPTZ,
    closed_at   TIMESTAMPTZ,

    CONSTRAINT uq_cases_alert UNIQUE (alert_id),
    CONSTRAINT ck_cases_status CHECK (
        status IN ('OPEN', 'IN_REVIEW', 'ESCALATED', 'RESOLVED', 'CLOSED')),
    CONSTRAINT ck_cases_outcome CHECK (
        outcome IS NULL OR outcome IN
        ('SUSPICIOUS_ACTIVITY', 'FALSE_POSITIVE', 'INCONCLUSIVE', 'OTHER')),
    -- A human outcome is mandatory once a case is resolved or closed
    CONSTRAINT ck_cases_outcome_required CHECK (
        status NOT IN ('RESOLVED', 'CLOSED') OR outcome IS NOT NULL)
);

CREATE INDEX ix_cases_status_created ON cases (status, created_at DESC);
CREATE INDEX ix_cases_assignee       ON cases (assigned_to, status);

-- =====================================================================
-- Assignment history
-- =====================================================================
CREATE TABLE case_assignments (
    id          UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    case_id     UUID         NOT NULL REFERENCES cases (id),
    assignee_id UUID         NOT NULL,
    assigned_by UUID         NOT NULL,
    reason      VARCHAR(500),
    assigned_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX ix_assignments_case ON case_assignments (case_id, assigned_at DESC);

-- =====================================================================
-- Analyst notes (append-only). Body is untrusted text.
-- =====================================================================
CREATE TABLE analyst_notes (
    id         UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    case_id    UUID         NOT NULL REFERENCES cases (id),
    author_id  UUID         NOT NULL,
    body       VARCHAR(2000) NOT NULL,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_notes_body_not_blank CHECK (length(trim(body)) > 0)
);
CREATE INDEX ix_notes_case ON analyst_notes (case_id, created_at);

-- =====================================================================
-- Audit trail (append-only). actor_id is NULL for system actions.
-- =====================================================================
CREATE TABLE audit_events (
    id             UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    case_id        UUID         NOT NULL REFERENCES cases (id),
    actor_id       UUID,
    actor_type     VARCHAR(10)  NOT NULL,
    action         VARCHAR(50)  NOT NULL,
    details        JSONB        NOT NULL DEFAULT '{}'::jsonb,
    correlation_id VARCHAR(64),
    occurred_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_audit_actor_type CHECK (actor_type IN ('USER', 'SYSTEM'))
);
CREATE INDEX ix_audit_case ON audit_events (case_id, occurred_at);

-- Make notes and audit rows tamper-resistant at the database level
CREATE FUNCTION forbid_update_delete() RETURNS trigger AS $$
BEGIN
    RAISE EXCEPTION '% on % is not allowed (append-only table)', TG_OP, TG_TABLE_NAME;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_notes_append_only
    BEFORE UPDATE OR DELETE ON analyst_notes
    FOR EACH ROW EXECUTE FUNCTION forbid_update_delete();

CREATE TRIGGER trg_audit_append_only
    BEFORE UPDATE OR DELETE ON audit_events
    FOR EACH ROW EXECUTE FUNCTION forbid_update_delete();

-- =====================================================================
-- Transactional outbox (same shape as the Risk Service)
-- =====================================================================
CREATE TABLE outbox_events (
    id              UUID         PRIMARY KEY,           -- becomes the event ID
    aggregate_type  VARCHAR(50)  NOT NULL,
    aggregate_id    UUID         NOT NULL,
    partition_key   VARCHAR(100) NOT NULL,
    event_type      VARCHAR(100) NOT NULL,
    topic           VARCHAR(100) NOT NULL,
    schema_version  INTEGER      NOT NULL CHECK (schema_version > 0),
    correlation_id  VARCHAR(64),
    payload         JSONB        NOT NULL,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    published_at    TIMESTAMPTZ,
    attempts        INTEGER      NOT NULL DEFAULT 0,
    claim_token     UUID,
    claimed_until   TIMESTAMPTZ,
    next_attempt_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    last_error      VARCHAR(2000)
);

CREATE INDEX ix_outbox_ready ON outbox_events (next_attempt_at, created_at)
    WHERE published_at IS NULL;