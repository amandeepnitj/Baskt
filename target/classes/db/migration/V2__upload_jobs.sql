CREATE TABLE upload_jobs (
                             id           BIGSERIAL PRIMARY KEY,
                             store_id     BIGINT NOT NULL REFERENCES stores(id),
                             uploader_id  BIGINT NOT NULL REFERENCES users(id),
                             file_key     VARCHAR(255),
                             status       VARCHAR(20) NOT NULL DEFAULT 'PENDING',
                             total_rows   INT NOT NULL DEFAULT 0,
                             success_rows INT NOT NULL DEFAULT 0,
                             error_rows   INT NOT NULL DEFAULT 0,
                             error_report TEXT,
                             created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
                             finished_at  TIMESTAMPTZ
);

CREATE INDEX idx_upload_jobs_store ON upload_jobs (store_id, created_at DESC);