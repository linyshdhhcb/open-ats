BEGIN;
SET LOCAL search_path = public;
SET LOCAL lock_timeout = '5s';
DO $upgrade$
BEGIN
    IF to_regclass('public.t_portal_intake') IS NOT NULL THEN
        IF to_regclass('public.idx_pending_intake') IS NULL OR NOT EXISTS
            (SELECT FROM information_schema.columns WHERE table_schema='public' AND table_name='t_application' AND column_name='received_by')
            OR NOT EXISTS (SELECT FROM t_application_source WHERE source_code='CAREERS') THEN
            RAISE EXCEPTION 'Incomplete portal intake schema';
        END IF;
        RETURN;
    END IF;
    ALTER TABLE t_portal_access ADD UNIQUE(company_id,access_id);
    CREATE TABLE t_portal_intake (
        access_id bigint PRIMARY KEY,
        company_id bigint NOT NULL,
        opening_id bigint NOT NULL,
        publication_id bigint NOT NULL REFERENCES t_opening_publication,
        revision bigint NOT NULL CHECK (revision > 0),
        answers jsonb NOT NULL CHECK (jsonb_typeof(answers)='object'),
        asset_id varchar(36),
        submitted_at timestamptz,
        digest char(64),
        status varchar(20) NOT NULL CHECK (status IN ('DRAFT','REVIEW','UNASSIGNED','ACCEPTED','DUPLICATE')),
        reviewed_by bigint,
        reviewed_at timestamptz,
        CHECK ((status='DRAFT' AND submitted_at IS NULL AND digest IS NULL)
            OR (status<>'DRAFT' AND submitted_at IS NOT NULL AND digest IS NOT NULL)),
        UNIQUE(company_id,access_id),
        FOREIGN KEY(company_id,access_id) REFERENCES t_portal_access(company_id,access_id) ON DELETE CASCADE,
        FOREIGN KEY(company_id,opening_id) REFERENCES t_opening(company_id,opening_id)
    );
    CREATE INDEX idx_pending_intake ON t_portal_intake(company_id,opening_id,status,submitted_at)
        WHERE status IN ('REVIEW','UNASSIGNED');

    ALTER TABLE t_resume_asset ALTER COLUMN uploader_id DROP NOT NULL, ALTER COLUMN assignment_id DROP NOT NULL,
        ADD COLUMN portal_access_id bigint,
        ADD FOREIGN KEY(company_id,portal_access_id) REFERENCES t_portal_access(company_id,access_id) ON DELETE CASCADE,
        ADD CHECK ((portal_access_id IS NOT NULL AND uploader_id IS NULL AND assignment_id IS NULL)
            OR (portal_access_id IS NULL AND uploader_id IS NOT NULL AND assignment_id IS NOT NULL));
    ALTER TABLE t_candidate ALTER COLUMN created_by DROP NOT NULL, ADD COLUMN portal_access_id bigint,
        ADD FOREIGN KEY(company_id,portal_access_id) REFERENCES t_portal_intake(company_id,access_id),
        ADD CHECK (num_nonnulls(created_by,portal_access_id)=1);
    ALTER TABLE t_resume ALTER COLUMN created_by DROP NOT NULL, ADD COLUMN portal_access_id bigint,
        ADD FOREIGN KEY(company_id,portal_access_id) REFERENCES t_portal_intake(company_id,access_id),
        ADD CHECK (num_nonnulls(created_by,portal_access_id)=1),
        DROP CONSTRAINT resume_material_required,
        ADD CONSTRAINT resume_material_required CHECK (resume_text IS NOT NULL OR asset_id IS NOT NULL OR portal_access_id IS NOT NULL);
    INSERT INTO t_application_source VALUES ('CAREERS','招聘官网');
    ALTER TABLE t_application DROP CONSTRAINT t_application_entry_mode_check,
        ALTER COLUMN created_by DROP NOT NULL, ADD COLUMN portal_access_id bigint UNIQUE,
        ADD COLUMN received_by bigint,
        ADD FOREIGN KEY(company_id,portal_access_id) REFERENCES t_portal_intake(company_id,access_id),
        ADD FOREIGN KEY(company_id,assignment_id,received_by) REFERENCES t_recruiting_assignment(company_id,assignment_id,employee_id),
        ADD CHECK ((entry_mode='HR_MANUAL' AND created_by IS NOT NULL AND portal_access_id IS NULL AND received_by IS NULL)
            OR (entry_mode='CAREERS' AND source_code='CAREERS' AND created_by IS NULL AND portal_access_id IS NOT NULL AND received_by IS NOT NULL));
    ALTER TABLE t_stage_visit ALTER COLUMN entered_by DROP NOT NULL, ADD COLUMN portal_access_id bigint,
        ADD FOREIGN KEY(company_id,portal_access_id) REFERENCES t_portal_intake(company_id,access_id),
        ADD CHECK (num_nonnulls(entered_by,portal_access_id)=1);
END $upgrade$;
COMMIT;
