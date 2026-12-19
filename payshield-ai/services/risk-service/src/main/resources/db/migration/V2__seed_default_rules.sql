INSERT INTO ruleset_versions (version_no, medium_threshold, high_threshold, change_reason)
VALUES (1, 20, 50, 'Initial default ruleset');

INSERT INTO rule_definitions (code, name, description) VALUES
 ('HIGH_VALUE', 'High-value transaction',
  'Fires when the transaction amount is at or above the configured threshold in the configured currency.'),
 ('VELOCITY', 'Excessive transaction frequency',
  'Fires when the customer has at least the configured number of transactions within the rolling window, counting this one.'),
 ('REPEATED_IDENTICAL', 'Repeated identical payments',
  'Fires when the same customer pays the same merchant the same amount at least the configured number of times within the window, counting this one.'),
 ('AMOUNT_ANOMALY', 'Unusual amount versus customer baseline',
  'Fires when the amount exceeds a multiple of the customer''s average over the lookback period. Does not fire when history is below the minimum size.'),
 ('FAILED_ATTEMPTS', 'Excessive failed payment attempts',
  'Fires when the customer has at least the configured number of declined or failed payments within the window, counting this one.'),
 ('MULTI_SIGNAL', 'Multiple suspicious signals',
  'Adds bonus points when at least the configured number of distinct other rules fire for the same transaction.');

INSERT INTO rule_versions (ruleset_version, rule_code, active, severity, points, params) VALUES
 (1, 'HIGH_VALUE',         TRUE, 'HIGH',   35, '{"currency":"INR","threshold":100000}'),
 (1, 'VELOCITY',           TRUE, 'MEDIUM', 20, '{"windowMinutes":10,"minCount":5}'),
 (1, 'REPEATED_IDENTICAL', TRUE, 'MEDIUM', 25, '{"windowMinutes":15,"minCount":2}'),
 (1, 'AMOUNT_ANOMALY',     TRUE, 'MEDIUM', 20, '{"lookbackDays":30,"minHistory":5,"multiplier":5}'),
 (1, 'FAILED_ATTEMPTS',    TRUE, 'MEDIUM', 25, '{"windowMinutes":30,"minCount":3}'),
 (1, 'MULTI_SIGNAL',       TRUE, 'HIGH',   15, '{"minDistinctRules":2}');