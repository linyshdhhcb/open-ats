BEGIN;
SET LOCAL search_path=public;
SET LOCAL lock_timeout='5s';
DO $migration$
BEGIN
    IF to_regclass('public.t_talent_member') IS NOT NULL THEN
        IF to_regclass('public.t_talent_access') IS NULL OR to_regclass('public.t_talent_invite') IS NULL
            OR to_regclass('public.uq_talent_pending') IS NULL OR to_regclass('public.uq_talent_private') IS NULL THEN
            RAISE EXCEPTION 'Incomplete talent schema';
        END IF;
        RETURN;
    END IF;
CREATE TABLE t_talent_member (
    member_id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    company_id bigint NOT NULL,
    owner_id bigint NOT NULL REFERENCES t_employee(employee_id),
    application_id bigint NOT NULL,
    candidate_id bigint NOT NULL,
    resume_id bigint NOT NULL,
    consent_id bigint NOT NULL REFERENCES t_portal_event(event_id),
    category varchar(64) NOT NULL,
    tags varchar(256) NOT NULL,
    created_at timestamptz NOT NULL DEFAULT statement_timestamp(),
    revoked_at timestamptz,
    FOREIGN KEY(company_id,application_id) REFERENCES t_application(company_id,application_id),
    FOREIGN KEY(company_id,candidate_id,resume_id) REFERENCES t_resume(company_id,candidate_id,resume_id)
);
CREATE UNIQUE INDEX uq_talent_private ON t_talent_member(owner_id,candidate_id) WHERE revoked_at IS NULL;
CREATE TABLE t_talent_access (
    member_id bigint NOT NULL REFERENCES t_talent_member,
    employee_id bigint NOT NULL REFERENCES t_employee,
    favorite boolean NOT NULL DEFAULT false,
    until_at timestamptz,
    downloadable boolean NOT NULL DEFAULT false,
    PRIMARY KEY(member_id,employee_id)
);
CREATE INDEX idx_talent_recipient ON t_talent_access(employee_id,until_at);
CREATE TABLE t_talent_invite (
    invite_id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    member_id bigint NOT NULL REFERENCES t_talent_member,
    opening_id bigint NOT NULL REFERENCES t_opening,
    created_at timestamptz NOT NULL DEFAULT statement_timestamp(),
    until_at timestamptz NOT NULL CHECK(until_at > created_at),
    status varchar(16) NOT NULL DEFAULT 'PENDING' CHECK(status IN ('PENDING','ACCEPTED','DECLINED','CANCELLED','EXPIRED','CONVERTED')),
    verified_at timestamptz,
    evidence varchar(120),
    result_id bigint REFERENCES t_application,
    CHECK ((status='CONVERTED')=(result_id IS NOT NULL)),
    CHECK (status NOT IN ('ACCEPTED','DECLINED','CONVERTED') OR (verified_at IS NOT NULL AND btrim(evidence)<>'' AND evidence IS NOT NULL))
);
CREATE UNIQUE INDEX uq_talent_pending ON t_talent_invite(member_id) WHERE status IN ('PENDING','ACCEPTED');
CREATE INDEX idx_talent_history ON t_talent_invite(member_id,invite_id DESC);
END;
$migration$;
COMMIT;
