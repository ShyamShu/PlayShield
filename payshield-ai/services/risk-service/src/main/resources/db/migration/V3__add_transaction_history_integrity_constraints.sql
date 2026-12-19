-- Keep Risk Service's accepted transaction values
-- aligned with Transaction Service.

ALTER TABLE transaction_history
ADD CONSTRAINT ck_history_transaction_type
CHECK (
    transaction_type IN (
        'PURCHASE',
        'REFUND',
        'TRANSFER',
        'WITHDRAWAL'
    )
);

ALTER TABLE transaction_history
ADD CONSTRAINT ck_history_payment_status
CHECK (
    payment_status IN (
        'AUTHORIZED',
        'DECLINED',
        'FAILED'
    )
);

ALTER TABLE transaction_history
ADD CONSTRAINT ck_history_channel
CHECK (
    channel IN (
        'ONLINE',
        'MOBILE',
        'CARD_PRESENT',
        'ATM'
    )
);

ALTER TABLE transaction_history
ADD CONSTRAINT ck_history_currency
CHECK (
    currency ~ '^[A-Z]{3}$'
);

ALTER TABLE transaction_history
ADD CONSTRAINT ck_history_customer_ref
CHECK (
    length(trim(customer_ref)) > 0
);

ALTER TABLE transaction_history
ADD CONSTRAINT ck_history_merchant_ref
CHECK (
    length(trim(merchant_ref)) > 0
);

-- One submitted event should create one history record.
ALTER TABLE transaction_history
ADD CONSTRAINT uq_history_event_id
UNIQUE (event_id);

-- Every history record must reference an event
-- that has been recorded in the inbox.
ALTER TABLE transaction_history
ADD CONSTRAINT fk_history_processed_event
FOREIGN KEY (event_id)
REFERENCES processed_events(event_id);


ALTER TABLE transaction_history
ADD COLUMN correlation_id VARCHAR(64);