ALTER TABLE products
    ADD COLUMN partner_sku text,
    ADD COLUMN product_name text,
    ADD COLUMN unit_code text,
    ADD COLUMN unit_name text,
    ADD COLUMN is_active boolean,
    ADD COLUMN categories jsonb,
    ADD COLUMN product_units jsonb,
    ADD COLUMN additional_fields jsonb;

UPDATE products
SET partner_sku = product_data->>'partnerSKU',
    product_name = product_data->>'productName',
    unit_code = product_data->>'unitCode',
    unit_name = product_data->>'unitName',
    is_active = (product_data->>'isActive')::boolean,
    categories = product_data->'categories',
    product_units = product_data->'productUnits',
    additional_fields = (
        SELECT coalesce(jsonb_object_agg(key, value), '{}'::jsonb)
        FROM jsonb_each(product_data)
        WHERE value = 'null'::jsonb OR key NOT IN (
            'productId', 'partnerSKU', 'sku', 'productName', 'unitCode',
            'unitName', 'isActive', 'categories', 'productUnits'
        )
    );

ALTER TABLE products
    ALTER COLUMN partner_sku SET NOT NULL,
    ALTER COLUMN additional_fields SET NOT NULL,
    DROP COLUMN product_data;

CREATE INDEX products_partner_sku ON products (partner_sku);
CREATE INDEX products_sku ON products (sku);
