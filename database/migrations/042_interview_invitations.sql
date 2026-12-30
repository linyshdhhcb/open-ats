BEGIN;
SET LOCAL search_path = public;
SET LOCAL lock_timeout = '5s';
DO $upgrade$
BEGIN
    IF to_regclass('public.t_interview_invite_batch') IS NOT NULL THEN
        IF NOT EXISTS (SELECT FROM t_menu WHERE menu_id=319 AND api_perms='interview:invite'
            AND web_perms='interview:invite' AND menu_type=3 AND NOT deleted_flag) OR to_regclass('public.idx_invitation_queue') IS NULL THEN
            RAISE EXCEPTION 'Incomplete interview_invitations migration';
        END IF;
        RETURN;
    END IF;
    IF EXISTS (SELECT FROM t_role_menu WHERE menu_id=319) OR EXISTS (
        SELECT FROM t_menu WHERE menu_id=319 OR api_perms='interview:invite' OR web_perms='interview:invite') THEN
        RAISE EXCEPTION 'Conflicting interview_invitations permission or residual role grant';
    END IF;
CREATE TABLE t_interview_invite_batch (
    batch_id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    company_id bigint NOT NULL REFERENCES t_recruiting_company,
    actor_id bigint NOT NULL,
    request_id varchar(64) NOT NULL CHECK (btrim(request_id)<>''),
    request_digest varchar(64) NOT NULL,
    items jsonb NOT NULL CHECK (jsonb_typeof(items)='array'),
    created_at timestamptz NOT NULL DEFAULT statement_timestamp(),
    UNIQUE(company_id,actor_id,request_id)
);
CREATE TABLE t_interview_invite_item (
    item_id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    company_id bigint NOT NULL,
    application_id bigint NOT NULL,
    interview_id bigint NOT NULL,
    schedule_version bigint NOT NULL CHECK (schedule_version>0),
    access_id bigint NOT NULL,
    consent_id bigint NOT NULL,
    actor_id bigint NOT NULL,
    channel varchar(16) NOT NULL DEFAULT 'EMAIL' CHECK (channel='EMAIL'),
    purpose varchar(32) NOT NULL DEFAULT 'INTERVIEW_INVITATION' CHECK (purpose='INTERVIEW_INVITATION'),
    template_version varchar(24) NOT NULL DEFAULT 'INTERVIEW_V1',
    status varchar(16) NOT NULL DEFAULT 'QUEUED' CHECK (status IN ('QUEUED','CLAIMED','SENDING','ACCEPTED','DELIVERED','FAILED','UNKNOWN','INVALID')),
    attempt integer NOT NULL DEFAULT 1 CHECK (attempt>0),
    attempt_history jsonb NOT NULL DEFAULT '[]' CHECK (jsonb_typeof(attempt_history)='array'),
    lease_until timestamptz,
    created_at timestamptz NOT NULL DEFAULT statement_timestamp(),
    updated_at timestamptz NOT NULL DEFAULT statement_timestamp(),
    FOREIGN KEY (company_id,application_id) REFERENCES t_application(company_id,application_id),
    FOREIGN KEY (company_id,interview_id) REFERENCES t_interview(company_id,interview_id),
    UNIQUE(company_id,application_id,interview_id,schedule_version,access_id,channel,purpose)
);
CREATE INDEX idx_invitation_queue ON t_interview_invite_item(status,lease_until,item_id);
INSERT INTO t_menu VALUES (319, '批量面试邀约', 3, 350, NULL, NULL, NULL, 1, 'interview:invite', 'interview:invite', NULL, 350, FALSE, NULL, FALSE, TRUE, FALSE, FALSE, 1, CURRENT_TIMESTAMP, 1, CURRENT_TIMESTAMP);
END;
$upgrade$;
COMMIT;
