BEGIN;
LOCK TABLE t_form_revision IN ACCESS EXCLUSIVE MODE;
DO $migration$
DECLARE prior text;
BEGIN
    IF to_regclass('public.t_guest_access') IS NOT NULL OR to_regclass('public.t_team_item') IS NULL
        OR (SELECT count(*) FROM information_schema.columns WHERE table_schema='public')<>1148
    THEN RAISE EXCEPTION 'Expected OpenATS 057'; END IF;
    SELECT conname INTO STRICT prior FROM pg_constraint WHERE conrelid='public.t_form_revision'::regclass
        AND contype='c' AND pg_get_constraintdef(oid) LIKE '%SOCIAL%CAMPUS%INTERN%INTERVIEW%DEFAULT%';
    EXECUTE format('ALTER TABLE public.t_form_revision DROP CONSTRAINT %I',prior);
END $migration$;
ALTER TABLE t_form_revision ADD CONSTRAINT ck_form_category CHECK ((kind='APPLICATION' AND code IN ('SOCIAL','CAMPUS','INTERN','HOURLY')) OR (kind='INTERVIEW' AND code='DEFAULT'));
CREATE TABLE t_guest_access (
    access_id bigint PRIMARY KEY,
    company_id bigint NOT NULL,
    publication_id bigint NOT NULL REFERENCES t_opening_publication,
    start_id uuid NOT NULL UNIQUE,
    credential_hash char(64) NOT NULL UNIQUE,
    session_hash char(64) UNIQUE,
    session_until timestamptz,
    valid_until timestamptz NOT NULL,
    revoked_at timestamptz,
    created_at timestamptz NOT NULL DEFAULT statement_timestamp(),
    CHECK ((session_hash IS NULL)=(session_until IS NULL)),
    CHECK (revoked_at IS NULL OR session_hash IS NULL),
    FOREIGN KEY(company_id,access_id) REFERENCES t_portal_access(company_id,access_id) ON DELETE CASCADE
);
CREATE INDEX idx_guest_timeout ON t_guest_access(valid_until) WHERE revoked_at IS NULL;
CREATE CONSTRAINT TRIGGER recovery_fact AFTER INSERT OR UPDATE OR DELETE ON t_guest_access
    DEFERRABLE INITIALLY DEFERRED FOR EACH ROW EXECUTE FUNCTION openats_recovery_fact();


DO $grant$
DECLARE runtime name;
BEGIN
    FOR runtime IN SELECT grantee FROM information_schema.role_table_grants
        WHERE table_schema='public' AND table_name='t_portal_access'
          AND grantee<>current_user AND grantee<>'PUBLIC'
        GROUP BY grantee HAVING count(DISTINCT privilege_type) FILTER (
            WHERE privilege_type IN ('SELECT','INSERT','UPDATE','DELETE'))=4
    LOOP
        EXECUTE format('GRANT SELECT,INSERT,UPDATE,DELETE ON t_guest_access TO %I',runtime);
    END LOOP;
END $grant$;
COMMIT;
