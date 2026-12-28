-- V02-T08. Explicit return edges use v2 receipts and a mandatory reason.
BEGIN;
SET LOCAL lock_timeout = '5s';
LOCK TABLE t_advance_receipt,t_menu,t_role_menu IN SHARE ROW EXCLUSIVE MODE;
DO $upgrade$
DECLARE
    seq regclass := pg_get_serial_sequence('t_menu','menu_id')::regclass;
    last_id bigint;
BEGIN
    IF NOT EXISTS (SELECT FROM pg_constraint WHERE conrelid='t_interview'::regclass
        AND conname='uq_interview_visit' AND convalidated) THEN
        RAISE EXCEPTION 'Apply 016 before 017';
    END IF;
    IF EXISTS (SELECT FROM pg_constraint WHERE conrelid='t_advance_receipt'::regclass
        AND conname='ck_advance_receipt_target' AND convalidated AND pg_get_constraintdef(oid) LIKE '%RETURN%') THEN
        IF NOT EXISTS (SELECT FROM t_menu WHERE menu_id=381 AND parent_id=340
            AND web_perms='application:returnStage' AND api_perms=web_perms) THEN
            RAISE EXCEPTION 'Incomplete return stage upgrade';
        END IF;
        RETURN;
    END IF;
    IF EXISTS (SELECT FROM t_role_menu WHERE menu_id=381)
        OR EXISTS (SELECT FROM t_menu WHERE menu_id=381 OR api_perms='application:returnStage') THEN
        RAISE EXCEPTION 'Conflicting return stage menu or stale permission';
    END IF;
    ALTER TABLE t_advance_receipt DROP CONSTRAINT ck_advance_receipt_target,
        ADD CONSTRAINT ck_advance_receipt_target CHECK (
        (object_type='APPLICATION' AND application_id IS NOT NULL AND stage IS NOT NULL
            AND flow_revision_id IS NULL AND (command='ADVANCE' OR (command='RETURN' AND digest_version=2 AND reason_code IS NOT NULL AND btrim(reason_code)<>'')))
        OR (object_type='FLOW' AND flow_revision_id IS NOT NULL AND application_id IS NULL AND stage IS NULL
            AND command IN ('FLOW_SAVE','FLOW_PUBLISH','FLOW_RETIRE') AND digest_version=2));
INSERT INTO t_menu VALUES (381, '退回应聘阶段', 3, 340, NULL, NULL, NULL, 1, 'application:returnStage', 'application:returnStage', NULL, 340, FALSE, NULL, FALSE, TRUE, FALSE, FALSE, 1, CURRENT_TIMESTAMP, 1, CURRENT_TIMESTAMP);
    EXECUTE format('SELECT last_value FROM %s',seq) INTO last_id;
    IF last_id <= 381 THEN EXECUTE format('ALTER SEQUENCE %s RESTART WITH 382',seq); END IF;
END
$upgrade$;
COMMIT;
