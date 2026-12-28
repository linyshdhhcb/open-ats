BEGIN;
SET LOCAL search_path=public;
DO $upgrade$
BEGIN
    IF NOT EXISTS (SELECT FROM information_schema.columns WHERE table_schema='public'
        AND table_name='t_offer_response' AND column_name='portal_access_id') THEN
        ALTER TABLE t_offer_response ALTER COLUMN recorded_by DROP NOT NULL,
            ADD COLUMN portal_access_id bigint,
            ADD CHECK (num_nonnulls(recorded_by,portal_access_id)=1);
        ALTER TABLE t_offer_response ADD FOREIGN KEY(company_id,portal_access_id) REFERENCES t_portal_access(company_id,access_id);
    END IF;
END $upgrade$;
COMMIT;
