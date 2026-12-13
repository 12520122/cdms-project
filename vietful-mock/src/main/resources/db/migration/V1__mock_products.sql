CREATE TABLE IF NOT EXISTS mock_products (
    product_id integer PRIMARY KEY,
    data jsonb NOT NULL
);
CREATE UNIQUE INDEX IF NOT EXISTS mock_partner_sku ON mock_products ((data->>'partnerSKU'));
CREATE SEQUENCE IF NOT EXISTS mock_product_ids START WITH 1002;
