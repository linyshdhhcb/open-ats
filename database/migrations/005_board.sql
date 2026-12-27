-- T05. Isolated T04 development databases only.
BEGIN;
SET LOCAL search_path = public;
SET LOCAL lock_timeout = '5s';
LOCK TABLE t_menu, t_role_menu IN SHARE ROW EXCLUSIVE MODE;
DO $upgrade$
DECLARE
    seq regclass := pg_get_serial_sequence('t_menu','menu_id')::regclass;
    last_id bigint;
BEGIN
    IF NOT EXISTS (SELECT 1 FROM t_menu WHERE menu_id=50 AND menu_type=1 AND NOT deleted_flag)
       OR EXISTS (SELECT 1 FROM t_menu WHERE menu_id NOT BETWEEN 340 AND 342 AND
         (path='/application' OR component='/application/application-board.vue'
          OR api_perms IN ('application:board','application:advance') OR web_perms IN ('application:board','application:advance')))
    THEN RAISE EXCEPTION 'T05 menu collision'; END IF;
    IF to_regclass('public.t_advance_receipt') IS NOT NULL THEN
        IF (SELECT count(*) FROM information_schema.columns WHERE table_schema='public'
            AND table_name IN ('t_stage_visit','t_application_reader','t_advance_receipt')) <> 26
           OR NOT EXISTS (SELECT 1 FROM t_menu WHERE menu_id=340 AND parent_id=50 AND menu_type=2
             AND path='/application' AND component='/application/application-board.vue' AND NOT deleted_flag AND visible_flag AND NOT disabled_flag)
           OR (SELECT count(*) FROM t_menu WHERE menu_id IN (341,342) AND parent_id=340 AND menu_type=3
             AND perms_type=1 AND api_perms=web_perms AND NOT deleted_flag AND visible_flag AND NOT disabled_flag
             AND api_perms=CASE menu_id WHEN 341 THEN 'application:board' WHEN 342 THEN 'application:advance' END) <> 2
        THEN RAISE EXCEPTION 'T05 schema or menus differ'; END IF;
        RETURN;
    END IF;
    IF EXISTS (SELECT 1 FROM t_menu WHERE menu_id BETWEEN 340 AND 342 OR parent_id BETWEEN 340 AND 342)
       OR EXISTS (SELECT 1 FROM t_role_menu WHERE menu_id BETWEEN 340 AND 342)
    THEN RAISE EXCEPTION 'T05 conflicting menus or retained grants'; END IF;

ALTER TABLE t_stage_visit
    ADD COLUMN flow_version integer NOT NULL DEFAULT 1 CHECK (flow_version > 0),
    ADD COLUMN previous_stage varchar(24),
    ADD COLUMN next_stage varchar(24),
    ADD COLUMN reason varchar(200),
    ADD COLUMN recorded_at timestamptz;
UPDATE t_stage_visit SET recorded_at=entered_at;
ALTER TABLE t_stage_visit ALTER COLUMN recorded_at SET DEFAULT statement_timestamp(),
                          ALTER COLUMN recorded_at SET NOT NULL;
CREATE INDEX idx_stage_history ON t_stage_visit(application_id,entered_at,visit_id);
CREATE INDEX idx_board_opening ON t_application(company_id,opening_id,stage,application_id DESC);

CREATE TABLE t_application_reader (
    company_id bigint NOT NULL,
    application_id bigint NOT NULL,
    assignment_id bigint NOT NULL,
    owner_assignment_id bigint NOT NULL CHECK (owner_assignment_id <> assignment_id),
    created_at timestamptz NOT NULL DEFAULT statement_timestamp(),
    PRIMARY KEY(company_id,application_id,assignment_id,owner_assignment_id),
    FOREIGN KEY(company_id,application_id) REFERENCES t_application(company_id,application_id),
    FOREIGN KEY(company_id,assignment_id) REFERENCES t_recruiting_assignment(company_id,assignment_id),
    FOREIGN KEY(company_id,owner_assignment_id) REFERENCES t_recruiting_assignment(company_id,assignment_id)
);
CREATE INDEX idx_reader_assignment ON t_application_reader(company_id,assignment_id,owner_assignment_id);

CREATE TABLE t_advance_receipt (
    company_id bigint NOT NULL,
    actor_id bigint NOT NULL,
    request_id varchar(64) NOT NULL,
    content_digest char(64) NOT NULL,
    application_id bigint NOT NULL,
    assignment_id bigint NOT NULL,
    version bigint NOT NULL,
    stage varchar(24) NOT NULL,
    completed_at timestamptz NOT NULL DEFAULT statement_timestamp(),
    PRIMARY KEY(company_id,actor_id,request_id),
    FOREIGN KEY(company_id,application_id) REFERENCES t_application(company_id,application_id),
    FOREIGN KEY(company_id,assignment_id,actor_id) REFERENCES t_recruiting_assignment(company_id,assignment_id,employee_id)
);

INSERT INTO t_menu VALUES (340, '招聘看板', 2, 50, 43, '/application', '/application/application-board.vue', 1, NULL, NULL, 'AppstoreOutlined', NULL, FALSE, NULL, FALSE, TRUE, FALSE, FALSE, 1, CURRENT_TIMESTAMP, 1, CURRENT_TIMESTAMP);
INSERT INTO t_menu VALUES (341, '查询看板', 3, 340, NULL, NULL, NULL, 1, 'application:board', 'application:board', NULL, 340, FALSE, NULL, FALSE, TRUE, FALSE, FALSE, 1, CURRENT_TIMESTAMP, 1, CURRENT_TIMESTAMP);
INSERT INTO t_menu VALUES (342, '推进应聘', 3, 340, NULL, NULL, NULL, 1, 'application:advance', 'application:advance', NULL, 340, FALSE, NULL, FALSE, TRUE, FALSE, FALSE, 1, CURRENT_TIMESTAMP, 1, CURRENT_TIMESTAMP);

    EXECUTE format('SELECT last_value FROM %s',seq) INTO last_id;
    IF last_id <= 342 THEN EXECUTE format('ALTER SEQUENCE %s RESTART WITH 343',seq); END IF;
END
$upgrade$;
COMMIT;
