-- V02-T04. No automatic grants, no reconstructed text for existing openings.
BEGIN;
SET LOCAL lock_timeout = '5s';
SET LOCAL search_path = public, pg_catalog;
LOCK TABLE t_opening, t_opening_receipt, t_menu, t_role_menu IN SHARE ROW EXCLUSIVE MODE;
DO $upgrade$
DECLARE
    seq regclass := pg_get_serial_sequence('t_menu','menu_id')::regclass;
    last_id bigint;
    evidence_check name;
BEGIN
    IF to_regclass('public.t_opening_period') IS NULL THEN
        RAISE EXCEPTION 'Apply 012 before 013';
    END IF;
    IF to_regclass('public.t_opening_jd_template') IS NOT NULL THEN
        IF (SELECT count(*) FROM information_schema.columns WHERE table_schema='public'
            AND table_name IN ('t_opening_jd_template','t_opening_jd_revision')) <> 26
            OR (SELECT count(*) FROM t_menu WHERE parent_id=320 AND (menu_id,api_perms) IN
                ((373,'opening:templateQuery'),(374,'opening:templateSave'),(375,'opening:reviseJD'))) <> 3
            OR to_regclass('public.t_opening_jd_template_id_seq') IS NULL
            OR NOT EXISTS (SELECT FROM pg_constraint WHERE conrelid='t_opening'::regclass
                AND conname='fk_opening_current_jd' AND convalidated)
            OR NOT EXISTS (SELECT FROM pg_constraint WHERE conrelid='t_opening_receipt'::regclass
                AND conname='ck_opening_jd_result' AND convalidated) THEN
            RAISE EXCEPTION 'Incomplete JD migration';
        END IF;
        RETURN;
    END IF;
    IF EXISTS (SELECT FROM t_role_menu WHERE menu_id BETWEEN 373 AND 375)
        OR EXISTS (SELECT FROM t_menu WHERE menu_id BETWEEN 373 AND 375 OR api_perms IN
            ('opening:templateQuery','opening:templateSave','opening:reviseJD')) THEN
        RAISE EXCEPTION 'Conflicting JD menu or stale permission';
    END IF;
    -- 012 let PostgreSQL name its multi-column check. Identify the exact constrained columns.
    SELECT conname INTO STRICT evidence_check FROM pg_constraint c
    WHERE c.conrelid='t_opening_receipt'::regclass AND c.contype='c'
      AND (SELECT array_agg(attname::text ORDER BY attname) FROM pg_attribute
           WHERE attrelid=c.conrelid AND attnum=ANY(c.conkey))
          = ARRAY['assignment_id','command','period_id','reason'];
    ALTER TABLE t_opening ADD COLUMN jd_revision_no integer;
CREATE SEQUENCE t_opening_jd_template_id_seq;
CREATE TABLE t_opening_jd_template (
    company_id bigint NOT NULL REFERENCES t_recruiting_company,
    template_id bigint NOT NULL,
    revision_no integer NOT NULL CHECK (revision_no > 0),
    department_id bigint,
    name varchar(100) NOT NULL CHECK (btrim(name) <> ''),
    body_format varchar(8) NOT NULL CHECK (body_format IN ('PLAIN','MARKDOWN')),
    responsibilities text NOT NULL CHECK (btrim(responsibilities) <> ''),
    requirements text NOT NULL CHECK (btrim(requirements) <> ''),
    status varchar(16) NOT NULL CHECK (status IN ('ACTIVE','DISABLED')),
    request_id varchar(64) NOT NULL CHECK (btrim(request_id) <> ''),
    content_digest char(64) NOT NULL,
    created_by bigint NOT NULL,
    created_assignment_id bigint NOT NULL,
    created_at timestamptz NOT NULL DEFAULT statement_timestamp(),
    PRIMARY KEY(company_id,template_id,revision_no),
    UNIQUE(company_id,created_by,request_id),
    FOREIGN KEY(company_id,department_id) REFERENCES t_recruiting_department(company_id,department_id),
    FOREIGN KEY(company_id,created_assignment_id,created_by)
        REFERENCES t_recruiting_assignment(company_id,assignment_id,employee_id)
);

