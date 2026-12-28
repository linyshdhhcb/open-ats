-- V02-T07. Run before enabling dynamic intake and repeat visits.
BEGIN;
SET LOCAL lock_timeout = '5s';
LOCK TABLE t_application,t_stage_visit,t_interview,t_interview_receipt,t_offer IN SHARE ROW EXCLUSIVE MODE;
DO $upgrade$
BEGIN
    IF NOT EXISTS (SELECT FROM pg_constraint WHERE conrelid='t_stage_visit'::regclass
        AND conname='ck_visit_exit_evidence' AND convalidated) THEN
        RAISE EXCEPTION 'Apply 015 before 016';
    END IF;
    IF EXISTS (SELECT FROM information_schema.columns WHERE table_schema='public'
        AND table_name IN ('t_interview','t_offer') AND column_name='visit_id') THEN
        IF (SELECT count(*) FROM information_schema.columns WHERE table_schema='public'
            AND is_nullable='NO' AND ((table_name IN ('t_interview','t_offer') AND column_name='visit_id')
            OR (table_name='t_interview_receipt' AND column_name='digest_version'))) <> 3
            OR NOT EXISTS (SELECT FROM pg_constraint WHERE conrelid='t_interview'::regclass
                AND conname='uq_interview_visit' AND convalidated)
            OR EXISTS (SELECT FROM pg_constraint WHERE conrelid='t_interview'::regclass
                AND conname='t_interview_application_id_key') THEN
            RAISE EXCEPTION 'Incomplete interview/offer upgrade';
        END IF;
        RETURN;
    END IF;
    IF EXISTS (
        WITH targets AS (
            SELECT company_id,opening_id,application_id FROM t_interview
            UNION SELECT company_id,opening_id,application_id FROM t_offer
        )
        SELECT FROM targets t LEFT JOIN t_application a USING(company_id,opening_id,application_id)
        LEFT JOIN t_stage_visit v ON v.company_id=a.company_id AND v.application_id=a.application_id
            AND v.flow_version=1 AND v.stage='INTERVIEW'
        GROUP BY t.company_id,t.opening_id,t.application_id,a.flow_version
        HAVING a.flow_version IS DISTINCT FROM 1 OR count(v.visit_id)<>1
    ) THEN
        RAISE EXCEPTION 'Ambiguous legacy interview visit';
    END IF;
    ALTER TABLE t_interview ADD COLUMN visit_id bigint;
    ALTER TABLE t_offer ADD COLUMN visit_id bigint;
    UPDATE t_interview i SET visit_id=v.visit_id FROM t_stage_visit v
        WHERE v.company_id=i.company_id AND v.application_id=i.application_id AND v.flow_version=1 AND v.stage='INTERVIEW';
    UPDATE t_offer o SET visit_id=v.visit_id FROM t_stage_visit v
        WHERE v.company_id=o.company_id AND v.application_id=o.application_id AND v.flow_version=1 AND v.stage='INTERVIEW';
    ALTER TABLE t_interview ALTER COLUMN visit_id SET NOT NULL,
        ADD CONSTRAINT uq_interview_visit UNIQUE(company_id,application_id,visit_id),
        ADD FOREIGN KEY(company_id,application_id,visit_id) REFERENCES t_stage_visit(company_id,application_id,visit_id),
        DROP CONSTRAINT t_interview_application_id_key;
    ALTER TABLE t_offer ALTER COLUMN visit_id SET NOT NULL,
        ADD FOREIGN KEY(company_id,application_id,visit_id) REFERENCES t_stage_visit(company_id,application_id,visit_id);
    ALTER TABLE t_interview_receipt ADD COLUMN digest_version integer NOT NULL DEFAULT 1 CHECK(digest_version IN (1,2));
END
$upgrade$;
COMMIT;
