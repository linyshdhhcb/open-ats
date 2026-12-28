-- V02-T08. Existing activation receipts retain their original evidence.
BEGIN;
SET LOCAL lock_timeout = '5s';
LOCK TABLE t_application,t_stage_visit,t_advance_receipt,t_menu,t_role_menu IN SHARE ROW EXCLUSIVE MODE;
DO $upgrade$
DECLARE
    seq regclass := pg_get_serial_sequence('t_menu','menu_id')::regclass;
    last_id bigint;
BEGIN
    IF NOT EXISTS (SELECT FROM pg_constraint WHERE conrelid='t_advance_receipt'::regclass
        AND conname='ck_advance_receipt_target' AND convalidated AND pg_get_constraintdef(oid) LIKE '%REACTIVATE%') THEN
        RAISE EXCEPTION 'Apply 018 before 019';
    END IF;
    IF EXISTS (SELECT FROM information_schema.columns WHERE table_schema='public'
        AND table_name='t_advance_receipt' AND column_name='evidence_ref') THEN
        IF NOT EXISTS (SELECT FROM t_menu WHERE menu_id=384 AND api_perms='application:withdraw')
            OR to_regclass('uq_withdraw_application') IS NULL
            OR NOT EXISTS (SELECT FROM information_schema.columns WHERE table_schema='public'
                AND table_name='t_stage_visit' AND column_name='exit_reason')
            OR NOT EXISTS (SELECT FROM pg_constraint WHERE conrelid='t_advance_receipt'::regclass
                AND conname='ck_receipt_evidence' AND convalidated) THEN
            RAISE EXCEPTION 'Incomplete withdrawal upgrade';
        END IF;
        RETURN;
    END IF;
    IF EXISTS (SELECT FROM t_role_menu WHERE menu_id=384)
        OR EXISTS (SELECT FROM t_menu WHERE menu_id=384 OR api_perms='application:withdraw') THEN
        RAISE EXCEPTION 'Conflicting withdrawal menu or stale permission';
    END IF;
    ALTER TABLE t_stage_visit ADD COLUMN exit_reason varchar(200);
    ALTER TABLE t_advance_receipt DROP CONSTRAINT ck_advance_receipt_target,DROP CONSTRAINT ck_advance_visits,
        ADD COLUMN evidence_ref varchar(120),
    ADD COLUMN verified_at timestamptz,
    ADD CONSTRAINT ck_receipt_evidence CHECK (
        (command<>'WITHDRAW' AND evidence_ref IS NULL AND verified_at IS NULL)
        OR (command IN ('REACTIVATE','WITHDRAW') AND coalesce(btrim(evidence_ref),'')<>''
            AND verified_at IS NOT NULL AND verified_at<=completed_at)),
        ADD CONSTRAINT ck_advance_receipt_target CHECK (
        (object_type='APPLICATION' AND application_id IS NOT NULL AND stage IS NOT NULL
            AND flow_revision_id IS NULL AND (command='ADVANCE' OR (command IN ('REACTIVATE','WITHDRAW') AND digest_version=2) OR (command IN ('ELIMINATE','RETURN') AND digest_version=2 AND reason_code IS NOT NULL AND btrim(reason_code)<>'')))
        OR (object_type='FLOW' AND flow_revision_id IS NOT NULL AND application_id IS NULL AND stage IS NULL
            AND command IN ('FLOW_SAVE','FLOW_PUBLISH','FLOW_RETIRE') AND digest_version=2)),
        ADD CONSTRAINT ck_advance_visits CHECK (
        ((object_type='FLOW' OR digest_version=1) AND source_visit_id IS NULL AND result_visit_id IS NULL
            AND target_stage IS NULL AND reason_code IS NULL)
        OR (object_type='APPLICATION' AND digest_version=2 AND source_visit_id IS NOT NULL
            AND ((command='ELIMINATE' AND result_visit_id IS NULL AND target_stage='ELIMINATED')
                OR (command='WITHDRAW' AND ((target_stage='WITHDRAWN' AND result_visit_id IS NULL)
                    OR (target_stage IN ('WAIT_RESPONSE','PENDING_ARRIVAL') AND result_visit_id IS NOT NULL AND result_visit_id=source_visit_id)))
                OR (command NOT IN ('ELIMINATE','WITHDRAW') AND result_visit_id IS NOT NULL AND source_visit_id<>result_visit_id))
            AND target_stage IS NOT NULL AND target_stage=stage));
CREATE UNIQUE INDEX uq_withdraw_application ON t_advance_receipt(company_id,application_id) WHERE command='WITHDRAW';
CREATE OR REPLACE VIEW v_flow_node WITH (security_invoker=true) AS
SELECT f.company_id,f.flow_version,n->>'key' AS stage,n->>'label' AS label,
       (n->>'terminal')::boolean AS terminal,
       n->'capabilities' @> '["INTERVIEW"]'::jsonb AS can_schedule,
       n->'capabilities' @> '["DRAFT","ISSUE"]'::jsonb AS can_draft
FROM t_flow_revision f CROSS JOIN LATERAL jsonb_array_elements(f.definition->'nodes') n
WHERE f.status IN ('PUBLISHED','RETIRED')
UNION ALL
SELECT company_id,flow_version,'ELIMINATED','已淘汰',true,false,false
FROM t_flow_revision WHERE status IN ('PUBLISHED','RETIRED')
UNION ALL
SELECT company_id,flow_version,'WITHDRAWN','本人撤回',true,false,false
FROM t_flow_revision WHERE status IN ('PUBLISHED','RETIRED');
INSERT INTO t_menu VALUES (384, '本人撤回应聘', 3, 340, NULL, NULL, NULL, 1, 'application:withdraw', 'application:withdraw', NULL, 340, FALSE, NULL, FALSE, TRUE, FALSE, FALSE, 1, CURRENT_TIMESTAMP, 1, CURRENT_TIMESTAMP);
    EXECUTE format('SELECT last_value FROM %s',seq) INTO last_id;
    IF last_id <= 384 THEN EXECUTE format('ALTER SEQUENCE %s RESTART WITH 385',seq); END IF;
END
$upgrade$;
COMMIT;
