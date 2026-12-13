# CDMS — Change Data Management Service

CDMS imports product changes from Excel and receives notifications from Vietful Mock. Vietful owns the product data. CDMS keeps the latest **verified** snapshot in PostgreSQL. A reviewer can demonstrate the main guarantee by uploading 50 products twice, then changing one directly in Vietful. The second upload should replay the original results. Only the changed product should get a new local revision.


## System Specification

[![CDMS receives Excel uploads and Vietful callbacks, reads local snapshots directly and verifies fresh data with Vietful](docs/architecture/prototype-flow.png)](docs/architecture/prototype-flow.png)

- **Local reads.** When the last saved state is sufficient, CDMS reads the snapshot from `products` without calling Vietful. For example, the webhook handler reads the local revision before verification. These reads are internal. CDMS exposes no public product GET endpoint.
- **Excel import.** A REST client uploads a workbook. CDMS creates or updates each product in Vietful Mock, then reads it back to verify the result.
- **Webhook.** The callback client is part of Vietful Mock. It sends CREATE, UPDATE and DEACTIVATE events. CDMS reads the current product from Vietful so a delayed event cannot overwrite a newer snapshot with its old payload.
- **Recovery and storage.** Scheduled workers retry unresolved reads. CDMS records requests and notifications separately, and writes a product snapshot only when the verified state is new or has changed.

| Service | UI and contract | Responsibilities |
|---|---|---|
| CDMS | [Swagger UI](http://localhost:8080/swagger-ui/index.html) · [OpenAPI](http://localhost:8080/v3/api-docs) | Exposes Excel import in Swagger. Receives the internal callback separately. |
| Vietful Mock | [Swagger UI](http://localhost:8081/swagger-ui/index.html) · [OpenAPI](http://localhost:8081/v3/api-docs) | Supports listing, lookup, creation, update, activation, deactivation and webhook registration. |

**CDMS Swagger UI**

[![CDMS Swagger UI showing the Excel import endpoint](docs/swagger/cdms.png)](docs/swagger/cdms.png)

**Vietful Mock Swagger UI**

[![Vietful Inventory Mock Swagger UI showing Health, Product and WebhookSubscribers](docs/swagger/vietful-mock.png)](docs/swagger/vietful-mock.png)

## Database schemas

CDMS and Vietful Mock each own a PostgreSQL database. They exchange data over HTTP. Each database has its own `flyway_schema_history` table to track applied migrations.

The diagrams show the physical tables and columns. **PK** marks a primary key and **FK** marks a foreign key. The labels `timestamp` and `timestamptz` denote timestamps without and with a time zone, respectively.

### CDMS

[![CDMS schema showing products, sync_requests, vietful_webhooks and flyway_schema_history](docs/schema/cdms.svg)](docs/schema/cdms.svg)

The application matches requests and events to products using `product_id` and `partner_sku`. There are no foreign keys between these tables. A create request can exist before Vietful assigns a product ID, and a webhook can arrive before CDMS stores its first snapshot.

### Vietful Mock

[![Vietful Mock schema showing the endpoint foreign key between webhook_deliveries and webhook_subscribers, plus mock_products and flyway_schema_history](docs/schema/vietful-mock.svg)](docs/schema/vietful-mock.svg)

One subscriber can have many deliveries. The foreign key links `webhook_deliveries.endpoint` to the unique `webhook_subscribers.endpoint`. Each delivery stores its own JSON payload so a later change to `mock_products` does not alter a queued notification.

### Data model and consistency boundary

| Database | Table | What it proves |
|---|---|---|
| CDMS | `products` | Latest verified snapshot, local revision, payload hash and trace ID |
| CDMS | `sync_requests` | Import intent, current outcome, stored response and retry metadata per row key |
| CDMS | `vietful_webhooks` | Received event payload and processing state per event ID |
| Mock | `mock_products` | Current source product, with a unique partner SKU |
| Mock | `webhook_subscribers`, `webhook_deliveries` | Registered endpoints and durable delivery attempts |

Both services store searchable fields in columns and nested arrays in JSONB. `additional_fields` preserves extensions and explicit nulls. See the [CDMS migrations](cdms/src/main/resources/db/migration) and [mock migrations](vietful-mock/src/main/resources/db/migration). Back up existing databases before upgrading. The column migrations remove the old full-document columns.

[ProductSnapshotService](cdms/src/main/java/dev/hank/cdms/core/usecase/ProductSnapshotService.java) compares the SHA-256 hash of the PostgreSQL JSONB representation with the current snapshot. A matching hash skips the write. If CDMS observes A → B → A, both transitions can update the snapshot. If B disappears before the next GET, CDMS may never observe it. Array order and additional returned fields can affect the hash. `revision` is local and `X-TransactionId` is for tracing. Neither establishes the order of changes at Vietful.

## Implementation status

| Feature | Status | Boundary |
|---|---|---|
| Excel import, create and update | Implemented | One synchronous file of up to 50 products. Each row commits independently. No background file queue or whole-file rollback. |
| Product snapshots | Implemented | One Vietful source. Structured columns and JSONB extensions. No public CDMS list, detail or direct write APIs. |
| Webhook subscription and delivery | Implemented in the mock | CREATE, UPDATE and DEACTIVATE only. Activation alone does not refresh CDMS. Register the callback for every new mock database. |
| Webhook reception and reconciliation | Implemented | Durable inbox and GET verification. Different event IDs can describe the same state. |
| Scheduled inventory reads | Partial | Recovery checks outstanding requests and webhook work. No periodic scan of all products or independent discovery of missed changes. |