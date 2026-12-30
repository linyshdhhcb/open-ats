BEGIN;
CREATE TABLE IF NOT EXISTS t_transfer_batch (
    package_id uuid NOT NULL,
    direction varchar(8) NOT NULL CHECK (direction IN ('EXPORT','IMPORT')),
    source uuid NOT NULL,
    company_id bigint NOT NULL REFERENCES t_recruiting_company,
    actor_id bigint NOT NULL,
    assignment_id bigint NOT NULL,
    recipient varchar(64) NOT NULL,
    scope varchar(32) NOT NULL CHECK (scope='COMPANY_WITH_ORIGINALS'),
    purpose varchar(24) NOT NULL CHECK (purpose='OFFLINE_RELOCATION'),
    format_version int NOT NULL DEFAULT 1,
    request_id varchar(64) NOT NULL,
    valid_until timestamptz NOT NULL,
    position bigint NOT NULL,
    digest char(64),
    status varchar(16) NOT NULL CHECK (status IN ('REQUESTED','READY','CLAIMED','DELIVERED','REVOKED','ISOLATED')),
    created_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    delivered_at timestamptz,
    PRIMARY KEY(source,direction,package_id),
    UNIQUE(company_id,actor_id,direction,request_id),
    FOREIGN KEY(company_id,assignment_id,actor_id) REFERENCES t_recruiting_assignment(company_id,assignment_id,employee_id),
    CHECK (status NOT IN ('READY','CLAIMED','DELIVERED','ISOLATED') OR digest IS NOT NULL)
);
CREATE OR REPLACE FUNCTION openats_transfer_allowed() RETURNS boolean
LANGUAGE sql STABLE SET search_path=pg_catalog,public AS $allowed$
    SELECT (SELECT count(*) FROM t_recruiting_company)=1 AND NOT EXISTS(
        SELECT 1 FROM t_application WHERE privacy_state='RESTRICTED'
        UNION ALL SELECT 1 FROM t_candidate WHERE privacy_state='RESTRICTED'
        UNION ALL SELECT 1 FROM t_portal_access WHERE privacy_state='RESTRICTED'
        UNION ALL SELECT 1 FROM t_resume WHERE privacy_state='RESTRICTED'
        UNION ALL SELECT 1 FROM (
            SELECT DISTINCT ON (r.company_id,r.application_id,r.purpose) e.result
            FROM t_privacy_event e JOIN t_privacy_request r USING(company_id,request_id)
            WHERE e.object_type='PURPOSE'
            ORDER BY r.company_id,r.application_id,r.purpose,e.event_id DESC
        ) current_usage WHERE result='RESTRICTED'
    )
$allowed$;
CREATE INDEX IF NOT EXISTS ix_transfer_actor ON t_transfer_batch(company_id,actor_id,created_at DESC);
DO $$
BEGIN
    IF coalesce(pg_sequence_last_value('t_menu_menu_id_seq'::regclass),0)<431 THEN
        ALTER TABLE t_menu ALTER COLUMN menu_id RESTART WITH 431;
    END IF;
    IF EXISTS (SELECT FROM t_menu WHERE (menu_id=430 OR api_perms='recruiting:transfer' OR web_perms='recruiting:transfer')
               AND (menu_id<>430 OR parent_id<>310 OR menu_type<>3 OR perms_type<>1 OR api_perms IS DISTINCT FROM 'recruiting:transfer'
                    OR web_perms IS DISTINCT FROM 'recruiting:transfer' OR disabled_flag OR deleted_flag)) THEN
        RAISE EXCEPTION 'Transfer action conflict';
    END IF;
    IF NOT EXISTS (SELECT FROM t_menu WHERE menu_id=430) THEN
        IF EXISTS (SELECT FROM t_role_menu WHERE menu_id=430) THEN RAISE EXCEPTION 'Existing role grant for 430'; END IF;
        INSERT INTO t_menu VALUES (430, '企业迁出', 3, 310, NULL, NULL, NULL, 1, 'recruiting:transfer', 'recruiting:transfer', NULL, 310, FALSE, NULL, FALSE, TRUE, FALSE, FALSE, 1, CURRENT_TIMESTAMP, 1, CURRENT_TIMESTAMP);
    END IF;
END $$;
COMMIT;
