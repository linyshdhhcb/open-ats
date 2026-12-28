-- V02-T06. Legacy exits and version-1 receipts retain unknown evidence as NULL.
BEGIN;
SET LOCAL lock_timeout = '5s';
LOCK TABLE t_stage_visit,t_advance_receipt IN SHARE ROW EXCLUSIVE MODE;
DO $upgrade$
BEGIN
    IF NOT EXISTS (SELECT FROM pg_constraint WHERE conrelid='t_advance_receipt'::regclass
        AND conname='ck_advance_receipt_target' AND convalidated) THEN
        RAISE EXCEPTION 'Apply 014 before 015';
    END IF;
    IF EXISTS (SELECT FROM information_schema.columns WHERE table_schema='public' AND
        ((table_name='t_stage_visit' AND column_name='exit_action')
        OR (table_name='t_advance_receipt' AND column_name='source_visit_id'))) THEN
        IF (SELECT count(*) FROM information_schema.columns WHERE table_schema='public'
            AND table_name IN ('t_stage_visit','t_advance_receipt')) <> 33
            OR to_regclass('public.v_flow_node') IS NULL
            OR NOT EXISTS (SELECT FROM pg_constraint WHERE conrelid='t_stage_visit'::regclass
                AND conname='ck_visit_exit_evidence' AND convalidated)
            OR NOT EXISTS (SELECT FROM pg_constraint WHERE conrelid='t_advance_receipt'::regclass
                AND conname='ck_advance_visits' AND convalidated) THEN
            RAISE EXCEPTION 'Incomplete stage visit migration';
        END IF;
        RETURN;
    END IF;
    IF EXISTS (SELECT FROM t_advance_receipt WHERE object_type='APPLICATION' AND digest_version<>1) THEN
        RAISE EXCEPTION 'Unknown legacy application digest';
    END IF;
-- Read-only projection, no duplicated node storage or draft exposure.
CREATE VIEW v_flow_node WITH (security_invoker=true) AS
SELECT f.company_id,f.flow_version,n->>'key' AS stage,n->>'label' AS label,
       (n->>'terminal')::boolean AS terminal,
       n->'capabilities' @> '["INTERVIEW"]'::jsonb AS can_schedule,
       n->'capabilities' @> '["DRAFT","ISSUE"]'::jsonb AS can_draft
FROM t_flow_revision f CROSS JOIN LATERAL jsonb_array_elements(f.definition->'nodes') n
WHERE f.status IN ('PUBLISHED','RETIRED');
    ALTER TABLE t_stage_visit
        ADD COLUMN exit_assignment_id bigint,
        ADD COLUMN exit_action varchar(32),
        ADD COLUMN exit_recorded_at timestamptz,
        ADD COLUMN reason_code varchar(32),
        ADD UNIQUE(company_id,application_id,visit_id),
        ADD FOREIGN KEY(company_id,exit_assignment_id) REFERENCES t_recruiting_assignment(company_id,assignment_id),
        ADD CONSTRAINT ck_visit_exit_evidence CHECK (
        (exit_action IS NULL AND exit_assignment_id IS NULL AND exit_recorded_at IS NULL AND reason_code IS NULL)
        OR (exited_at IS NOT NULL AND exit_action IS NOT NULL AND btrim(exit_action) <> ''
            AND exit_assignment_id IS NOT NULL AND exit_recorded_at IS NOT NULL));
    ALTER TABLE t_advance_receipt
        ADD COLUMN source_visit_id bigint,
        ADD COLUMN result_visit_id bigint,
        ADD COLUMN target_stage varchar(24),
        ADD COLUMN reason_code varchar(32),
        ADD FOREIGN KEY(company_id,application_id,source_visit_id) REFERENCES t_stage_visit(company_id,application_id,visit_id),
        ADD FOREIGN KEY(company_id,application_id,result_visit_id) REFERENCES t_stage_visit(company_id,application_id,visit_id),
        ADD CONSTRAINT ck_advance_visits CHECK (
        ((object_type='FLOW' OR digest_version=1) AND source_visit_id IS NULL AND result_visit_id IS NULL
            AND target_stage IS NULL AND reason_code IS NULL)
        OR (object_type='APPLICATION' AND digest_version=2 AND source_visit_id IS NOT NULL
            AND result_visit_id IS NOT NULL AND source_visit_id<>result_visit_id
            AND target_stage IS NOT NULL AND target_stage=stage));
END
$upgrade$;
COMMIT;
