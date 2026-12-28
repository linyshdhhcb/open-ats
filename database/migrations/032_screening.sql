BEGIN;
SET LOCAL search_path=public;
SET LOCAL lock_timeout='5s';
DO $migration$
BEGIN
    IF to_regclass('public.t_screen_round') IS NOT NULL THEN
        IF to_regclass('public.t_screen_task') IS NULL OR to_regclass('public.idx_screen_assignee') IS NULL THEN
            RAISE EXCEPTION 'Incomplete screening schema';
        END IF;
        RETURN;
    END IF;
CREATE TABLE t_screen_round (
    round_id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    company_id bigint NOT NULL,
    application_id bigint NOT NULL,
    visit_id bigint NOT NULL,
    resume_id bigint NOT NULL REFERENCES t_resume,
    round_no integer NOT NULL CHECK(round_no>0),
    approved_summary varchar(500) NOT NULL CHECK(btrim(approved_summary)<>''),
    issued_by bigint NOT NULL,
    issued_at timestamptz NOT NULL DEFAULT statement_timestamp(),
    decision varchar(12) CHECK(decision IN ('PASS','STOP','RETURN')),
    basis varchar(500),
    reviewed_by bigint,
    reviewed_at timestamptz,
    UNIQUE(visit_id,round_no),
    FOREIGN KEY(company_id,application_id,visit_id) REFERENCES t_stage_visit(company_id,application_id,visit_id),
    CHECK ((decision IS NULL AND num_nonnulls(basis,reviewed_by,reviewed_at)=0)
        OR (decision IS NOT NULL AND num_nonnulls(basis,reviewed_by,reviewed_at)=3))
);
CREATE TABLE t_screen_task (
    task_id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    round_id bigint NOT NULL REFERENCES t_screen_round ON DELETE CASCADE,
    employee_id bigint NOT NULL,
    assignment_id bigint NOT NULL REFERENCES t_recruiting_assignment,
    assigned_by bigint NOT NULL,
    assigned_at timestamptz NOT NULL DEFAULT statement_timestamp(),
    score integer CHECK(score BETWEEN 1 AND 5),
    comment_text varchar(500),
    version bigint NOT NULL DEFAULT 1,
    submitted_at timestamptz,
    replaced_at timestamptz,
    CHECK (submitted_at IS NULL OR (score IS NOT NULL AND comment_text IS NOT NULL)),
    UNIQUE(round_id,employee_id)
);
CREATE INDEX idx_screen_assignee ON t_screen_task(employee_id,task_id) WHERE replaced_at IS NULL;
END $migration$;
COMMIT;
