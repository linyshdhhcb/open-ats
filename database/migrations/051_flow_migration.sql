-- Apply offline. Pre-051 application versions cannot understand cross-revision visits.
BEGIN;
LOCK TABLE t_application,t_stage_visit,t_flow_revision IN SHARE ROW EXCLUSIVE MODE;

DO $$
DECLARE legacy_fk name;
BEGIN
    IF EXISTS (
        SELECT FROM t_application a LEFT JOIN t_stage_visit v ON v.company_id=a.company_id
            AND v.application_id=a.application_id AND v.exited_at IS NULL
        WHERE CASE WHEN a.terminal_at IS NOT NULL OR a.stage IN
            ('REJECTED','ARRIVED','OFFER_CLOSED','ELIMINATED','WITHDRAWN','CORRECTED')
          THEN v.visit_id IS NOT NULL
          ELSE v.stage IS DISTINCT FROM a.stage OR v.flow_version IS DISTINCT FROM a.flow_version END
    ) THEN RAISE EXCEPTION '051: inconsistent application/current visit'; END IF;
    IF NOT EXISTS (SELECT FROM pg_constraint WHERE conrelid='t_stage_visit'::regclass AND conname='fk_visit_flow') THEN
        ALTER TABLE t_stage_visit ADD CONSTRAINT fk_visit_flow FOREIGN KEY(company_id,flow_version)
            REFERENCES t_flow_revision(company_id,flow_version);
    END IF;
    -- Existing installations have both generated and explicitly named legacy constraints.
    FOR legacy_fk IN SELECT conname FROM pg_constraint WHERE conrelid='t_stage_visit'::regclass
            AND confrelid='t_application'::regclass AND contype='f'
            AND (SELECT array_agg(attname::text ORDER BY ord) FROM unnest(conkey) WITH ORDINALITY k(num,ord)
                JOIN pg_attribute ON attrelid=conrelid AND attnum=k.num)=ARRAY['company_id','application_id','flow_version']
    LOOP
        EXECUTE format('ALTER TABLE t_stage_visit DROP CONSTRAINT %I',legacy_fk);
    END LOOP;
END $$;

CREATE OR REPLACE FUNCTION openats_assert_current_visit() RETURNS trigger
LANGUAGE plpgsql SET search_path=pg_catalog,public AS $$
DECLARE
    company bigint;
    application bigint;
BEGIN
    IF TG_OP='UPDATE' AND (NEW.company_id,NEW.application_id) IS DISTINCT FROM (OLD.company_id,OLD.application_id)
        THEN RAISE EXCEPTION '051: visit ownership cannot change' USING ERRCODE='23514'; END IF;
    company := CASE WHEN TG_OP='DELETE' THEN OLD.company_id ELSE NEW.company_id END;
    application := CASE WHEN TG_OP='DELETE' THEN OLD.application_id ELSE NEW.application_id END;
    -- uq_current_visit enforces the upper bound. Check the final state after both sides have changed.
    IF EXISTS (
        SELECT FROM t_application a LEFT JOIN t_stage_visit v ON v.company_id=a.company_id
            AND v.application_id=a.application_id AND v.exited_at IS NULL
        WHERE a.company_id=company AND a.application_id=application AND
            CASE WHEN a.terminal_at IS NOT NULL OR a.stage IN
                ('REJECTED','ARRIVED','OFFER_CLOSED','ELIMINATED','WITHDRAWN','CORRECTED')
              THEN v.visit_id IS NOT NULL
              ELSE v.stage IS DISTINCT FROM a.stage OR v.flow_version IS DISTINCT FROM a.flow_version END
    ) THEN RAISE EXCEPTION '051: invalid current visit' USING ERRCODE='23514'; END IF;
    RETURN NULL;
END $$;

DROP TRIGGER IF EXISTS check_application_visit ON t_application;
CREATE CONSTRAINT TRIGGER check_application_visit AFTER INSERT OR UPDATE OF company_id,application_id,stage,flow_version,terminal_at
ON t_application DEFERRABLE INITIALLY DEFERRED FOR EACH ROW EXECUTE FUNCTION openats_assert_current_visit();
DROP TRIGGER IF EXISTS check_visit_application ON t_stage_visit;
CREATE CONSTRAINT TRIGGER check_visit_application AFTER INSERT OR UPDATE OR DELETE
ON t_stage_visit DEFERRABLE INITIALLY DEFERRED FOR EACH ROW EXECUTE FUNCTION openats_assert_current_visit();

