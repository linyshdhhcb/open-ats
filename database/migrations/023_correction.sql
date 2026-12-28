-- V02-T12. Keep transfer receipts and closed visits intact.
BEGIN;
SET LOCAL lock_timeout = '5s';
LOCK TABLE t_application_case,t_application_case_event,t_stage_pause,t_menu,t_role_menu IN SHARE ROW EXCLUSIVE MODE;
DO $upgrade$
DECLARE
    seq regclass := pg_get_serial_sequence('t_menu','menu_id')::regclass;
    last_id bigint;
    previous_name text;
BEGIN
    IF EXISTS (SELECT FROM pg_constraint WHERE conrelid='t_application_case_event'::regclass AND conname='ck_case_decision') THEN
        IF (SELECT count(*) FROM t_menu WHERE (menu_id,api_perms) IN
            ((393,'application:correct'),(394,'application:metricAdjust')))<>2
            OR NOT EXISTS (SELECT FROM pg_constraint WHERE conrelid='t_application_case'::regclass
                AND conname='ck_correct_approval' AND convalidated)
            OR NOT EXISTS (SELECT FROM pg_constraint WHERE conrelid='t_application_case_event'::regclass
                AND conname='ck_correct_result' AND convalidated) THEN
            RAISE EXCEPTION 'Incomplete correction upgrade';
        END IF;
        RETURN;
    END IF;
    IF EXISTS (SELECT FROM t_role_menu WHERE menu_id IN (393,394))
        OR EXISTS (SELECT FROM t_menu WHERE menu_id IN (393,394)
            OR api_perms IN ('application:correct','application:metricAdjust')) THEN
        RAISE EXCEPTION 'Conflicting correction menu or stale permission';
    END IF;
    SELECT conname INTO STRICT previous_name FROM pg_constraint WHERE conrelid='t_application_case_event'::regclass
        AND contype='c' AND pg_get_constraintdef(oid) LIKE '%CASE_CREATE%' AND pg_get_constraintdef(oid) LIKE '%ACCEPT_EXISTING%';
    EXECUTE format('ALTER TABLE t_application_case_event DROP CONSTRAINT %I',previous_name);
    ALTER TABLE t_application_case_event ADD CONSTRAINT ck_case_decision CHECK ((command='CASE_CREATE' AND decision='CREATE') OR
        (command='CASE_DECISION' AND decision IN ('VERIFY','REJECT','REVOKE','EXPIRE','ACCEPT_NEW','ACCEPT_EXISTING','CORRECT_NEW','CORRECT_EXISTING'))), ADD CONSTRAINT ck_correct_result CHECK (decision NOT IN ('CORRECT_NEW','CORRECT_EXISTING')
        OR (result_application_id IS NOT NULL AND coalesce(btrim(evidence_ref),'')<>''));
    ALTER TABLE t_application_case ADD CONSTRAINT ck_correct_approval CHECK (status<>'CORRECTED' OR decided_by<>created_by);
    ALTER TABLE t_stage_pause DROP CONSTRAINT ck_pause_end, ADD CONSTRAINT ck_pause_end CHECK (
        (ended_at IS NULL AND end_kind IS NULL AND end_evidence_ref IS NULL AND ended_by IS NULL
            AND ended_assignment_id IS NULL AND end_recorded_at IS NULL)
        OR (ended_at IS NOT NULL AND ended_at>=started_at AND end_kind IS NOT NULL AND end_kind IN ('RESUME','WITHDRAW','CORRECT')
            AND (end_kind='WITHDRAW' OR coalesce(btrim(end_evidence_ref),'')<>'')
            AND ended_by IS NOT NULL AND ended_assignment_id IS NOT NULL AND end_recorded_at IS NOT NULL));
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
FROM t_flow_revision WHERE status IN ('PUBLISHED','RETIRED')
UNION ALL
SELECT company_id,flow_version,'CORRECTED','已更正',true,false,false
FROM t_flow_revision WHERE status IN ('PUBLISHED','RETIRED');
INSERT INTO t_menu VALUES (393, '核准错岗更正', 3, 340, NULL, NULL, NULL, 1, 'application:correct', 'application:correct', NULL, 340, FALSE, NULL, FALSE, TRUE, FALSE, FALSE, 1, CURRENT_TIMESTAMP, 1, CURRENT_TIMESTAMP);
INSERT INTO t_menu VALUES (394, '调整与核对应聘统计', 3, 340, NULL, NULL, NULL, 1, 'application:metricAdjust', 'application:metricAdjust', NULL, 340, FALSE, NULL, FALSE, TRUE, FALSE, FALSE, 1, CURRENT_TIMESTAMP, 1, CURRENT_TIMESTAMP);
    EXECUTE format('SELECT last_value FROM %s',seq) INTO last_id;
    IF last_id <= 394 THEN EXECUTE format('ALTER SEQUENCE %s RESTART WITH 395',seq); END IF;
END
$upgrade$;
COMMIT;
