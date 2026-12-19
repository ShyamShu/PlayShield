
-- V5: Create a new immutable ruleset version.
-- Only currently implemented evaluators are active.

INSERT INTO ruleset_versions (
    version_no,
    medium_threshold,
    high_threshold,
    change_reason
)
VALUES (
    2,
    20,
    50,
    'Activate implemented HIGH_VALUE and VELOCITY evaluators'
);

-- Copy the complete rule configuration from version 1.
-- Do not modify the original ruleset.

INSERT INTO rule_versions (
    ruleset_version,
    rule_code,
    active,
    severity,
    points,
    params
)
SELECT
    2,
    rule_code,
    CASE
        WHEN rule_code IN ('HIGH_VALUE', 'VELOCITY')
            THEN TRUE
        ELSE FALSE
    END,
    severity,
    points,
    params
FROM rule_versions
WHERE ruleset_version = 1;
