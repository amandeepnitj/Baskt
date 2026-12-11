CREATE TABLE inquiries (
                           id              BIGSERIAL PRIMARY KEY,
                           customer_id     BIGINT NOT NULL REFERENCES users(id),
                           store_id        BIGINT NOT NULL REFERENCES stores(id),
                           items           TEXT NOT NULL,
                           status          VARCHAR(20) NOT NULL DEFAULT 'NEW',
                           idempotency_key VARCHAR(100) NOT NULL UNIQUE,
                           notified_at     TIMESTAMPTZ,
                           created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_inquiries_store ON inquiries (store_id, created_at DESC);