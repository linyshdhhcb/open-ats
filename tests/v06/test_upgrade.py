"""Offline upgrade and pre-open rollback rehearsal on the frozen 048 fixture."""
from pathlib import Path
import sys
import secrets
import tempfile
import json
import unittest
from unittest.mock import patch

HERE = Path(__file__).parent.resolve()
sys.path[:0]=[str(HERE),str(HERE.parents[1]/"database")]
from baseline import sample, check_files
from verify_postgres import psycopg, snapshot, recovery_tool, temporary_database
import upgrade


class UpgradeTest(unittest.TestCase):
    def test_056_blank_baseline_matches_the_migrated_contract(self):
        with tempfile.TemporaryDirectory() as root, temporary_database(owner_connection=True) as opts, psycopg.connect(**opts) as db:
            store=Path(root)
            self.assertEqual(upgrade.preflight(db,store,role="fixture_app"),56)
            self.assertEqual(upgrade.apply(db,store,"fixture_app"),56)
            self.assertEqual(upgrade.rollback_plan(db,False,store=store,role="fixture_app"),"FORWARD_ONLY")

    def test_048_interruption_and_rollback(self):
        with sample(owner_connection=True) as (opts,files), psycopg.connect(**opts) as db:
            before=snapshot(db)
            rollback=files.parent/"old.dump"
            recovery_tool(opts,"pg_dump","-Fc","-d","openats","-f",rollback)
            self.assertEqual(upgrade.preflight(db,files),48)
            web=files.parent/"web"
            asset=web/"careers/team.png"
            asset.parent.mkdir(parents=True)
            asset.write_bytes(b"\x89PNG\r\n\x1a\n"+bytes(5*1024*1024))
            with self.assertRaisesRegex(ValueError,"oversized"):
                upgrade.brand(db,web=web)
            asset.write_bytes(b"not an image")
            with self.assertRaisesRegex(ValueError,"Invalid"):
                upgrade.brand(db,web=web)
            asset.write_bytes((HERE.parents[1]/"web/public/careers/team.png").read_bytes())
            upgrade.brand(db,web=web)
            with db.transaction(force_rollback=True):
                db.execute("INSERT INTO t_config(config_id,config_key,config_name,config_value) VALUES (98765,'Careers_Site','custom','{}')")
                with self.assertRaisesRegex(ValueError,"Duplicate"):
                    upgrade.preflight(db,files)
            for bad in ("{","{\"hero\":\"https://unapproved.invalid/x.png\"}","{\"name\":\"a\",\"name\":\"b\"}"):
                with db.transaction(force_rollback=True):
                    db.execute("UPDATE t_config SET config_value=%s WHERE config_key='careers_site'",(bad,))
                    with self.assertRaises(ValueError):
                        upgrade.preflight(db,files)
            with db.transaction(force_rollback=True):
                db.execute("INSERT INTO t_role_menu(role_menu_id,role_id,menu_id) VALUES (98765,9,430)")
                with self.assertRaisesRegex(ValueError,"grant"):
                    upgrade.preflight(db,files)
            admission=files.parent/"ADMISSION"
            admission.write_bytes(b"ISOLATED\n")
            witness=secrets.token_bytes(32)
            manifest=files.parent/"048.json"
            proof=upgrade.Seal(manifest,rollback,witness,admission)
            with self.assertRaisesRegex(ValueError,"snapshot"):
                upgrade.apply(db,files,"fixture_app")
            upgrade.seal(db,files,"fixture_app",proof)
            pristine=manifest.read_bytes()

            def plan(evidence=proof):
                return upgrade.rollback_plan(db,opened=False,store=files,role="fixture_app",proof=evidence)

            self.assertEqual(plan(),"RESTORE_SEALED_SET")
            self.assertEqual(plan(None),"FORWARD_ONLY")
            self.assertEqual(plan(upgrade.Seal(manifest,rollback,secrets.token_bytes(32),admission)),"FORWARD_ONLY")
            with self.assertRaises(ValueError):
                upgrade.seal(db,files,"fixture_app",proof)
            with db.transaction(force_rollback=True):
                db.execute("INSERT INTO t_menu SELECT 9998,menu_name,menu_type,parent_id,sort,path,component,perms_type,"
                           "'privacy:policy','privacy:policy',icon,context_menu_id,frame_flag,frame_url,cache_flag,"
                           "visible_flag,disabled_flag,deleted_flag,create_user_id,create_time,update_user_id,update_time "
                           "FROM t_menu WHERE menu_id=330")
                with self.assertRaisesRegex(ValueError,"collision"):
                    upgrade.preflight(db,files)
            for change in ("DROP INDEX uq_current_visit",
                           "ALTER TABLE t_stage_visit DROP CONSTRAINT ck_visit_exit_evidence",
                           "ALTER TABLE t_recruiting_company DISABLE TRIGGER seed_company_flow",
                           "ALTER TABLE t_application ALTER COLUMN flow_version DROP NOT NULL",
                           "REVOKE SELECT ON t_application FROM fixture_app"):
                with self.subTest(change=change), db.transaction(force_rollback=True):
                    db.execute(change)
                    with self.assertRaises(ValueError):
                        upgrade.preflight(db,files,role="fixture_app")
            with db.transaction(force_rollback=True):
                db.execute("UPDATE t_opening SET title='changed after seal' WHERE opening_id=1")
                with self.assertRaises(ValueError):
                    upgrade.apply(db,files,"fixture_app",proof=proof)
                self.assertEqual(plan(),"FORWARD_ONLY")
            with db.transaction(force_rollback=True):
                db.execute("UPDATE t_recruiting_assignment SET actions='PRIVACY_DOWNLOAD' WHERE assignment_id=2")
                with self.assertRaisesRegex(ValueError,"assignment"):
                    upgrade.preflight(db,files)
            # The third SQL file fails after earlier DDL. No partial schema may survive.
            original=upgrade.script
            with patch.object(upgrade,"script",side_effect=lambda n: "SELECT 1/0;" if n==51 else original(n)):
                with self.assertRaises(psycopg.errors.DivisionByZero):
                    upgrade.apply(db,files,"fixture_app",proof=proof)
            self.assertIsNone(db.execute("SELECT to_regclass('t_form_revision')").fetchone()[0])
            self.assertEqual(snapshot(db)["columns"],before["columns"])
            check_files(db,files)
            def changed(n):
                extra="UPDATE t_opening SET title='unapproved' WHERE opening_id=1;" if n==54 else ""
                return original(n)+"\n"+extra
            with patch.object(upgrade,"script",side_effect=changed):
                with self.assertRaisesRegex(ValueError,"Legacy data changed"):
                    upgrade.apply(db,files,"fixture_app",proof=proof)
            self.assertEqual(plan(),"RESTORE_SEALED_SET")
            db.execute("CREATE DATABASE rollback_048")
            recovery_tool(opts,"pg_restore","--exit-on-error","--single-transaction","-d","rollback_048",rollback)
            with psycopg.connect(**dict(opts,dbname="rollback_048")) as old:
                self.assertEqual(upgrade.preflight(old,files),48)
                upgrade.check_restored(old,files,"fixture_app",proof)
                self.assertEqual(snapshot(old),before)
                check_files(old,files)
            upgrade.apply(db,files,"fixture_app",proof=proof)
            installed=snapshot(db)
            upgrade.apply(db,files,"fixture_app",proof=proof)
            self.assertEqual(installed,snapshot(db))
            self.assertEqual(upgrade.preflight(db,files),56)
            self.assertEqual(upgrade.rollback_plan(db,opened=True),"FORWARD_ONLY")
            self.assertEqual(plan(),"RESTORE_SEALED_SET")
            for change in ("UPDATE t_opening SET title='changed' WHERE opening_id=1",
                           "UPDATE t_config SET config_value='{}' WHERE config_key='careers_site'",
                           "UPDATE t_offer SET version=version+1 WHERE offer_id=1",
                           "UPDATE t_employee SET disabled_flag=true WHERE employee_id=3",
                           "UPDATE t_portal_intake SET form_answers='{\"test\":1}'",
                           "DELETE FROM t_recovery_change WHERE position>0"):
                with self.subTest(change=change), db.transaction(force_rollback=True):
                    db.execute(change)
                    self.assertEqual(plan(),"FORWARD_ONLY")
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
                           "REVOKE INSERT ON t_privacy_event FROM fixture_app"):
                with self.subTest(change=change), db.transaction(force_rollback=True):
                    db.execute(change)
                    with self.assertRaises(ValueError):
                        upgrade.apply(db,files,"fixture_app",proof=proof)
            for role in ("fixture_owner","missing_role"):
                with self.assertRaises(ValueError):
                    upgrade.apply(db,files,role,proof=proof)
            local=files/"v06/local.txt"
            original=local.read_bytes()
            local.write_bytes(bytes(len(original)))
            self.assertEqual(plan(),"FORWARD_ONLY")
            local.write_bytes(original)
            body=json.loads(pristine)
            body["record"]["role"]="other"
            manifest.write_text(json.dumps(body))
            self.assertEqual(plan(),"FORWARD_ONLY")
            manifest.write_bytes(pristine)
            self.assertEqual(plan(),"RESTORE_SEALED_SET")
            post=upgrade.post_path(proof)
            installed_record=post.read_bytes()
            post.write_bytes(pristine)
            self.assertEqual(plan(),"FORWARD_ONLY")
            post.write_bytes(installed_record)
            image=rollback.read_bytes()
            rollback.write_bytes(b"wrong backup")
            self.assertEqual(plan(),"FORWARD_ONLY")
            rollback.write_bytes(image)
            self.assertEqual(plan(),"RESTORE_SEALED_SET")
            # Three real new facts after the gate opened. The old application cannot
            # understand historical flow visits or the permanent erasure state.
            with db.transaction():
                db.execute("""UPDATE t_opening SET flow_revision_id=(SELECT flow_revision_id FROM t_flow_revision
                           WHERE company_id=1 AND flow_version=3), version=version+1 WHERE opening_id=1""")
                db.execute("""UPDATE t_stage_visit SET exited_at=now(),exit_action='MIGRATE',exit_recorded_at=now(),
                           exit_assignment_id=3,next_stage='SCREENING' WHERE visit_id=51""")
                db.execute("UPDATE t_application SET flow_version=3,version=version+1 WHERE application_id=5")
                db.execute("""INSERT INTO t_stage_visit(company_id,application_id,flow_version,stage,entered_at,
                           recorded_at,entered_by,previous_stage) VALUES(1,5,3,'SCREENING',now(),now(),3,'SCREENING')""")
                db.execute("""UPDATE t_offer_review SET status='APPROVED',task_version=task_version+1
                           WHERE offer_id=1 AND status='PENDING'""")
                db.execute("""INSERT INTO t_offer_review_event(offer_id,round_no,task_version,actor_id,request_id,
                           reviewer_assignment,reason,decision) VALUES(1,1,2,7,'approve-final',7,'V60','APPROVED')""")
                db.execute("""UPDATE t_resume SET privacy_state='ERASED',name=NULL,email=NULL,
                           phone=NULL,resume_text=NULL WHERE resume_id=4""")
                db.execute("UPDATE t_candidate SET privacy_state='ERASED',name=NULL,email=NULL,phone=NULL WHERE candidate_id=4")
                db.execute("UPDATE t_application SET privacy_state='ERASED' WHERE application_id=4")
            self.assertEqual(plan(),"FORWARD_ONLY")
            admission.write_bytes(b"OPEN")
            self.assertEqual(plan(),"FORWARD_ONLY")
            admission.write_bytes(b"ISOLATED\n")
            self.assertEqual(plan(),"FORWARD_ONLY")
            self.assertEqual(upgrade.apply(db,files,"fixture_app"),56)
            self.assertEqual(db.execute("SELECT count(DISTINCT flow_version) FROM t_stage_visit WHERE application_id=5").fetchone(),(2,))
            self.assertEqual(db.execute("SELECT status FROM t_offer_review WHERE offer_id=1").fetchone(),("APPROVED",))
            self.assertEqual(db.execute("SELECT privacy_state,name,email FROM t_candidate WHERE candidate_id=4").fetchone(),("ERASED",None,None))
            check_files(db,files)


if __name__=="__main__":
    unittest.main()
