-- PostgreSQL 16. Install the six definitions, never infer new grants from existing write buttons.
-- Deliberately abort on customized IDs, stale assignments, duplicate codes or missing parents.
BEGIN;
SET LOCAL lock_timeout = '5s';
LOCK TABLE t_menu, t_role_menu IN SHARE ROW EXCLUSIVE MODE;

DO $migration$
DECLARE
    button record;
BEGIN
    FOR button IN SELECT * FROM (VALUES
        (270, 26, '查询菜单', 'system:menu:query'),
        (271, 76, '查询角色', 'system:role:query'),
        (272, 76, '查看角色功能权限', 'system:role:menu:query'),
        (273, 76, '查看角色数据范围', 'system:role:dataScope:query'),
        (274, 76, '查看角色成员', 'system:role:employee:query'),
        (275, 46, '查看员工角色', 'system:employee:role:query')
    ) AS buttons(id, parent, label, code) LOOP
        IF NOT EXISTS (SELECT 1 FROM t_menu WHERE menu_id = button.parent AND menu_type = 2 AND NOT deleted_flag)
           OR EXISTS (
               SELECT 1 FROM t_menu
               WHERE menu_id <> button.id
                 AND (api_perms = button.code OR web_perms = button.code
                      OR (parent_id = button.parent AND menu_name = button.label AND NOT deleted_flag))
           ) THEN
            RAISE EXCEPTION 'Review menu parent or conflicting permission for %', button.code;
        END IF;

        IF EXISTS (SELECT 1 FROM t_menu WHERE menu_id = button.id AND menu_type = 3
                   AND parent_id = button.parent AND perms_type = 1
                   AND api_perms = button.code AND web_perms = button.code
                   AND visible_flag AND NOT disabled_flag AND NOT deleted_flag) THEN
            CONTINUE;
        END IF;
        IF EXISTS (SELECT 1 FROM t_menu WHERE menu_id = button.id OR parent_id = button.id)
           OR EXISTS (SELECT 1 FROM t_role_menu WHERE menu_id = button.id) THEN
            RAISE EXCEPTION 'Review conflicting menu ID or retained grant for %', button.id;
        END IF;
        INSERT INTO t_menu (menu_id, menu_name, menu_type, parent_id, perms_type,
                            api_perms, web_perms, context_menu_id, create_user_id, update_user_id)
        VALUES (button.id, button.label, 3, button.parent, 1, button.code, button.code,
                CASE WHEN button.parent = 26 THEN 26 END, 1, 1);
    END LOOP;
END
$migration$;

COMMIT;
