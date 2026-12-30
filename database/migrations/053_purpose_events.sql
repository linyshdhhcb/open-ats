BEGIN;
SET LOCAL search_path=public;
-- Anchor an existing decision only to its own verified application, never by email.
ALTER TABLE t_portal_event ADD COLUMN IF NOT EXISTS company_id bigint,
    ADD COLUMN IF NOT EXISTS application_id bigint,
    ADD COLUMN IF NOT EXISTS source varchar(12) NOT NULL DEFAULT 'PORTAL',
    ADD COLUMN IF NOT EXISTS assignment_id bigint,
    ADD COLUMN IF NOT EXISTS basis_ref varchar(64),
    ALTER COLUMN access_id DROP NOT NULL;
UPDATE t_portal_event e SET company_id=p.company_id,
    application_id=CASE WHEN e.purpose IS NOT NULL AND p.verified_at IS NOT NULL THEN p.application_id END
FROM t_portal_access p WHERE p.access_id=e.access_id AND e.company_id IS NULL;
ALTER TABLE t_portal_event ALTER COLUMN company_id SET NOT NULL;
DO $purpose$
BEGIN
    IF NOT EXISTS (SELECT FROM pg_constraint WHERE conrelid='t_portal_event'::regclass AND conname='ck_purpose_origin') THEN
        ALTER TABLE t_portal_event ADD CONSTRAINT ck_purpose_origin CHECK (
           (source='PORTAL' AND access_id IS NOT NULL AND assignment_id IS NULL AND basis_ref IS NULL)
           OR (source='OFFLINE' AND access_id IS NULL AND action IN ('GRANT','REVOKE')
               AND application_id IS NOT NULL AND assignment_id IS NOT NULL AND basis_ref IS NOT NULL)),
            ADD CONSTRAINT fk_purpose_application FOREIGN KEY(company_id,application_id)
              REFERENCES t_application(company_id,application_id),
            ADD CONSTRAINT fk_purpose_assignment FOREIGN KEY(company_id,assignment_id)
              REFERENCES t_recruiting_assignment(company_id,assignment_id);
    END IF;
END $purpose$;
CREATE INDEX IF NOT EXISTS idx_purpose_application ON t_portal_event(company_id,application_id,purpose,event_id DESC);
CREATE OR REPLACE FUNCTION openats_purpose_anchor() RETURNS trigger
LANGUAGE plpgsql SET search_path=pg_catalog,public AS $anchor$
DECLARE subject t_portal_access%ROWTYPE;
BEGIN
    IF NEW.source='PORTAL' THEN
        SELECT * INTO STRICT subject FROM t_portal_access WHERE access_id=NEW.access_id;
        IF NEW.company_id IS NOT NULL AND NEW.company_id<>subject.company_id THEN
            RAISE EXCEPTION 'Invalid purpose scope';
        END IF;
        NEW.company_id=subject.company_id;
        NEW.application_id=CASE WHEN NEW.purpose IS NOT NULL AND subject.verified_at IS NOT NULL
                                THEN subject.application_id END;
    END IF;
    RETURN NEW;
END $anchor$;
CREATE OR REPLACE TRIGGER trg_purpose_anchor BEFORE INSERT ON t_portal_event
    FOR EACH ROW EXECUTE FUNCTION openats_purpose_anchor();
COMMIT;
