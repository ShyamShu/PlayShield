# PayShield AI

**A microservices-based payment risk assessment and monitoring platform.**

PayShield AI is a portfolio project that simulates how existing payment transaction records can be assessed for potential risk, classified, and made available for analyst investigation.

The platform uses deterministic Java-based rules to evaluate transactions, calculate risk scores, preserve rule evidence, and publish risk assessment results asynchronously.

Generative AI is planned as an assistant for explaining and summarizing recorded information. It will not determine risk scores, declare fraud, or make investigation decisions.

> **Project status:** Identity Service, Transaction Service, and Risk Service foundations are implemented. Transaction ingestion, idempotent submission, transactional outbox publishing, Kafka event consumption, consumer deduplication, deterministic risk evaluation, risk-result persistence, risk-result APIs, and risk-result outbox publishing have been implemented. Investigation Service, API Gateway, frontend, and AI assistance remain planned.
>
> PayShield is a simulated portfolio project using synthetic data. It is not a certified payment, banking, or fraud-detection system.

---

## Contents

- [Project goals](#project-goals)
- [Current implementation](#current-implementation)
- [Architecture](#architecture)
- [Technology stack](#technology-stack)
- [Service responsibilities](#service-responsibilities)
- [Security design](#security-design)
- [Transaction ingestion workflow](#transaction-ingestion-workflow)
- [Risk evaluation workflow](#risk-evaluation-workflow)
- [Event contracts](#event-contracts)
- [Local infrastructure](#local-infrastructure)
- [Getting started](#getting-started)
- [Risk Service APIs](#risk-service-apis)
- [Reliability and delivery semantics](#reliability-and-delivery-semantics)
- [Project roadmap](#project-roadmap)
- [Design principles](#design-principles)

## Project goals

- Assess submitted transaction records and classify their risk as **LOW**, **MEDIUM**, or **HIGH**.
- Keep each microservice responsible for its own business logic and database.
- Use asynchronous Kafka events for transaction-to-risk processing.
- Implement configurable deterministic fraud-risk rules without relying on machine learning.
- Preserve risk evidence and evaluation history.
- Provide role-based access for administrators, analysts, and auditors.
- Eventually provide investigation workflows and AI-assisted explanations.

**Domain boundary:** PayShield is a transaction risk monitoring and assessment platform. It receives records of transactions already processed by an external payment system. It does not initiate, authorize, decline, settle, transfer, or execute payments.

`paymentStatus` describes the status in the submitted external transaction record. A PayShield risk category is a separate assessment.

## Current implementation

### Identity Service

- Spring Security-based authentication and authorization foundation.
- RSA/RS256 access-token signing.
- Resource services verify JWTs using the corresponding public-key/JWKS configuration.
- Role-based authorization foundation for `ADMIN`, `ANALYST`, and `AUDITOR`.
- Opaque refresh-token design.
- SHA-256 refresh-token hash storage.
- Refresh-token rotation and revocation.

### Transaction Service

- REST API to submit transactions, retrieve transactions by ID, and retrieve paginated/filterable transaction results.
- Validation for transaction fields, transaction types, payment statuses, channels, currency, and positive monetary amounts.
- Authenticated administrator identity extracted from the JWT.
- Idempotent transaction submission using the `Idempotency-Key` header.
- Request hashing and database uniqueness constraints.
- Repeated requests with the same key and payload return the existing transaction.
- Reuse of the same key with a different payload returns a conflict.
- PostgreSQL persistence with database constraints and indexes.
- Transaction and outbox records persisted atomically.
- Correlation ID support through `X-Correlation-ID`.

### Transactional Outbox and Kafka publisher

- PostgreSQL transactional outbox.
- Scheduled publisher for unpublished events.
- Concurrent event claiming using `FOR UPDATE SKIP LOCKED`.
- Claim tokens and lease expiry.
- Kafka acknowledgement awaited before marking events published.
- Retry scheduling with exponential backoff and jitter.
- Customer-based Kafka partition key.
- Correlation ID propagated into outgoing events.

### Risk Service

- Kafka consumer for `transaction-submitted`.
- Strongly typed event deserialization and validation.
- Schema-version and event-envelope validation.
- Consumer deduplication using the event ID and `processed_events`.
- Transaction history persisted in the Risk Service database.
- Correlation ID persisted in transaction history and risk results.
- Deterministic, database-configured rule evaluation.
- Versioned rulesets and rule definitions.
- Configurable risk thresholds, rule severity, points, and parameters.
- Risk score capped at 100.
- LOW, MEDIUM, and HIGH risk categorization.
- Triggered-rule evidence persisted as JSONB.
- Risk result persistence with transaction and source-event uniqueness constraints.
- Risk-result outbox event creation in the same database transaction as risk evaluation.
- Outbox claiming, lease recovery, publication acknowledgement, and retry handling.
- Kafka publication of `risk-evaluated` events.
- REST APIs for detailed risk results, filtered search, and dashboard statistics.

#### Implemented risk rules

| Rule | Purpose | Current status |
|---|---|---|
| HIGH_VALUE | Detect transactions above a configured amount threshold | Active |
| VELOCITY | Detect excessive transaction frequency within a time window | Active |
| REPEATED_IDENTICAL | Detect repeated transactions with identical amounts | Configured, inactive |
| AMOUNT_ANOMALY | Compare transaction amounts against customer history | Configured, inactive |
| FAILED_ATTEMPTS | Detect repeated failed or declined transactions | Configured, inactive |
| MULTI_SIGNAL | Add risk points when multiple rules trigger | Configured, inactive |

The active rules depend on the latest database ruleset version. Rules can be configured through versioned database records without hardcoding their thresholds in the scoring service.

## Architecture

### Implemented architecture

```text
                 Admin / External Transaction Source
                              |
                         HTTPS / JWT
                              |
                              v
                     Transaction Service
                            :8082
                              |
                 +------------+------------+
                 |                         |
                 v                         v
          transactions table         outbox_events
                 |                         |
                 +------ PostgreSQL -------+
                              |
                              v
                       Outbox Publisher
                              |
                              v
                 Kafka: transaction-submitted
                              |
                              v
                     Risk Service :8083
                              |
                    Transaction Consumer
                              |
                    Event Deduplication
                              |
                    Transaction History
                              |
                    Deterministic Rules
                              |
                      Risk Scoring
                              |
                +-------------+-------------+
                |                           |
                v                           v
           risk_results              triggered_rules
                |
                v
          outbox_events
                |
                v
          Risk Outbox Publisher
                |
                v
          Kafka: risk-evaluated
```

### Target architecture

The following components are planned:

```text
                     React Frontend
                           |
                       HTTPS / JWT
                           |
                       API Gateway
                           |
            +--------------+--------------+
            |              |              |
            v              v              v
       Identity       Transaction       Risk
        Service         Service        Service
                           |              |
                           +---- Kafka ---+
                                  |
                                  v
                         Investigation Service
                                  |
                           AI Assistance
                                  |
                             LLM Provider
```

The target architecture does not imply that every component has been implemented.

### Communication patterns

- **Synchronous REST:** Transaction submission, transaction queries, risk-result queries, and dashboard statistics.
- **Asynchronous Kafka:** Transaction submission events and risk evaluation events.
- **Database per service:** Each microservice owns its database and business data.
- **Transactional outbox:** Database changes and outgoing events are committed atomically.

## Technology stack

| Area | Technology |
|---|---|
| Backend | Java, Spring Boot |
| Security | Spring Security, JWT, RSA/RS256 |
| Persistence | Spring Data JPA, Hibernate |
| Database | PostgreSQL |
| Database migrations | Flyway |
| Messaging | Apache Kafka |
| Event reliability | Transactional Outbox, retries, claim leases |
| Containerization | Docker, Docker Compose |
| Validation | Jakarta Bean Validation |
| Monitoring foundation | Spring Boot Actuator, Micrometer |
| Metrics | Prometheus registry |
| Frontend | React — planned |
| AI assistance | Generative AI / LLM — planned |

Exact framework and dependency versions are maintained in individual service build files.

## Service responsibilities

| Service | Responsibility | Status |
|---|---|---|
| Identity Service | Authentication, JWT issuance, refresh-token lifecycle and roles | Implemented foundation |
| Transaction Service | Transaction submission, validation, persistence and idempotency | Implemented |
| Transaction Outbox Publisher | Reliable transaction event publication | Implemented |
| Risk Service | Event consumption, deduplication, rules and scoring | Implemented |
| Risk Outbox Publisher | Reliable risk-result event publication | Implemented |
| Investigation Service | Alerts, cases, investigation outcomes and audit history | Planned |
| API Gateway | Central routing and gateway-level controls | Planned |
| React Frontend | Dashboard and analyst workspace | Planned |
| AI Module | Evidence explanations and investigation summaries | Planned |

## Security design

### Asymmetric JWT signing and verification

The Identity Service uses RSA with RS256 to sign access tokens.

- The private key is held by the Identity Service.
- Resource services validate tokens using the corresponding public key/JWKS configuration.
- Services validate token signatures and relevant claims before authorizing access.

RS256 is a digital-signature mechanism. It does not encrypt the JWT payload.

### Roles

The authorization model defines:

- **ADMIN:** User administration, transaction submission, and administrative capabilities.
- **ANALYST:** Risk review and future investigation workflows.
- **AUDITOR:** Read-oriented access to relevant records and audit history.

Exact endpoint permissions are controlled by the respective service security configurations.

### Refresh tokens

The Identity Service uses opaque refresh tokens and stores SHA-256 hashes rather than raw token values. Token rotation and revocation are supported.

## Transaction ingestion workflow

1. An authenticated administrator submits an external transaction record.
2. The Transaction Service validates the request.
3. The service extracts administrator identity from the JWT.
4. The idempotency key and request hash are checked.
5. The transaction and its `TRANSACTION_SUBMITTED` outbox event are saved in one database transaction.
6. The scheduled publisher claims eligible outbox events.
7. The publisher sends the event to Kafka using `customerRef` as the message key.
8. After Kafka acknowledgement, the publisher marks the outbox event as published.
9. Failed publication attempts are recorded and rescheduled.

## Risk evaluation workflow

1. The Risk Service consumes a `transaction-submitted` event.
2. The event envelope and payload are validated.
3. The consumer attempts to insert the event ID into `processed_events`.
4. Duplicate events are ignored.
5. Transaction information is stored in `transaction_history`.
6. The latest configured ruleset is loaded.
7. Active rules are evaluated against the transaction and available history.
8. Triggered rule evidence is recorded.
9. Risk points are aggregated and capped at 100.
10. The risk category is determined using the configured ruleset thresholds.
11. The risk result and triggered rules are persisted.
12. A `RISK_EVALUATED` event is added to the Risk Service outbox.
13. The Risk Outbox Publisher publishes the event to Kafka.

Risk scores are deterministic rule-based assessments for this simulation. They are not statistical probabilities that fraud has occurred.

### Known ordering limitation

Transaction events are keyed by `customerRef`, allowing Kafka to route events for the same customer to the same partition.

However, events may be published or delivered in an order different from their business `occurredAt` timestamps. The current velocity evaluation uses transaction history available at processing time and considers the event timestamps in its query.

Consequently, out-of-order arrivals can affect intermediate risk results. This is a known limitation of the current implementation. A future design may introduce event-time windows, late-event handling, or controlled re-evaluation.

## Event contracts

### Transaction submitted

Kafka topic:

```text
transaction-submitted
```

Envelope structure:

```json
{
  "eventId": "unique-event-uuid",
  "eventType": "TRANSACTION_SUBMITTED",
  "schemaVersion": 1,
  "aggregateType": "TRANSACTION",
  "aggregateId": "transaction-uuid",
  "correlationId": "request-correlation-id",
  "createdAt": "2026-12-22T10:12:57Z",
  "payload": {
    "transactionId": "transaction-uuid",
    "customerRef": "CUS-1001",
    "merchantRef": "MER-2001",
    "amount": "1500.50",
    "currency": "INR",
    "transactionType": "PURCHASE",
    "paymentStatus": "AUTHORIZED",
    "channel": "ONLINE",
    "deviceRef": "DEV-1001",
    "description": "Online shopping purchase",
    "occurredAt": "2026-12-22T08:30:00Z"
  }
}
```

### Risk evaluated

Kafka topic:

```text
risk-evaluated
```

The event contains:

- Event ID and schema version.
- Transaction aggregate ID.
- Correlation ID.
- Risk result ID and source event ID.
- Customer reference.
- Transaction snapshot.
- Risk score and category.
- Ruleset version.
- Evaluation timestamp.
- Triggered rule information and evidence.
- Evaluation limitations.

Refer to the event schema documents for the exact contract definitions.

## Local infrastructure

The root `docker-compose.yml` provisions:

- PostgreSQL 17 Alpine.
- Apache Kafka 4.3.1.
- Persistent Docker volumes.
- PostgreSQL initialization scripts.
- Service health checks.

The Compose file provisions infrastructure dependencies. Spring Boot applications are started separately.

### Connection addresses

| Client location | PostgreSQL | Kafka |
|---|---|---|
| Application running on host | `localhost:5433` | `localhost:9093` |
| Application inside Compose | `postgres:5432` | `kafka:19092` |
| Kafka CLI inside container | — | `localhost:19092` |

The Transaction Service publishes to `transaction-submitted`, and the Risk Service publishes to `risk-evaluated`.

## Getting started

### Prerequisites

- Docker Desktop or Docker Engine with Docker Compose.
- Git.
- Java and Maven, or Maven Wrapper.
- Local development configuration and required service credentials.

### 1. Clone the repository

```bash
git clone https://github.com/ShyamShu/PlayShield.git
cd PlayShield/payshield-ai
```

### 2. Configure environment variables

Create a local `.env` file beside `docker-compose.yml` and provide the values required by your Compose configuration.

Use your own local development credentials. Never commit passwords, private keys, access tokens, or other secrets.

### 3. Start PostgreSQL and Kafka

```bash
docker compose up -d
```

Check container status:

```bash
docker compose ps
```

View logs:

```bash
docker compose logs -f postgres kafka
```

### 4. Run application services

Run each Spring Boot service from its own directory using its Maven Wrapper.

For example:

```powershell
.\mvnw.cmd spring-boot:run
```

Configure each service's database, JWT, and Kafka properties according to its local configuration.

### 5. Test the APIs

Use a valid access token from the Identity Service.

Example transaction submission:

```http
POST http://localhost:8082/api/v1/transactions
Authorization: Bearer <access-token>
Content-Type: application/json
Idempotency-Key: txn-local-001
X-Correlation-ID: payshield-local-001
```

Inspect transaction events:

```bash
docker exec -it payshield-kafka \
  /opt/kafka/bin/kafka-console-consumer.sh \
  --bootstrap-server localhost:19092 \
  --topic transaction-submitted \
  --from-beginning
```

Inspect risk evaluation events:

```bash
docker exec -it payshield-kafka \
  /opt/kafka/bin/kafka-console-consumer.sh \
  --bootstrap-server localhost:19092 \
  --topic risk-evaluated \
  --from-beginning
```

## Risk Service APIs

The Risk Service currently exposes the following APIs:

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/api/v1/risk-results/{transactionId}` | Retrieve detailed risk assessment |
| GET | `/api/v1/risk-results` | Search risk results with filters and pagination |
| GET | `/api/v1/risk-results/dashboard` | Retrieve aggregated risk statistics |

### Risk-result search

Supported filters include:

- `category`
- `customerRef`
- `minScore`
- `maxScore`
- `from`
- `to`
- `page`
- `size`
- `sortBy`
- `direction`

Example:

```http
GET /api/v1/risk-results?category=HIGH&page=0&size=20
```

### Dashboard statistics

The dashboard endpoint returns:

- Total transactions evaluated.
- HIGH-risk transaction count.
- MEDIUM-risk transaction count.
- LOW-risk transaction count.
- Average risk score.
- HIGH-risk percentage.

Example:

```http
GET /api/v1/risk-results/dashboard
```

Optional ISO-8601 `from` and `to` timestamps can be supplied for a date-range summary.

All endpoints are protected by JWT authentication according to the current Risk Service security configuration.

## Reliability and delivery semantics

Both services use transactional outbox patterns.

Delivery is at-least-once, not end-to-end exactly-once.

A publisher can fail after Kafka acknowledges a message but before PostgreSQL records the published state. The message may therefore be published again.

The Risk Service deduplicates incoming transaction events using their event IDs and database-backed processing records.

Kafka producer idempotence does not replace application-level consumer deduplication.

### Known operational considerations

- Per-customer ordering across multiple concurrent outbox publisher instances is not guaranteed.
- Out-of-order event arrival can affect time-based risk evaluations.
- Automated integration, concurrency, and rule-boundary tests remain part of the next testing milestone.
- Deployment and production operational hardening remain future work.

## Project roadmap

### Completed

- [x] Repository and local PostgreSQL/Kafka infrastructure.
- [x] Identity Service authentication foundation.
- [x] RSA-based JWT signing and verification.
- [x] Role-based authorization foundation.
- [x] Transaction Service API and persistence.
- [x] Transaction validation, filtering, and pagination.
- [x] Idempotent transaction submission.
- [x] Transactional outbox persistence.
- [x] Kafka outbox publisher.
- [x] Concurrent outbox claiming with `FOR UPDATE SKIP LOCKED`.
- [x] Claim tokens, leases, and retry backoff.
- [x] Typed transaction event contract.
- [x] Correlation ID propagation through transaction and risk processing.
- [x] Risk Service Kafka consumer.
- [x] Consumer deduplication and database-backed event processing.
- [x] Transaction history persistence.
- [x] Versioned deterministic rule configuration.
- [x] HIGH_VALUE and VELOCITY rule evaluators.
- [x] Risk scoring and categorization.
- [x] Triggered-rule evidence persistence.
- [x] Risk-result persistence.
- [x] Risk-result REST API.
- [x] Filtered and paginated risk-result search.
- [x] Risk dashboard summary API.
- [x] Risk Service transactional outbox.
- [x] Risk evaluated Kafka event publishing.
- [x] Outbox retry and lease-recovery implementation.

### Remaining

- [ ] Complete rule evaluator implementation and activation.
- [ ] Investigation Service, alerts, cases, and audit trail.
- [ ] API Gateway.
- [ ] React dashboard.
- [ ] AI assistance for recorded evidence and investigations.
- [ ] Operational monitoring and production hardening.
- [ ] Complete architecture, role-matrix, and event-schema documentation.

## Design principles

- **Clear service ownership:** Each microservice owns its business logic and database.
- **Defense in depth:** Security checks occur at service boundaries.
- **Reliable event publishing:** Transaction and outbox records are committed atomically.
- **Idempotency:** API retries and duplicate Kafka events are handled explicitly.
- **Traceability:** Correlation IDs connect processing across services.
- **Evidence preservation:** Risk results retain the rules and evidence behind their scores.
- **Customer event partitioning:** Kafka uses customer references as message keys.
- **Human accountability:** Analysts remain responsible for investigation decisions.
- **Incremental delivery:** Implemented capabilities are distinguished from planned capabilities.

---

## Repository

GitHub: https://github.com/ShyamShu/PlayShield/tree/devlop/payshield-ai

**PayShield AI is a learning and portfolio project focused on backend engineering, microservices, event-driven architecture, and distributed-systems reliability in a simulated payment risk monitoring use case.**
