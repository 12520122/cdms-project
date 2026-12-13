CREATE TABLE webhook_subscribers (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    endpoint varchar(1024) NOT NULL UNIQUE
);

CREATE TABLE webhook_deliveries (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    endpoint varchar(1024) NOT NULL REFERENCES webhook_subscribers(endpoint),
    payload jsonb NOT NULL,
    attempts integer NOT NULL DEFAULT 0,
    next_attempt timestamptz NOT NULL,
    delivered boolean NOT NULL DEFAULT false
);
CREATE INDEX webhook_due ON webhook_deliveries (next_attempt, id) WHERE NOT delivered;
