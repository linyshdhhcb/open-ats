BEGIN;
DO $$
BEGIN
    IF to_regclass('public.t_resume_asset') IS NOT NULL THEN
        IF NOT EXISTS (SELECT FROM pg_constraint WHERE conrelid='t_resume'::regclass AND conname='resume_material_required')
           OR (SELECT count(*) FROM t_menu WHERE (menu_id,api_perms) IN ((333,'application:preview'),(334,'application:download'))) <> 2 THEN
            RAISE EXCEPTION 'Incomplete resume upgrade';
        END IF;
        RETURN;
    END IF;
    IF EXISTS (SELECT FROM t_role_menu WHERE menu_id IN (333,334)) THEN
        RAISE EXCEPTION 'Review stale role grants';
    END IF;
    CREATE TABLE t_resume_asset (
        asset_id varchar(36) PRIMARY KEY,
        company_id bigint NOT NULL,
        opening_id bigint NOT NULL,
        assignment_id bigint NOT NULL,
        uploader_id bigint NOT NULL,
        original_name varchar(180) NOT NULL,
        pdf bytea NOT NULL CHECK (octet_length(pdf) BETWEEN 1 AND 10485760),
        extracted_text text NOT NULL,
        expires_at timestamptz NOT NULL DEFAULT (statement_timestamp() + interval '24 hours'),
        UNIQUE (company_id, asset_id),
        FOREIGN KEY (company_id, opening_id) REFERENCES t_opening(company_id, opening_id)
    );
    CREATE INDEX ix_resume_expiry ON t_resume_asset(expires_at);
    ALTER TABLE t_resume
        ADD COLUMN body_format varchar(8) NOT NULL DEFAULT 'PLAIN' CHECK (body_format IN ('PLAIN','MARKDOWN')),
        ADD COLUMN asset_id varchar(36) UNIQUE,
        ADD FOREIGN KEY (company_id, asset_id) REFERENCES t_resume_asset(company_id, asset_id),
        ALTER COLUMN resume_text DROP NOT NULL,
        ADD CONSTRAINT resume_material_required CHECK (resume_text IS NOT NULL OR asset_id IS NOT NULL);
    INSERT INTO t_menu VALUES (333, '预览简历原件', 3, 330, NULL, NULL, NULL, 1, 'application:preview', 'application:preview', NULL, 330, FALSE, NULL, FALSE, TRUE, FALSE, FALSE, 1, CURRENT_TIMESTAMP, 1, CURRENT_TIMESTAMP);
    INSERT INTO t_menu VALUES (334, '下载简历原件', 3, 330, NULL, NULL, NULL, 1, 'application:download', 'application:download', NULL, 330, FALSE, NULL, FALSE, TRUE, FALSE, FALSE, 1, CURRENT_TIMESTAMP, 1, CURRENT_TIMESTAMP);
END $$;
COMMIT;
