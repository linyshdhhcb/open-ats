BEGIN;
SET LOCAL search_path = public;
SET LOCAL lock_timeout = '5s';
DO $upgrade$
DECLARE old_fk name;
BEGIN
    IF to_regclass('public.t_application_supplement') IS NOT NULL THEN
        IF to_regclass('public.idx_application_supplement_latest') IS NULL THEN
            RAISE EXCEPTION 'Incomplete supplement schema';
        END IF;
        RETURN;
    END IF;
    SELECT conname INTO STRICT old_fk FROM pg_constraint WHERE conrelid='t_resume'::regclass
        AND confrelid='t_portal_intake'::regclass;
    EXECUTE format('ALTER TABLE t_resume DROP CONSTRAINT %I',old_fk);
    ALTER TABLE t_resume ADD FOREIGN KEY(company_id,portal_access_id) REFERENCES t_portal_access(company_id,access_id);
CREATE TABLE t_application_supplement (
    company_id bigint NOT NULL,
    application_id bigint NOT NULL,
    candidate_id bigint NOT NULL,
    resume_id bigint NOT NULL UNIQUE,
    request_id uuid NOT NULL,
    content_digest char(64) NOT NULL,
    submitted_at timestamptz NOT NULL DEFAULT statement_timestamp(),
    PRIMARY KEY(application_id,request_id),
    FOREIGN KEY(company_id,application_id) REFERENCES t_application(company_id,application_id),
    FOREIGN KEY(company_id,candidate_id,resume_id) REFERENCES t_resume(company_id,candidate_id,resume_id)
);
CREATE INDEX idx_application_supplement_latest ON t_application_supplement(application_id,resume_id DESC);
END $upgrade$;
COMMIT;
