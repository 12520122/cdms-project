-- This revision belongs to the local snapshot, not the remote product.
ALTER TABLE products ADD COLUMN revision bigint NOT NULL DEFAULT 0;

CREATE TABLE vietful_webhooks (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    event_id uuid NOT NULL UNIQUE,
    event_type text NOT NULL CHECK (event_type IN ('CREATE', 'UPDATE', 'DEACTIVATE')),
    product_id integer NOT NULL,
    partner_sku text NOT NULL,
    product jsonb NOT NULL,
    attempts integer NOT NULL DEFAULT 0,
    next_attempt timestamptz NOT NULL DEFAULT now(),
    received_at timestamptz NOT NULL DEFAULT now(),
    processed_at timestamptz
);
CREATE INDEX vietful_webhooks_due ON vietful_webhooks (next_attempt, id)
    WHERE processed_at IS NULL;
