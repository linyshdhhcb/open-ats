BEGIN;
SET LOCAL search_path = public;
SET LOCAL lock_timeout = '5s';
DO $upgrade$
BEGIN
    IF to_regclass('public.t_opening_publication') IS NULL THEN
        CREATE TABLE t_opening_publication (
            publication_id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
            company_id bigint NOT NULL,
            opening_id bigint NOT NULL,
            period_id bigint NOT NULL,
            revision_no integer NOT NULL,
            created_by bigint NOT NULL,
            created_at timestamptz NOT NULL DEFAULT statement_timestamp(),
            withdrawn_at timestamptz,
            withdrawn_by bigint,
            starts_at timestamptz NOT NULL,
            ends_at timestamptz NOT NULL CHECK (ends_at > starts_at),
            content jsonb NOT NULL CHECK (jsonb_typeof(content) = 'object'),
            CHECK ((withdrawn_at IS NULL) = (withdrawn_by IS NULL)),
            FOREIGN KEY(company_id,opening_id,period_id) REFERENCES t_opening_period(company_id,opening_id,period_id),
            FOREIGN KEY(company_id,opening_id,revision_no) REFERENCES t_opening_jd_revision(company_id,opening_id,revision_no)
        );
        CREATE UNIQUE INDEX uq_current_publication ON t_opening_publication(opening_id) WHERE withdrawn_at IS NULL;
    ELSIF to_regclass('public.uq_current_publication') IS NULL OR
        (SELECT count(*) FROM information_schema.columns WHERE table_schema='public'
            AND table_name='t_opening_publication') <> 12 THEN
        RAISE EXCEPTION 'Unexpected publication schema';
    END IF;
END $upgrade$;
COMMIT;
