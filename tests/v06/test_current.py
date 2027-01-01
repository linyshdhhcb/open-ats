"""Check the supported 058 contract independently from its installer and menu correction code."""
import json
from pathlib import Path
import sys
import tempfile
import unittest

ROOT=Path(__file__).resolve().parents[2]
sys.path.insert(0,str(ROOT/"database"))
from verify_postgres import temporary_database, psycopg
import continuity
import current

# Retain the independent inventory of component paths published in the first 058 builds.
PREVIOUS={
    26:"/authorization/menu/menu-list.vue", 76:"/authorization/role/role-list.vue",
    81:"/audit/operate-log/operate-log-list.vue", 109:"/settings/config/config-list.vue",
    110:"/settings/dict/dict-list.vue", 143:"/identity/login-log/login-log-list.vue",
    206:"/operations/heartbeat/heartbeat-list.vue", 214:"/identity/login-fail/login-fail-list.vue",
    250:"/settings/security-policy/security-policy.vue",
}


class CurrentDatabaseTest(unittest.TestCase):
    def test_schema_and_runtime_permissions(self):
        with temporary_database(owner_connection=True) as opts, psycopg.connect(**opts) as db:
            current.check_schema(db)
            current.check_role(db,"fixture_app")
            self.assertEqual(continuity.MAGIC,b"OpenATS-058-v1\0")
            self.assertEqual(continuity.SCHEMA,58)
            metadata=continuity.dictionary(db)
            self.assertEqual({name:len(entries) for name,entries in metadata.items()},
                             {"columns":1158,"constraints":686,"indexes":261,"triggers":56})
            # An existing signed 058 restore compares exact generated names and order too.
            ordered={name:sorted(entries) for name,entries in metadata.items()}
            self.assertEqual(continuity.digest(continuity.canonical(ordered)),
                             "8af474dd589a46714dbad6bc3804d52ce790d3069d593f6e70c70be19c2af5a9")
            self.assertEqual(continuity.sequences(db)["t_menu_menu_id_seq"],["t_menu","menu_id",431,False])
            self.assertEqual(continuity.head(db)[1],1)
            self.assertEqual(db.execute("SELECT object_type,operation,object_key->>'menu_id' FROM t_recovery_change WHERE position=1").fetchone(),
                             ("t_menu","INSERT","430"))
            for role in ("fixture_owner","missing_role"):
                with self.assertRaises(ValueError):
                    current.check_role(db,role)
            for change in ("ALTER TABLE t_application DISABLE TRIGGER recovery_fact",
                           "DROP TRIGGER check_visit_application ON t_stage_visit",
                           "ALTER TABLE t_stage_visit DROP CONSTRAINT fk_visit_flow",
                           "ALTER TABLE t_privacy_request DROP CONSTRAINT fk_privacy_rule",
                           "DROP INDEX uq_live_retention",
                           "DROP FUNCTION openats_transfer_allowed()",
                           "ALTER TABLE t_transfer_batch DROP CONSTRAINT t_transfer_batch_status_check",
                           "ALTER TABLE t_transfer_batch ALTER COLUMN recipient TYPE varchar(65)",
                           "CREATE OR REPLACE FUNCTION openats_transfer_allowed() RETURNS boolean LANGUAGE sql AS $$ SELECT true $$",
                           "UPDATE t_menu SET web_perms='unsupported' WHERE menu_id=430",
                           "UPDATE t_menu SET disabled_flag=true WHERE menu_id=413",
                           "REVOKE INSERT ON t_privacy_event FROM fixture_app",
                           "REVOKE SELECT ON v_flow_node FROM fixture_app",
                           "REVOKE USAGE ON SEQUENCE t_menu_menu_id_seq FROM fixture_app",
                           "REVOKE EXECUTE ON FUNCTION openats_transfer_allowed() FROM PUBLIC",
                           "DELETE FROM t_recovery_change WHERE position=1",
                           "DROP TABLE t_transfer_batch"):
                with self.subTest(change=change), db.transaction(force_rollback=True):
                    db.execute(change)
                    with self.assertRaises(ValueError):
                        current.check_schema(db)
                        current.check_role(db,"fixture_app")

    def test_menu_preview_is_read_only_and_application_is_atomic(self):
        with temporary_database(owner_connection=True) as opts, psycopg.connect(**opts) as db:
            def rows():
                return db.execute("SELECT menu_id,component FROM t_menu WHERE menu_id=ANY(%s) ORDER BY 1",
                                  (list(PREVIOUS),)).fetchall()
            pristine=rows()
            self.assertEqual(len(pristine),9)
            for ident,name in pristine:
                self.assertNotEqual(PREVIOUS[ident],name)
                self.assertTrue((ROOT/"web/src/views"/name.lstrip("/")).is_file(),name)
            self.assertEqual(current.menu_preview(db)["changes"],[])
            with db.transaction(), db.cursor() as cursor:
                cursor.executemany("UPDATE t_menu SET component=%s WHERE menu_id=%s",[(v,k) for k,v in PREVIOUS.items()])
                db.execute("UPDATE t_menu SET menu_name='Custom',icon='TeamOutlined',sort=812 WHERE menu_id=26")
                db.execute("INSERT INTO t_role_menu(role_id,menu_id) VALUES(6123,26)")
            before=continuity.head(db)
            plan=current.menu_preview(db)
            self.assertEqual(len(plan["changes"]),9)
            self.assertEqual(continuity.head(db),before)
            self.assertEqual(rows(),list(PREVIOUS.items()))
            with self.assertRaisesRegex(ValueError,"preview"):
                current.menu_apply(db,"0"*64)
            for conflict in ("UPDATE t_menu SET component='/custom.vue' WHERE menu_id=214",
                             "UPDATE t_menu SET parent_id=7 WHERE menu_id=26",
                             "UPDATE t_menu SET menu_type=3 WHERE menu_id=81",
                             "UPDATE t_menu SET path='/custom' WHERE menu_id=206",
                             "UPDATE t_menu SET path='/menu/list' WHERE menu_id=46",
                             "DELETE FROM t_menu WHERE menu_id=109"):
                with self.subTest(conflict=conflict), db.transaction(force_rollback=True):
                    db.execute(conflict)
                    unchanged=rows()
                    with self.assertRaises(ValueError):
                        current.menu_preview(db)
                    with self.assertRaises(ValueError):
                        current.menu_apply(db,plan["digest"])
                    self.assertEqual(rows(),unchanged)
            current.menu_apply(db,plan["digest"])
            self.assertEqual(rows(),pristine)
            self.assertEqual(continuity.head(db)[1],before[1]+9)
            self.assertEqual(db.execute("SELECT menu_name,icon,sort FROM t_menu WHERE menu_id=26").fetchone(),
                             ("Custom","TeamOutlined",812))
            self.assertEqual(db.execute("SELECT role_id,menu_id FROM t_role_menu").fetchall(),[(6123,26)])
            now=continuity.head(db)
            current.menu_apply(db,plan["digest"])
            self.assertEqual(continuity.head(db),now)

    def test_brand_validation(self):
        with tempfile.TemporaryDirectory() as tmp, temporary_database(owner_connection=True) as opts, psycopg.connect(**opts) as db:
            web=Path(tmp)
            asset=web/"careers/team.png"
            asset.parent.mkdir()
            db.execute("UPDATE t_config SET config_value=%s WHERE config_key='careers_site'",
                       (json.dumps({"hero":"/careers/team.png"}),))
            asset.write_bytes(b"\x89PNG\r\n\x1a\n"+bytes(5*1024*1024))
            with self.assertRaisesRegex(ValueError,"oversized"):
                current.brand(db,web=web)
            asset.write_bytes(b"not an image")
            with self.assertRaisesRegex(ValueError,"Invalid"):
                current.brand(db,web=web)
            asset.write_bytes((ROOT/"web/public/careers/team.png").read_bytes())
            current.brand(db,web=web)
            for bad in ("{",'{"hero":"https://unapproved.invalid/x.png"}','{"name":"a","name":"b"}'):
                with db.transaction(force_rollback=True):
                    db.execute("UPDATE t_config SET config_value=%s WHERE config_key='careers_site'",(bad,))
                    with self.assertRaises(ValueError):
                        current.brand(db,web=web)


if __name__=="__main__":
    unittest.main()
