CREATE TABLE products (
    product_id integer PRIMARY KEY,
    sku text NOT NULL,
    product_data jsonb NOT NULL,
    payload_hash char(64) NOT NULL,
    last_transaction_id text,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE sync_requests (
    request_id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    idempotency_key varchar(255) NOT NULL UNIQUE,
    product_id integer NOT NULL,
    request_payload jsonb NOT NULL,
    request_hash char(64) NOT NULL,
    partner_transaction_id text,
    status text NOT NULL CHECK (status IN ('PROCESSING','COMPLETED','FAILED',
        'UNKNOWN_TIMEOUT','RECONCILED','MANUAL_REVIEW')),
    response_payload jsonb,
    response_code integer,
    error_message text,
    retry_count integer NOT NULL DEFAULT 0,
    next_attempt timestamptz NOT NULL DEFAULT now() + interval '60 seconds',
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now()
);

-- Reserve the product across commits, including the first update before a snapshot exists.
CREATE UNIQUE INDEX one_pending_product ON sync_requests(product_id)
    WHERE status IN ('PROCESSING','UNKNOWN_TIMEOUT','MANUAL_REVIEW');
CREATE INDEX recovery_due ON sync_requests(next_attempt)
    WHERE status IN ('PROCESSING','UNKNOWN_TIMEOUT');
