BEGIN;
LOCK TABLE t_config, t_menu, t_role_menu IN SHARE ROW EXCLUSIVE MODE;
DO $$
BEGIN
    IF (SELECT count(*) FROM t_config WHERE lower(btrim(config_key))='careers_site')>1 THEN
        RAISE EXCEPTION 'Duplicate careers_site settings require manual reconciliation';
    END IF;
    IF EXISTS (SELECT FROM t_config WHERE lower(btrim(config_key))='careers_site'
               AND (octet_length(config_value)>60000 OR NOT (config_value IS JSON OBJECT WITH UNIQUE KEYS))) THEN
        RAISE EXCEPTION 'Invalid careers_site settings require manual reconciliation';
    END IF;
    IF EXISTS (SELECT FROM t_menu WHERE (menu_id=400 OR api_perms='application:brand' OR web_perms='application:brand')
               AND (menu_id<>400 OR parent_id<>310 OR menu_type<>3 OR perms_type<>1 OR api_perms IS DISTINCT FROM 'application:brand'
                    OR web_perms IS DISTINCT FROM 'application:brand' OR disabled_flag OR deleted_flag)) THEN
        RAISE EXCEPTION 'Brand action conflict';
    END IF;
    IF NOT EXISTS (SELECT FROM t_menu WHERE menu_id=400) THEN
        IF EXISTS (SELECT FROM t_role_menu WHERE menu_id=400) THEN RAISE EXCEPTION 'Existing role grant for 400'; END IF;
        INSERT INTO t_menu VALUES (400, '发布官网品牌', 3, 310, NULL, NULL, NULL, 1, 'application:brand', 'application:brand', NULL, 310, FALSE, NULL, FALSE, TRUE, FALSE, FALSE, 1, CURRENT_TIMESTAMP, 1, CURRENT_TIMESTAMP);
    END IF;
END $$;
CREATE UNIQUE INDEX IF NOT EXISTS uq_careers_site ON t_config ((lower(btrim(config_key)))) WHERE lower(btrim(config_key))='careers_site';
COMMIT;
