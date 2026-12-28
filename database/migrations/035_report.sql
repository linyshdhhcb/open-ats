BEGIN;
SET LOCAL search_path=public;
SET LOCAL lock_timeout='5s';
DO $migration$
BEGIN
    IF to_regclass('public.t_report_snapshot') IS NOT NULL THEN
        IF to_regclass('public.idx_report_history') IS NULL
           OR (SELECT count(*) FROM t_menu WHERE NOT deleted_flag AND
             ((menu_id=314 AND path='/report') OR (menu_id=315 AND api_perms='report:query')
              OR (menu_id=316 AND api_perms='report:detail') OR (menu_id=317 AND api_perms='report:publish')))<>4 THEN
            RAISE EXCEPTION 'Incomplete report schema';
        END IF;
        RETURN;
    END IF;
    IF EXISTS(SELECT FROM t_role_menu WHERE menu_id BETWEEN 314 AND 317) THEN
        RAISE EXCEPTION 'Review residual report grants';
    END IF;
CREATE TABLE t_report_snapshot (
    snapshot_id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    company_id bigint NOT NULL REFERENCES t_recruiting_company,
    actor_id bigint NOT NULL REFERENCES t_employee,
    scope_key text NOT NULL,
    start_date date NOT NULL,
    end_date date NOT NULL CHECK(end_date>=start_date),
    rule_version integer NOT NULL CHECK(rule_version>0),
    cutoff timestamptz NOT NULL,
    result jsonb NOT NULL CHECK(jsonb_typeof(result)='object')
);
CREATE INDEX idx_report_history ON t_report_snapshot(company_id,actor_id,start_date,end_date,snapshot_id DESC);
INSERT INTO t_menu VALUES (314, '招聘统计', 2, 50, 48, '/report', '/application/report.vue', 1, NULL, NULL, 'BarChartOutlined', NULL, FALSE, NULL, FALSE, TRUE, FALSE, FALSE, 1, CURRENT_TIMESTAMP, 1, CURRENT_TIMESTAMP);
INSERT INTO t_menu VALUES (315, '查看招聘汇总', 3, 314, NULL, NULL, NULL, 1, 'report:query', 'report:query', NULL, 314, FALSE, NULL, FALSE, TRUE, FALSE, FALSE, 1, CURRENT_TIMESTAMP, 1, CURRENT_TIMESTAMP);
INSERT INTO t_menu VALUES (316, '下钻招聘明细', 3, 314, NULL, NULL, NULL, 1, 'report:detail', 'report:detail', NULL, 314, FALSE, NULL, FALSE, TRUE, FALSE, FALSE, 1, CURRENT_TIMESTAMP, 1, CURRENT_TIMESTAMP);
INSERT INTO t_menu VALUES (317, '发布统计快照', 3, 314, NULL, NULL, NULL, 1, 'report:publish', 'report:publish', NULL, 314, FALSE, NULL, FALSE, TRUE, FALSE, FALSE, 1, CURRENT_TIMESTAMP, 1, CURRENT_TIMESTAMP);
END;
$migration$;
COMMIT;
