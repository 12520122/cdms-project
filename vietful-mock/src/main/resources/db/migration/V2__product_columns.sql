ALTER TABLE mock_products
    ADD COLUMN sku text,
    ADD COLUMN partner_sku text,
    ADD COLUMN product_name text,
    ADD COLUMN unit_code text,
    ADD COLUMN unit_name text,
    ADD COLUMN is_active boolean,
    ADD COLUMN categories jsonb,
    ADD COLUMN product_units jsonb,
    ADD COLUMN additional_fields jsonb;

UPDATE mock_products
SET partner_sku = data->>'partnerSKU',
    sku = data->>'sku',
    product_name = data->>'productName',
    unit_code = data->>'unitCode',
    unit_name = data->>'unitName',
    is_active = (data->>'isActive')::boolean,
    categories = data->'categories',
    product_units = data->'productUnits',
    additional_fields = (
        SELECT coalesce(jsonb_object_agg(key, value), '{}'::jsonb)
        FROM jsonb_each(data)
        WHERE value = 'null'::jsonb OR key NOT IN (
            'productId', 'partnerSKU', 'sku', 'productName', 'unitCode',
            'unitName', 'isActive', 'categories', 'productUnits'
        )
    );

ALTER TABLE mock_products
    ALTER COLUMN partner_sku SET NOT NULL,
    ALTER COLUMN additional_fields SET NOT NULL,
    DROP COLUMN data;

CREATE UNIQUE INDEX mock_partner_sku ON mock_products (partner_sku);
CREATE INDEX mock_products_sku ON mock_products (sku);
