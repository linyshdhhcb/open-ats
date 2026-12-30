BEGIN;
SET LOCAL search_path = public;
SET LOCAL lock_timeout = '5s';
DO $upgrade$
BEGIN
    IF to_regclass('public.t_work_deadline') IS NOT NULL THEN
        IF NOT EXISTS (SELECT FROM t_menu WHERE menu_id=318 AND api_perms='workbench:remind'
            AND web_perms='workbench:remind' AND menu_type=3 AND NOT deleted_flag) OR to_regclass('public.uq_work_daily') IS NULL OR to_regclass('public.uq_work_nudge') IS NULL THEN
            RAISE EXCEPTION 'Incomplete work_reminders migration';
        END IF;
        RETURN;
    END IF;
    IF EXISTS (SELECT FROM t_role_menu WHERE menu_id=318) OR EXISTS (
        SELECT FROM t_menu WHERE menu_id=318 OR api_perms='workbench:remind' OR web_perms='workbench:remind') THEN
        RAISE EXCEPTION 'Conflicting work_reminders permission or residual role grant';
    END IF;
CREATE TABLE t_work_deadline (
    company_id bigint NOT NULL,
    item_key varchar(100) NOT NULL,
    application_id bigint NOT NULL,
    visit_id bigint NOT NULL,
    due_at timestamptz NOT NULL,
    calendar_version smallint NOT NULL CHECK (calendar_version > 0),
    remaining_ms bigint CHECK (remaining_ms >= 0),
    paused_at timestamptz,
    updated_by bigint NOT NULL,
    version bigint NOT NULL DEFAULT 1 CHECK (version > 0),
    PRIMARY KEY (company_id,item_key),
    FOREIGN KEY (company_id,application_id,visit_id) REFERENCES t_stage_visit(company_id,application_id,visit_id) ON DELETE CASCADE,
    CHECK ((paused_at IS NULL) = (remaining_ms IS NULL))
);
CREATE INDEX idx_deadline_visit ON t_work_deadline(company_id,visit_id);

ALTER TABLE t_message
    ADD COLUMN work_company_id bigint REFERENCES t_recruiting_company,
    ADD COLUMN reminder_day date,
    ADD COLUMN reminded_by bigint,
    ADD COLUMN reminder_request uuid,
    ADD CONSTRAINT ck_work_message CHECK (
        (work_company_id IS NULL AND num_nonnulls(reminder_day,reminded_by,reminder_request)=0)
        OR (work_company_id IS NOT NULL AND data_id IS NOT NULL AND btrim(data_id)<>''
            AND ((reminder_day IS NOT NULL AND reminded_by IS NULL AND reminder_request IS NULL)
               OR (reminder_day IS NULL AND reminded_by IS NOT NULL AND reminder_request IS NOT NULL)))
    );
CREATE UNIQUE INDEX uq_work_daily ON t_message(work_company_id,data_id,reminder_day) WHERE reminder_day IS NOT NULL;
CREATE UNIQUE INDEX uq_work_nudge ON t_message(work_company_id,reminded_by,reminder_request) WHERE reminder_request IS NOT NULL;
CREATE INDEX idx_work_inbox ON t_message(receiver_user_id,work_company_id,data_id) WHERE work_company_id IS NOT NULL;
INSERT INTO t_menu VALUES (318, '设置期限与催办', 3, 320, NULL, NULL, NULL, 1, 'workbench:remind', 'workbench:remind', NULL, 320, FALSE, NULL, FALSE, TRUE, FALSE, FALSE, 1, CURRENT_TIMESTAMP, 1, CURRENT_TIMESTAMP);
END;
$upgrade$;
COMMIT;
