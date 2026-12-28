-- V02-T08. No inference of legacy terminal times or reasons.
BEGIN;
SET LOCAL lock_timeout = '5s';
LOCK TABLE t_application,t_stage_visit,t_advance_receipt,t_menu,t_role_menu IN SHARE ROW EXCLUSIVE MODE;
DO $upgrade$
DECLARE
    seq regclass := pg_get_serial_sequence('t_menu','menu_id')::regclass;
    last_id bigint;
BEGIN
    IF NOT EXISTS (SELECT FROM pg_constraint WHERE conrelid='t_advance_receipt'::regclass
        AND conname='ck_advance_receipt_target' AND convalidated AND pg_get_constraintdef(oid) LIKE '%RETURN%') THEN
        RAISE EXCEPTION 'Apply 017 before 018';
    END IF;
    IF EXISTS (SELECT FROM information_schema.columns WHERE table_schema='public'
        AND table_name='t_application' AND column_name='terminal_at') THEN
        IF NOT EXISTS (SELECT FROM pg_constraint WHERE conrelid='t_advance_receipt'::regclass
                AND conname='ck_advance_receipt_target' AND convalidated AND pg_get_constraintdef(oid) LIKE '%REACTIVATE%')
            OR (SELECT count(*) FROM t_menu WHERE (menu_id,api_perms) IN
                ((382,'application:eliminate'),(383,'application:reactivate'))) <> 2
            OR NOT EXISTS (SELECT FROM information_schema.columns WHERE table_schema='public'
                AND table_name='t_stage_visit' AND column_name='reactivated_from_visit_id') THEN
            RAISE EXCEPTION 'Incomplete terminal state upgrade';
        END IF;
        RETURN;
    END IF;
    IF EXISTS (SELECT FROM t_role_menu WHERE menu_id IN (382,383))
        OR EXISTS (SELECT FROM t_menu WHERE menu_id IN (382,383) OR api_perms IN ('application:eliminate','application:reactivate')) THEN
        RAISE EXCEPTION 'Conflicting terminal menu or stale permission';
    END IF;
    ALTER TABLE t_application ADD COLUMN terminal_at timestamptz,
        ADD COLUMN terminal_recorded_at timestamptz,
        ADD COLUMN terminal_reason_code varchar(32),
        ADD CONSTRAINT ck_terminal_pair CHECK ((terminal_at IS NULL)=(terminal_recorded_at IS NULL)),
        ADD CONSTRAINT ck_eliminated_evidence CHECK (stage<>'ELIMINATED' OR
        (terminal_at IS NOT NULL AND coalesce(btrim(terminal_reason_code),'')<>''));
    ALTER TABLE t_stage_visit ADD COLUMN reactivated_from_visit_id bigint,
        ADD CHECK (reactivated_from_visit_id<>visit_id),
        ADD UNIQUE(company_id,application_id,reactivated_from_visit_id),
        ADD FOREIGN KEY(company_id,application_id,reactivated_from_visit_id) REFERENCES t_stage_visit(company_id,application_id,visit_id);
    ALTER TABLE t_advance_receipt DROP CONSTRAINT ck_advance_receipt_target,DROP CONSTRAINT ck_advance_visits,
        ADD CONSTRAINT ck_advance_receipt_target CHECK (
        (object_type='APPLICATION' AND application_id IS NOT NULL AND stage IS NOT NULL
            AND flow_revision_id IS NULL AND (command='ADVANCE' OR (command='REACTIVATE' AND digest_version=2) OR (command IN ('ELIMINATE','RETURN') AND digest_version=2 AND reason_code IS NOT NULL AND btrim(reason_code)<>'')))
        OR (object_type='FLOW' AND flow_revision_id IS NOT NULL AND application_id IS NULL AND stage IS NULL
            AND command IN ('FLOW_SAVE','FLOW_PUBLISH','FLOW_RETIRE') AND digest_version=2)),
        ADD CONSTRAINT ck_advance_visits CHECK (
        ((object_type='FLOW' OR digest_version=1) AND source_visit_id IS NULL AND result_visit_id IS NULL
            AND target_stage IS NULL AND reason_code IS NULL)
        OR (object_type='APPLICATION' AND digest_version=2 AND source_visit_id IS NOT NULL
            AND ((command='ELIMINATE' AND result_visit_id IS NULL AND target_stage='ELIMINATED')
                OR (command<>'ELIMINATE' AND result_visit_id IS NOT NULL AND source_visit_id<>result_visit_id))
            AND target_stage IS NOT NULL AND target_stage=stage));
CREATE OR REPLACE VIEW v_flow_node WITH (security_invoker=true) AS
SELECT f.company_id,f.flow_version,n->>'key' AS stage,n->>'label' AS label,
       (n->>'terminal')::boolean AS terminal,
       n->'capabilities' @> '["INTERVIEW"]'::jsonb AS can_schedule,
       n->'capabilities' @> '["DRAFT","ISSUE"]'::jsonb AS can_draft
FROM t_flow_revision f CROSS JOIN LATERAL jsonb_array_elements(f.definition->'nodes') n
WHERE f.status IN ('PUBLISHED','RETIRED')
UNION ALL
SELECT company_id,flow_version,'ELIMINATED','已淘汰',true,false,false
FROM t_flow_revision WHERE status IN ('PUBLISHED','RETIRED');
INSERT INTO t_menu VALUES (382, '淘汰应聘', 3, 340, NULL, NULL, NULL, 1, 'application:eliminate', 'application:eliminate', NULL, 340, FALSE, NULL, FALSE, TRUE, FALSE, FALSE, 1, CURRENT_TIMESTAMP, 1, CURRENT_TIMESTAMP);
INSERT INTO t_menu VALUES (383, '重新激活应聘', 3, 340, NULL, NULL, NULL, 1, 'application:reactivate', 'application:reactivate', NULL, 340, FALSE, NULL, FALSE, TRUE, FALSE, FALSE, 1, CURRENT_TIMESTAMP, 1, CURRENT_TIMESTAMP);
    EXECUTE format('SELECT last_value FROM %s',seq) INTO last_id;
    IF last_id <= 383 THEN EXECUTE format('ALTER SEQUENCE %s RESTART WITH 384',seq); END IF;
END
$upgrade$;
COMMIT;
