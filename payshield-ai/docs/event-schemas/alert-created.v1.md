
# AlertCreated Event — v1

## Purpose

Published by Investigation Service when a qualifying risk evaluation creates an alert and an unassigned investigation case.

## Topic

`alert-created`

## Event type

`ALERT_CREATED`

## Schema version

`1`

## Envelope

```json
{
  "eventId": "uuid",
  "eventType": "ALERT_CREATED",
  "schemaVersion": 1,
  "aggregateType": "ALERT",
  "aggregateId": "uuid",
  "correlationId": "string-or-null",
  "createdAt": "2026-11-22T10:00:00Z",
  "payload": {
    "alertId": "uuid",
    "caseId": "uuid",
    "transactionId": "uuid",
    "customerRef": "CUS-1002",
    "riskScore": 55,
    "riskCategory": "HIGH",
    "rulesetVersion": 2,
    "triggeredRuleCodes": ["HIGH_VALUE"],
    "caseStatus": "OPEN"
  }
}
```

## Payload fields

| Field | Type | Description |
|---|---|---|
| alertId | UUID | Created alert ID |
| caseId | UUID | Created investigation case ID |
| transactionId | UUID | Original transaction ID |
| customerRef | String | Customer reference |
| riskScore | Integer | Original risk score |
| riskCategory | String | LOW, MEDIUM or HIGH |
| rulesetVersion | Integer | Risk ruleset version |
| triggeredRuleCodes | Array of strings | Triggered rule codes only |
| caseStatus | String | Initial case status, OPEN |

## Guarantees

- `eventId` equals the outbox row ID.
- `aggregateId` equals `alertId`.
- `correlationId` is copied from the incoming RiskEvaluated event.
- The event contains no transaction snapshot, rule evidence or limitations.
- The event is published only by the outbox publisher.
- One event is created for each successfully created alert and case.
