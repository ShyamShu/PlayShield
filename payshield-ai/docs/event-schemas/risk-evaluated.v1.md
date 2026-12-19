
# Risk Evaluated Event — v1

## 1. Overview

The `RISK_EVALUATED` event is published by the Risk Service after
successfully evaluating a transaction against the configured risk ruleset.

It communicates the risk assessment result to downstream services.

Examples of potential consumers:

- Transaction monitoring dashboard
- Fraud investigation service
- Notification service
- Audit service
- Reporting and analytics service

## 2. Kafka details

| Property | Value |
|---|---|
| Event type | RISK_EVALUATED |
| Topic | risk-evaluated |
| Aggregate type | TRANSACTION |
| Schema version | 1 |
| Serialization | JSON |
| Delivery guarantee | At-least-once |

The Kafka message key should be the customer reference or the
partition key configured by the publisher.

## 3. Event envelope

| Field | Type | Description |
|---|---|---|
| eventId | UUID | Unique event identifier |
| eventType | String | RISK_EVALUATED |
| schemaVersion | Integer | Event contract version |
| aggregateType | String | TRANSACTION |
| aggregateId | UUID | Transaction identifier |
| correlationId | String | Request/event correlation identifier |
| createdAt | Instant | Event creation timestamp |
| payload | Object | Risk evaluation details |

## 4. Payload structure

| Field | Type | Description |
|---|---|---|
| transactionId | UUID | Evaluated transaction |
| sourceEventId | UUID | Original transaction event |
| riskResultId | UUID | Persisted risk result |
| customerRef | String | Customer reference |
| transaction | Object | Transaction snapshot |
| riskScore | Integer | Final risk score, 0–100 |
| riskCategory | String | LOW, MEDIUM or HIGH |
| rulesetVersion | Integer | Ruleset used for evaluation |
| evaluatedAt | Instant | Actual evaluation timestamp |
| triggeredRules | Array | Rules that triggered |
| limitations | JSON array | Evaluation limitations |

## 5. Transaction snapshot

The transaction object contains:

| Field | Type |
|---|---|
| merchantRef | String |
| amount | String |
| currency | String |
| transactionType | String |
| paymentStatus | String |
| channel | String |
| deviceRef | String |
| occurredAt | Instant |

Amount is represented as a string to preserve decimal precision.

## 6. Triggered rule structure

Each triggered rule contains:

| Field | Type | Description |
|---|---|---|
| ruleCode | String | Rule identifier |
| severity | String | Configured severity |
| points | Integer | Points contributed |
| evidence | JSON object | Evidence supporting the trigger |

Example:

```json
{
  "ruleCode": "HIGH_VALUE",
  "severity": "HIGH",
  "points": 35,
  "evidence": {
    "transactionAmount": 150000,
    "configuredThreshold": 100000
  }
}
```

## 7. Example event

```json
{
  "eventId": "a3f1d8c2-1234-4567-8901-123456789012",
  "eventType": "RISK_EVALUATED",
  "schemaVersion": 1,
  "aggregateType": "TRANSACTION",
  "aggregateId": "b3f1d8c2-1234-4567-8901-123456789012",
  "correlationId": "corr-101",
  "createdAt": "2026-12-19T10:00:02Z",
  "payload": {
    "transactionId": "b3f1d8c2-1234-4567-8901-123456789012",
    "sourceEventId": "c3f1d8c2-1234-4567-8901-123456789012",
    "riskResultId": "d3f1d8c2-1234-4567-8901-123456789012",
    "customerRef": "CUST-101",
    "transaction": {
      "merchantRef": "MERCHANT-101",
      "amount": "150000.0000",
      "currency": "INR",
      "transactionType": "PURCHASE",
      "paymentStatus": "AUTHORIZED",
      "channel": "ONLINE",
      "deviceRef": "DEVICE-101",
      "occurredAt": "2026-12-19T10:00:00Z"
    },
    "riskScore": 35,
    "riskCategory": "MEDIUM",
    "rulesetVersion": 2,
    "evaluatedAt": "2026-12-19T10:00:01Z",
    "triggeredRules": [
      {
        "ruleCode": "HIGH_VALUE",
        "severity": "HIGH",
        "points": 35,
        "evidence": {
          "transactionAmount": 150000,
          "configuredThreshold": 100000
        }
      }
    ],
    "limitations": []
  }
}
```

The UUIDs and example evidence above are illustrative.

## 8. Delivery and idempotency

The Risk Service uses the transactional outbox pattern.

The risk result, triggered rules and outgoing event are persisted
within the same database transaction.

The outbox publisher sends the event to Kafka and marks it published
after receiving broker acknowledgement.

Delivery is at-least-once, not exactly-once.

A publisher crash after Kafka acknowledgement but before marking
the outbox event as published may cause the event to be sent again.

Consumers should therefore maintain an inbox or processed-event
table and deduplicate using `eventId`.

## 9. Timestamp semantics

- `occurredAt`: When the original transaction occurred.
- `evaluatedAt`: When the Risk Service evaluated the transaction.
- `createdAt`: When the risk event envelope was created.

These timestamps have different meanings and should not be treated
as interchangeable.

## 10. Contract evolution

The event schema version identifies the payload contract.

Consumers should tolerate unknown optional fields where possible.

Breaking changes should be introduced through a new schema version
and coordinated with downstream consumers.

The event contract must remain consistent with the actual Java DTO
and serialized JSON produced by the Risk Service.
