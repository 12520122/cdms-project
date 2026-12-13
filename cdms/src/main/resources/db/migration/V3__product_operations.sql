ALTER TABLE sync_requests
    ADD COLUMN operation text NOT NULL DEFAULT 'UPDATE'
        CHECK (operation IN ('CREATE','UPDATE','ACTIVATE','DEACTIVATE')),
    ALTER COLUMN product_id DROP NOT NULL,
    ADD CONSTRAINT product_required CHECK (operation = 'CREATE' OR product_id IS NOT NULL);
ALTER TABLE sync_requests RENAME COLUMN put_acknowledged TO write_acknowledged;

-- Until a create resolves, the partner SKU is the only known identity.
CREATE UNIQUE INDEX one_pending_partner_sku ON sync_requests ((request_payload->>'partnerSKU'))
    WHERE status IN ('PROCESSING','UNKNOWN_TIMEOUT','MANUAL_REVIEW');