CREATE TABLE t_opening_jd_revision (
    company_id bigint NOT NULL,
    opening_id bigint NOT NULL,
    revision_no integer NOT NULL CHECK (revision_no > 0),
    template_id bigint,
    template_revision_no integer,
    body_format varchar(8) NOT NULL CHECK (body_format IN ('PLAIN','MARKDOWN')),
    responsibilities text NOT NULL CHECK (btrim(responsibilities) <> ''),
    requirements text NOT NULL CHECK (btrim(requirements) <> ''),
    effective_at timestamptz NOT NULL DEFAULT statement_timestamp(),
    created_by bigint NOT NULL,
    created_assignment_id bigint NOT NULL,
    created_at timestamptz NOT NULL DEFAULT statement_timestamp(),
    PRIMARY KEY(company_id,opening_id,revision_no),
    CHECK ((template_id IS NULL) = (template_revision_no IS NULL)),
    FOREIGN KEY(company_id,opening_id) REFERENCES t_opening(company_id,opening_id),
    FOREIGN KEY(company_id,template_id,template_revision_no)
        REFERENCES t_opening_jd_template(company_id,template_id,revision_no),
    FOREIGN KEY(company_id,created_assignment_id,created_by)
        REFERENCES t_recruiting_assignment(company_id,assignment_id,employee_id)
);
ALTER TABLE t_opening ADD CONSTRAINT fk_opening_current_jd FOREIGN KEY(company_id,opening_id,jd_revision_no)
    REFERENCES t_opening_jd_revision(company_id,opening_id,revision_no);
    EXECUTE format('ALTER TABLE t_opening_receipt DROP CONSTRAINT %I',evidence_check);
    ALTER TABLE t_opening_receipt DROP CONSTRAINT t_opening_receipt_command_check,
        ADD CHECK(command IN ('CREATE','REASSIGN','SET_CONFIDENTIALITY','STOP_INTAKE','RESUME_INTAKE','REVISE_JD')),
        ADD CONSTRAINT ck_opening_receipt_evidence CHECK (command IN ('CREATE','REASSIGN') OR
        (assignment_id IS NOT NULL AND period_id IS NOT NULL AND (command='REVISE_JD' OR coalesce(btrim(reason),'') <> ''))),
        ADD CONSTRAINT ck_opening_jd_result CHECK (command <> 'REVISE_JD' OR
        (result_type IS NOT DISTINCT FROM 'JD' AND result_id IS NOT DISTINCT FROM opening_id AND result_version IS NOT NULL AND result_version > 0));
INSERT INTO t_menu VALUES (373, '查询职位模板', 3, 320, NULL, NULL, NULL, 1, 'opening:templateQuery', 'opening:templateQuery', NULL, 320, FALSE, NULL, FALSE, TRUE, FALSE, FALSE, 1, CURRENT_TIMESTAMP, 1, CURRENT_TIMESTAMP);
INSERT INTO t_menu VALUES (374, '维护职位模板', 3, 320, NULL, NULL, NULL, 1, 'opening:templateSave', 'opening:templateSave', NULL, 320, FALSE, NULL, FALSE, TRUE, FALSE, FALSE, 1, CURRENT_TIMESTAMP, 1, CURRENT_TIMESTAMP);
INSERT INTO t_menu VALUES (375, '修订职位说明', 3, 320, NULL, NULL, NULL, 1, 'opening:reviseJD', 'opening:reviseJD', NULL, 320, FALSE, NULL, FALSE, TRUE, FALSE, FALSE, 1, CURRENT_TIMESTAMP, 1, CURRENT_TIMESTAMP);
    EXECUTE format('SELECT last_value FROM %s',seq) INTO last_id;
    IF last_id <= 375 THEN EXECUTE format('ALTER SEQUENCE %s RESTART WITH 376',seq); END IF;
END
$upgrade$;
COMMIT;
