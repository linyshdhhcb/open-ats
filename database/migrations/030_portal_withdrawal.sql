BEGIN;
SET LOCAL search_path = public;
CREATE TABLE IF NOT EXISTS t_portal_withdrawal (
    application_id bigint PRIMARY KEY REFERENCES t_application ON DELETE CASCADE,
    access_id bigint NOT NULL REFERENCES t_portal_access ON DELETE CASCADE,
    visit_id bigint NOT NULL,
    requested_at timestamptz NOT NULL DEFAULT statement_timestamp(),
    pending boolean NOT NULL
);
COMMIT;
