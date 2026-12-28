BEGIN;
SET LOCAL search_path = public;
SET LOCAL lock_timeout = '5s';
DO $upgrade$
BEGIN
    IF to_regclass('public.t_portal_access') IS NULL AND to_regclass('public.t_portal_event') IS NULL THEN
        CREATE TABLE t_portal_access (
            access_id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
            company_id bigint NOT NULL,
            application_id bigint UNIQUE,
            publication_id bigint REFERENCES t_opening_publication,
            email varchar(120) NOT NULL,
            reference_hash char(64) NOT NULL UNIQUE,
            proof_hash char(64),
            proof_until timestamptz,
            session_hash char(64) UNIQUE,
            session_until timestamptz,
            pending_email varchar(120),
            new_proof_hash char(64),
            verified_at timestamptz,
            issued_by bigint,
            expires_at timestamptz,
            FOREIGN KEY(company_id,application_id) REFERENCES t_application(company_id,application_id),
            CHECK ((application_id IS NOT NULL AND publication_id IS NULL AND expires_at IS NULL)
                OR (application_id IS NULL AND publication_id IS NOT NULL AND expires_at IS NOT NULL)),
            CHECK ((session_hash IS NULL) = (session_until IS NULL)),
            CHECK ((proof_hash IS NULL) = (proof_until IS NULL)),
            CHECK ((pending_email IS NULL) = (new_proof_hash IS NULL))
        );
        CREATE INDEX idx_portal_expiry ON t_portal_access(expires_at) WHERE expires_at IS NOT NULL;

        CREATE TABLE t_portal_event (
            event_id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
            access_id bigint NOT NULL REFERENCES t_portal_access ON DELETE CASCADE,
            action varchar(24) NOT NULL CHECK (action IN ('ISSUED','VERIFIED','CHANGE_EMAIL','SIGN_OUT','GRANT','REVOKE','DELIVERY_FAILED','REVIEW_REQUEST')),
            purpose varchar(32),
            notice_version varchar(24),
            created_at timestamptz NOT NULL DEFAULT statement_timestamp(),
            CHECK ((action IN ('GRANT','REVOKE') AND purpose IS NOT NULL AND notice_version IS NOT NULL)
                OR (action NOT IN ('GRANT','REVOKE') AND purpose IS NULL AND notice_version IS NULL))
        );
        CREATE INDEX idx_portal_history ON t_portal_event(access_id,purpose,event_id DESC);
    ELSIF to_regclass('public.idx_portal_history') IS NULL OR to_regclass('public.idx_portal_expiry') IS NULL OR
        (SELECT count(*) FROM information_schema.columns WHERE table_schema='public'
            AND table_name IN ('t_portal_access','t_portal_event')) <> 21 THEN
        RAISE EXCEPTION 'Unexpected portal schema';
    END IF;
END $upgrade$;
COMMIT;
