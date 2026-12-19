# RiskEvaluated v1 Event Contract

## Purpose

`RISK_EVALUATED` communicates the Risk Service's completed decision for one submitted transaction. Downstream services consume this event without querying the Risk Service database.

## Delivery semantics

- The event is written to the Risk Service outbox in the same database transaction as the risk result and triggered-rule rows.
- The outbox publisher delivers the event to Kafka with at-least-once semantics.
- Consumers must deduplicate using the envelope `eventId`.
- `eventId` is also the outbox row ID.
- One event is emitted for every successfully evaluated transaction, including a LOW-risk result with no triggered rules.

## Envelope

| Field | Type | Meaning |
|---|---|---|
| eventId | UUID | Unique event and outbox identifier. |
| eventType | string | Always `RISK_EVALUATED` for this contract. |
| schemaVersion | integer | Contract version; currently `1`. |
| aggregateType | string | Always `TRANSACTION`. |
| aggregateId | UUID | Transaction identifier. |
| correlationId | string or null | End-to-end request/event correlation identifier. |
| createdAt | ISO-8601 instant | Time the event envelope was created. |
| payload | object | Risk decision and transaction snapshot. |

## Payload

| Field | Type | Meaning |
|---|---|---|
| transactionId | UUID | Transaction identifier; equals aggregateId. |
| sourceEventId | UUID | ID of the submitted transaction event consumed by Risk Service. |
| riskResultId | UUID | Persisted risk-result identifier. |
| customerRef | string | Customer reference from the transaction projection. |
| transaction | object | Snapshot of the transaction used for evaluation. |
| riskScore | integer | Final score, from 0 through 100. |
| riskCategory | string | `LOW`, `MEDIUM`, or `HIGH`. |
| rulesetVersion | integer | Immutable ruleset version used for the decision. |
| evaluatedAt | ISO-8601 instant | Persisted evaluation timestamp from the risk result. |
| triggeredRules | array | Rules that fired; empty when none fired. |
| limitations | JSON value | Evaluation limitations persisted with the risk result; currently an empty array unless populated by scoring. |

### Transaction snapshot

| Field | Type | Meaning |
|---|---|---|
| merchantRef | string | Merchant reference. |
| amount | string | Decimal amount represented as text to preserve precision. |
| currency | string | Three-letter uppercase currency code. |
| transactionType | string | Transaction type. |
| paymentStatus | string | Transaction payment status. |
| channel | string | Payment channel. |
| deviceRef | string or null | Device reference, when available. |
| occurredAt | ISO-8601 instant | Business occurrence time of the transaction. |

### Triggered rule

| Field | Type | Meaning |
|---|---|---|
| ruleCode | string | Stable rule identifier, e.g. `HIGH_VALUE`. |
| severity | string | Rule severity: `LOW`, `MEDIUM`, or `HIGH`. |
| points | integer | Points contributed by this rule. |
| evidence | JSON value | Rule-specific evidence captured during evaluation. |

## Example

```json
{
  "eventId": "a9d86e18-3a50-4f3d-8c61-6c2cbfda6e4c",
  "eventType": "RISK_EVALUATED",
  "schemaVersion": 1,
  "aggregateType": "TRANSACTION",
  "aggregateId": "11111111-1111-4111-8111-111111111111",
  "correlationId": "corr-20261219-001",
  "createdAt": "2026-12-19T10:00:01Z",
  "payload": {
    "transactionId": "11111111-1111-4111-8111-111111111111",
    "sourceEventId": "22222222-2222-4222-8222-222222222222",
    "riskResultId": "33333333-3333-4333-8333-333333333333",
    "customerRef": "CUST-1001",
    "transaction": {
      "merchantRef": "MERCHANT-101",
      "amount": "150000.00",
      "currency": "INR",
      "transactionType": "PURCHASE",
      "paymentStatus": "AUTHORIZED",
      "channel": "ONLINE",
      "deviceRef": "DEVICE-101",
      "occurredAt": "2026-12-19T09:59:00Z"
    },
    "riskScore": 35,
    "riskCategory": "MEDIUM",
    "rulesetVersion": 2,
    "evaluatedAt": "2026-12-19T10:00:00Z",
    "triggeredRules": [
      {
        "ruleCode": "HIGH_VALUE",
        "severity": "HIGH",
        "points": 35,
        "evidence": {
          "transactionAmount": "150000.00",
          "threshold": "100000",
          "currency": "INR"
        }
      }
    ],
    "limitations": []
  }
}
```

## Compatibility rules

- Do not change the meaning or type of an existing v1 field.
- Additive optional fields may be introduced only if all consumers tolerate unknown fields.
- A breaking change requires a new schema version and an explicit consumer migration.
- `triggeredRules` must be present and may be an empty array.
- `limitations` must be present; use an empty array when no limitations are recorded.
- Evidence is rule-specific JSON and must not be interpreted using a fixed schema by generic consumers.
