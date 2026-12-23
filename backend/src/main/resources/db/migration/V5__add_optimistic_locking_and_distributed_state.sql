-- V5: Optimistic locking version columns ([9] §2.1.3 & §2.5.3) and
-- distributed stateless tables for JWT revocation, academic sync locks, and
-- sync history ([10] §2.5).

ALTER TABLE users
    ADD COLUMN version BIGINT NOT NULL DEFAULT 0;

ALTER TABLE academic_evaluations
    ADD COLUMN version BIGINT NOT NULL DEFAULT 0;

ALTER TABLE enterprise_acceptances
    ADD COLUMN version BIGINT NOT NULL DEFAULT 0;

CREATE TABLE revoked_tokens (
    jti VARCHAR(128) PRIMARY KEY,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    revoked_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_revoked_tokens_expires_at ON revoked_tokens (expires_at);

CREATE TABLE academic_sync_locks (
    semester VARCHAR(50) PRIMARY KEY,
    owner_job_id VARCHAR(100) NOT NULL,
    locked_at TIMESTAMP WITH TIME ZONE NOT NULL,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE academic_sync_history (
    id BIGSERIAL PRIMARY KEY,
    job_id VARCHAR(100) NOT NULL UNIQUE,
    semester VARCHAR(50) NOT NULL,
    snapshot_id VARCHAR(100) NOT NULL,
    synced_at TIMESTAMP WITH TIME ZONE NOT NULL,
    lecturers_created INT NOT NULL,
    lecturers_updated INT NOT NULL,
    students_created INT NOT NULL,
    students_updated INT NOT NULL,
    classes_created INT NOT NULL,
    classes_updated INT NOT NULL,
    enrollments_added INT NOT NULL,
    status VARCHAR(40) NOT NULL
);

CREATE INDEX idx_academic_sync_history_synced_at ON academic_sync_history (synced_at DESC);