CREATE TABLE IF NOT EXISTS t_flow_migration_item (
    item_id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    company_id bigint NOT NULL,
    opening_id bigint NOT NULL,
    application_id bigint NOT NULL,
    actor_id bigint NOT NULL,
    assignment_id bigint NOT NULL,
    operation varchar(16) NOT NULL CHECK(operation IN ('MIGRATE','REVERT')),
    request_id varchar(64) NOT NULL,
    batch_id uuid NOT NULL,
    preview_digest char(64) NOT NULL,
    request_digest char(64) NOT NULL,
    state_digest char(64) NOT NULL,
    source_flow integer NOT NULL,
    target_flow integer NOT NULL CHECK(target_flow<>source_flow),
    source_visit_id bigint NOT NULL,
    target_visit_id bigint NOT NULL CHECK(target_visit_id<>source_visit_id),
    version_before bigint NOT NULL,
    version_after bigint NOT NULL CHECK(version_after=version_before+1),
    reason varchar(200) NOT NULL CHECK(btrim(reason)<>''),
    changed_at timestamptz NOT NULL,
    work_started_at timestamptz NOT NULL,
    compensates bigint UNIQUE,
    CHECK ((operation='REVERT')=(compensates IS NOT NULL)),
    UNIQUE(company_id,batch_id,application_id),
    UNIQUE(company_id,actor_id,operation,request_id,application_id),
    UNIQUE(company_id,source_visit_id),
    UNIQUE(company_id,target_visit_id),
    UNIQUE(company_id,application_id,item_id),
    FOREIGN KEY(company_id,application_id,compensates) REFERENCES t_flow_migration_item(company_id,application_id,item_id),
    FOREIGN KEY(company_id,opening_id,application_id) REFERENCES t_application(company_id,opening_id,application_id),
    FOREIGN KEY(company_id,assignment_id,actor_id) REFERENCES t_recruiting_assignment(company_id,assignment_id,employee_id),
    FOREIGN KEY(company_id,source_flow) REFERENCES t_flow_revision(company_id,flow_version),
    FOREIGN KEY(company_id,target_flow) REFERENCES t_flow_revision(company_id,flow_version),
    FOREIGN KEY(company_id,application_id,source_visit_id) REFERENCES t_stage_visit(company_id,application_id,visit_id),
    FOREIGN KEY(company_id,application_id,target_visit_id) REFERENCES t_stage_visit(company_id,application_id,visit_id)
);
CREATE INDEX IF NOT EXISTS ix_flow_migration_application ON t_flow_migration_item(company_id,application_id,item_id DESC);

DO $$
DECLARE row record;
BEGIN
    FOR row IN SELECT * FROM (VALUES
        (404,'预览在途迁移','application:migrate'),
        (405,'执行在途迁移','application:migrateExecute'),
        (406,'回退在途迁移','application:migrateRevert')
    ) AS m(id,label,action) LOOP
        IF EXISTS (SELECT FROM t_role_menu WHERE menu_id=row.id)
            AND NOT EXISTS (SELECT FROM t_menu WHERE menu_id=row.id)
        THEN RAISE EXCEPTION '051: stale assignment for menu %',row.id; END IF;
        IF EXISTS (SELECT FROM t_menu WHERE (menu_id=row.id OR api_perms=row.action OR web_perms=row.action)
            AND (menu_id<>row.id OR parent_id IS DISTINCT FROM 340 OR menu_type<>3
            OR perms_type IS DISTINCT FROM 1 OR api_perms IS DISTINCT FROM row.action
            OR web_perms IS DISTINCT FROM row.action OR disabled_flag OR deleted_flag))
        THEN RAISE EXCEPTION '051: menu % conflicts with an existing action',row.id; END IF;
    END LOOP;
    IF (SELECT last_value FROM t_menu_menu_id_seq)<=406 THEN
        ALTER TABLE t_menu ALTER COLUMN menu_id RESTART WITH 407;
    END IF;
END $$;
INSERT INTO t_menu VALUES (404, '预览在途迁移', 3, 340, NULL, NULL, NULL, 1, 'application:migrate', 'application:migrate', NULL, 340, FALSE, NULL, FALSE, TRUE, FALSE, FALSE, 1, CURRENT_TIMESTAMP, 1, CURRENT_TIMESTAMP) ON CONFLICT (menu_id) DO NOTHING;
INSERT INTO t_menu VALUES (405, '执行在途迁移', 3, 340, NULL, NULL, NULL, 1, 'application:migrateExecute', 'application:migrateExecute', NULL, 340, FALSE, NULL, FALSE, TRUE, FALSE, FALSE, 1, CURRENT_TIMESTAMP, 1, CURRENT_TIMESTAMP) ON CONFLICT (menu_id) DO NOTHING;
INSERT INTO t_menu VALUES (406, '回退在途迁移', 3, 340, NULL, NULL, NULL, 1, 'application:migrateRevert', 'application:migrateRevert', NULL, 340, FALSE, NULL, FALSE, TRUE, FALSE, FALSE, 1, CURRENT_TIMESTAMP, 1, CURRENT_TIMESTAMP) ON CONFLICT (menu_id) DO NOTHING;
COMMIT;
