"""Supply only disposable stores. Each assertion reads through another connection."""
import hashlib
import json
import os
import secrets
import sys
import tempfile
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "database"))
from verify_postgres import temporary_database, psycopg
import continuity as ops


class RecoveryTest(unittest.TestCase):
    def test_ordered_facts_and_delivery(self):
        with temporary_database() as opts, psycopg.connect(**opts) as db, psycopg.connect(**opts) as reader:
            def position():
                return reader.execute("SELECT version FROM t_recovery_change WHERE position=0").fetchone()[0]
            before = position()
            with self.assertRaises(ZeroDivisionError), db.transaction():
                db.execute("INSERT INTO t_role_employee(role_id,employee_id) VALUES (90001,90002)")
                _ = 1 / 0
            self.assertEqual(position(), before)
            db.execute("INSERT INTO t_role_employee(role_id,employee_id) VALUES (90001,90002)")
            db.execute("DELETE FROM t_role_employee WHERE role_id=90001")
            self.assertEqual(position(), before + 2)
            with tempfile.TemporaryDirectory() as tmp:
                base = Path(tmp)
                key = secrets.token_bytes(32)
                config = base / "deployment"
                config.write_bytes(b"isolated")
                store = base / "files"
                store.mkdir()
                db.execute("INSERT INTO t_file(folder_type,file_size,file_name,file_key,file_type) VALUES (1,4,'文件','test.bin','bin')")
                with self.assertRaises(ValueError):
                    ops.capture(db, store, config, base / "snapshot", key)
                (store / "test.bin").write_bytes(b"abcd")
                snap = base / "snapshot"
                manifest = ops.capture(db, store, config, snap, key)
                self.assertNotIn(b"isolated", snap.read_bytes())
                for secret in (key[:-1] + bytes([key[-1] ^ 1]), b""):
                    with self.assertRaises(ValueError):
                        ops.inspect(snap,secret,manifest["source"])
                self.assertEqual(ops.inspect(snap,key,manifest["source"])["position"], position())
                # Verify independent package checks as well as authenticated encryption.
                from unittest.mock import patch
                from types import SimpleNamespace
                with patch.object(ops.shutil,"disk_usage",return_value=SimpleNamespace(free=0)):
                    with self.assertRaisesRegex(ValueError,"capacity"):
                        ops.capture(db,store,config,base/"full",key)
                self.assertFalse((base/"full").exists())
                with self.assertRaisesRegex(ValueError,"overwrite"):
                    ops.capture(db,store,config,snap,key)
                original=ops.files
                def changed(*args):
                    yield from original(*args)
                    (store/"test.bin").write_bytes(b"efgh")
                with patch.object(ops,"files",changed):
                    with self.assertRaisesRegex(ValueError,"drift"):
                        ops.capture(db,store,config,base/"unstable",key)
                self.assertFalse((base/"unstable").exists())
                (store/"test.bin").write_bytes(b"abcd")
                with self.assertRaises(ValueError):
                    ops.inspect(snap,key,"other")
                bad = base / "damaged"
                bad.write_bytes(snap.read_bytes()[:-1] + bytes([snap.read_bytes()[-1] ^ 1]))
                with self.assertRaises(ValueError):
                    ops.inspect(bad,key,manifest["source"])
                db.execute("INSERT INTO t_role_employee(role_id,employee_id) VALUES (90001,90003)")
                db.execute("DELETE FROM t_role_employee WHERE role_id=90001")
                proof = ops.journal(db, key)
                self.assertEqual(ops.validate_journal(manifest,proof,key), position())
                conflicting=proof["events"]+[proof["events"][0].copy()]
                conflicting[-1][4]="CONFLICT"
                self.assertEqual(ops.validate_journal(manifest,dict(proof,events=proof["events"]*2),key),position())
                with self.assertRaisesRegex(ValueError,"diverge"):
                    ops.validate_journal(dict(manifest,ledger="0"*64),proof,key)
                for rows in [conflicting,proof["events"][:-1], proof["events"][:1]+proof["events"][2:]]:
                    with self.assertRaises(ValueError):
                        ops.validate_journal(manifest,dict(proof,events=rows),key)
                self.assertEqual(ops.validate_journal(manifest,dict(proof,events=proof["events"][::-1]),key), position())

    def test_closed_restore_and_business_delta(self):
        sys.path.insert(0,str(Path(__file__).parent))
        from baseline import sample, check_files
        import current
        with sample(owner_connection=True) as (opts,files), psycopg.connect(**opts) as db:
            root=files.parent
            config=root/"program-version"
            config.write_bytes(b"release=059")
            key=secrets.token_bytes(32)
            witness=secrets.token_bytes(32)
            base=root/"B"
            latest=root/"H"
            db.execute("""INSERT INTO t_portal_access(company_id,application_id,email,reference_hash,verified_at)
                          VALUES(1,8,'e@example.invalid',repeat('8',64),now())""")
            db.execute("""INSERT INTO t_portal_event(access_id,action,purpose,notice_version)
                          SELECT access_id,'GRANT','INTERVIEW_CONTACT','INTERVIEW-1'
                          FROM t_portal_access WHERE application_id=8""")
            db.execute("""INSERT INTO t_interview_invite_item(company_id,application_id,interview_id,schedule_version,
                       access_id,consent_id,actor_id,status,lease_until)
                       SELECT 1,8,1,n,p.access_id,e.event_id,3,'QUEUED',now()
                       FROM t_portal_access p JOIN t_portal_event e USING(access_id)
                       CROSS JOIN generate_series(1,5) n WHERE p.application_id=8""")
            # A pre-existing expired upload and an issued offer past its recorded deadline
            # must not be cleaned up or decided by the maintenance process.
            db.execute("""INSERT INTO t_resume_asset(asset_id,company_id,opening_id,assignment_id,uploader_id,
                            original_name,pdf,extracted_text,expires_at)
                    SELECT '00000000-0000-4000-8000-000000000099',company_id,opening_id,assignment_id,uploader_id,
                        'unbound.pdf',pdf,'',now()-interval '1 second' FROM t_resume_asset
                    WHERE asset_id='00000000-0000-4000-8000-000000000001'""")
            expired=db.execute("SELECT offer_id,issue_seq,state,deadline FROM t_offer_dispatch "
                "WHERE offer_id=2 AND deadline<now() ORDER BY issue_seq").fetchall()
            self.assertTrue(expired)
            self.assertEqual(db.execute("SELECT count(*) FROM t_resume_asset WHERE original_name='unbound.pdf'").fetchone(),(1,))
            db.execute("""UPDATE t_portal_access SET session_hash=repeat('1',64),session_until=now()+interval '1 hour',
                proof_hash=repeat('2',64),proof_until=now()+interval '10 minutes',
                pending_email='next@example.invalid',new_proof_hash=repeat('3',64) WHERE access_id=1""")
            db.execute("""INSERT INTO t_guest_access(access_id,company_id,publication_id,start_id,credential_hash,
                    session_hash,session_until,valid_until)
                SELECT access_id,company_id,publication_id,gen_random_uuid(),repeat('d',64),repeat('c',64),
                       now()+interval '20 minutes',now()+interval '2 days'
                FROM t_portal_access WHERE publication_id IS NOT NULL LIMIT 1""")
            self.assertEqual(db.execute("SELECT count(*) FROM t_guest_access").fetchone(),(1,))
            old_ref=db.execute("SELECT reference_hash FROM t_portal_access WHERE access_id=1").fetchone()[0]
            db.execute("UPDATE t_menu SET component='/authorization/menu/menu-list.vue', menu_name='Private Menu' WHERE menu_id=26")
            db.execute("""INSERT INTO t_team_item(company_id,opening_id,owner_assignment_id,actor_id,assignment_id,
                target_id,target_assignment_id,kind,body,request_id,digest)
                SELECT company_id,opening_id,owner_assignment_id,owner_employee_id,owner_assignment_id,
                  owner_employee_id,owner_assignment_id,'COMMENT','sample team record','fixture-team','sample'
                FROM t_opening WHERE opening_id=1""")
            m=ops.capture(db,files,config,base,key)
            db.execute("UPDATE t_employee SET disabled_flag=true WHERE employee_id=3")
            db.execute("DELETE FROM t_application_reader WHERE application_id=1")
            with db.transaction():
                db.execute("UPDATE t_opening SET title='新版',owner_employee_id=5,owner_assignment_id=5,version=version+1 WHERE opening_id=1")
                db.execute("""INSERT INTO t_opening_handoff(company_id,opening_id,previous_employee_id,previous_assignment_id,
                        new_employee_id,new_assignment_id,reason,changed_by,version)
                        SELECT 1,1,3,3,5,5,'handoff',4,version FROM t_opening WHERE opening_id=1""")
                db.execute("""UPDATE t_interview_invite_item SET status=CASE schedule_version
                      WHEN 1 THEN 'DELIVERED' WHEN 2 THEN 'UNKNOWN' WHEN 3 THEN 'SENDING'
                      WHEN 4 THEN 'CLAIMED' ELSE 'QUEUED' END""")
                db.execute("""INSERT INTO t_portal_event(access_id,action,purpose,notice_version)
                          SELECT access_id,'REVOKE','INTERVIEW_CONTACT','INTERVIEW-1'
                          FROM t_portal_access WHERE application_id=8""")
                db.execute("UPDATE t_resume SET privacy_state='ERASED',name=NULL,email=NULL,phone=NULL,resume_text=NULL WHERE resume_id=4")
                db.execute("UPDATE t_candidate SET privacy_state='ERASED',name=NULL,email=NULL,phone=NULL WHERE candidate_id=4")
                db.execute("UPDATE t_application SET privacy_state='ERASED' WHERE application_id=4")
                db.execute("""UPDATE t_stage_visit SET exited_at=now(),exit_recorded_at=now(),exit_action='ARRIVE',
                              exit_assignment_id=5,next_stage='ARRIVED' WHERE application_id=14 AND exited_at IS NULL""")
                db.execute("""UPDATE t_application SET stage='ARRIVED',version=version+1,terminal_at=now(),
                              terminal_recorded_at=now() WHERE application_id=14""")
                db.execute("UPDATE t_opening_seat SET status='FILLED' WHERE seat_id=3")
                db.execute("UPDATE t_onboarding SET actual_date=current_date,verified_by=5,verified_at=now() WHERE offer_id=3")
            with self.assertRaises(ValueError):
                ops.seal_cutoff(db,files,config,base,key,witness)
            ops.capture(db,files,config,latest,key)
            proof=ops.seal_cutoff(db,files,config,latest,key,witness)
            db.execute("CREATE DATABASE recovery_stage")
            with psycopg.connect(**dict(opts,dbname="recovery_stage")) as target:
                directory=root/"restored"
                def apply(image):
                    return ops.restore(target,directory,base,image,key,witness,proof,m["source"],"fixture_app")
                with self.assertRaises(ValueError):
                    apply(base)
                self.assertFalse(directory.exists())
                state=apply(latest)
                # Emulate shutdown immediately after commit but before the atomic directory switch.
                pending=directory.with_name(directory.name+".pending-"+state["digest"][:20])
                directory.rename(pending)
                self.assertEqual(state,apply(latest))
                self.assertTrue(directory.is_dir())
                self.assertEqual(state,apply(latest))
                with target.transaction(force_rollback=True):
                    target.execute("UPDATE t_employee SET disabled_flag=false WHERE employee_id=3")
                    with self.assertRaisesRegex(ValueError,"Target changed"):
                        apply(latest)
                self.assertEqual(state["status"],"ISOLATED")
                ops.verify_admission(target,directory,state,proof,witness)
                self.assertEqual(state["unknown"],2)
                self.assertEqual(target.execute("SELECT session_hash IS NULL AND revoked_at IS NOT NULL FROM t_guest_access").fetchall(),[(True,)])
                self.assertEqual(target.execute("SELECT body FROM t_team_item").fetchall(),[("sample team record",)])
                self.assertEqual(target.execute("SELECT count(*) FROM t_resume_asset WHERE original_name='unbound.pdf' "
                    "AND expires_at<now()").fetchone(),(1,))
                self.assertEqual(target.execute("SELECT offer_id,issue_seq,state,deadline FROM t_offer_dispatch "
                    "WHERE offer_id=2 AND deadline<now() ORDER BY issue_seq").fetchall(),expired)
                self.assertEqual(target.execute("""SELECT reference_hash<>%s,session_hash,proof_hash,pending_email,
                    new_proof_hash,account_id FROM t_portal_access WHERE access_id=1""",(old_ref,)).fetchone(),
                    (True,None,None,None,None,None))
                self.assertEqual(target.execute("select status from t_interview_invite_item order by schedule_version").fetchall(),
                    [(s,) for s in ("DELIVERED","UNKNOWN","UNKNOWN","INVALID","INVALID")])
                self.assertEqual(target.execute("SELECT count(*) FROM t_opening_seat WHERE status='FILLED'").fetchone(),(2,))
                self.assertEqual(target.execute("SELECT count(*) FROM t_onboarding WHERE actual_date IS NOT NULL").fetchone(),(2,))
                self.assertEqual(target.execute("SELECT owner_employee_id FROM t_opening WHERE opening_id=1").fetchone(),(5,))
                self.assertEqual(target.execute("SELECT name,email,resume_text,privacy_state FROM t_resume WHERE resume_id=4").fetchone(),
                                 (None,None,None,"ERASED"))
                self.assertEqual(target.execute("SELECT action FROM t_portal_event WHERE application_id=8 ORDER BY event_id DESC LIMIT 1").fetchone(),("REVOKE",))
                check_files(target,directory/"files")
                self.assertTrue(target.execute("SELECT disabled_flag FROM t_employee WHERE employee_id=3").fetchone()[0])
                self.assertEqual(target.execute("SELECT title FROM t_opening WHERE opening_id=1").fetchone()[0],"新版")
                self.assertEqual(target.execute("SELECT count(*) FROM t_application_reader WHERE application_id=1").fetchone()[0],0)
                self.assertEqual(target.execute("SELECT count(*) FROM t_portal_access WHERE session_hash IS NOT NULL").fetchone()[0],0)
                with self.assertRaises(ValueError):
                    ops.restore(target,root/"other",base,latest,key,witness,proof,m["source"],"fixture_app")
                self.assertEqual(target.execute("SELECT component FROM t_menu WHERE menu_id=26").fetchone(),
                                 ("/authorization/menu/menu-list.vue",))
                plan=current.menu_preview(target)
                with self.assertRaises(ValueError):
                    current.menu_apply(target,plan["digest"],stage=directory,cutoff=proof,witness=secrets.token_bytes(32))
                with self.assertRaises(ValueError):
                    current.menu_apply(target,plan["digest"],stage=directory,cutoff=proof,witness=None)
                current.menu_apply(target,plan["digest"],stage=directory,cutoff=proof,witness=witness)
                with self.assertRaisesRegex(ValueError,"Target changed"):
                    ops.verify_admission(target,directory,state,proof,witness)
                updated=json.loads((directory/"reconciliation.json").read_text("utf8"))
                ops.verify_admission(target,directory,updated,proof,witness)
                self.assertEqual(target.execute("SELECT component,menu_name FROM t_menu WHERE menu_id=26").fetchone(),
                                 ("/permission/menu/menu-list.vue","Private Menu"))
                self.assertEqual(updated["position"],state["position"])
                self.assertEqual(apply(latest),updated)

    def test_enterprise_round_trip(self):
        sys.path.insert(0,str(Path(__file__).parent))
        import baseline
        import uuid
        from unittest.mock import patch
        # A separate tenant is a hard stop. For the positive case, model its department inside A instead.
        synthetic=baseline.sample_sql().replace(",('v06-b','乙',1)","").replace("(2,3);","(1,3);")
        synthetic=synthetic.replace("WHEN 3 THEN 2 ELSE 1","WHEN 3 THEN 1 ELSE 1")
        synthetic=synthetic.replace("WHEN 16 THEN 2 ELSE 1","WHEN 16 THEN 1 ELSE 1")
        synthetic=synthetic.replace("WHEN n=18 THEN 2 ELSE 1","WHEN n=18 THEN 1 ELSE 1")
        synthetic=synthetic.replace("(2,3,'隔离岗'","(1,3,'隔离岗'")
        with patch.object(baseline,"sample_sql",return_value=synthetic), \
                baseline.sample(owner_connection=True) as (opts,files), psycopg.connect(**opts) as db:
            root=files.parent
            key,witness=secrets.token_bytes(32),secrets.token_bytes(32)
            db.execute("""INSERT INTO t_team_item(company_id,opening_id,owner_assignment_id,actor_id,assignment_id,
                target_id,target_assignment_id,kind,request_id,digest)
                SELECT company_id,opening_id,owner_assignment_id,owner_employee_id,owner_assignment_id,
                  owner_employee_id,owner_assignment_id,'FOLLOW','fixture-follow','sample'
                FROM t_opening WHERE opening_id=1""")
            db.execute("UPDATE t_employee SET login_pwd='NEVER_EXPORTED' WHERE employee_id=3")
            db.execute("UPDATE t_employee SET disabled_flag=true WHERE employee_id=5")
            db.execute("""UPDATE t_portal_access SET review_state='PENDING',review_version=1,review_actor=3,
                          review_owner=3,review_until=now()+interval '1 hour',review_email='pending-review@example.invalid',
                          review_ticket_hash=repeat('d',64) WHERE access_id=1""")
            db.execute("UPDATE t_portal_account SET personal_hash=repeat('c',64),session_hash=repeat('a',64),session_until=now()+interval '1 hour' WHERE account_id=1")
            db.execute("""UPDATE t_recruiting_assignment SET actions='TRANSFER_EXPORT',department_id=NULL,
                    valid_until=now()+interval '1 hour' WHERE assignment_id=3""")
            def request(database=db,actor=3):
                package=str(uuid.uuid4())
                database.execute("""INSERT INTO t_transfer_batch(package_id,direction,source,company_id,actor_id,assignment_id,
                            recipient,scope,purpose,request_id,valid_until,position,status)
                    SELECT %s,'EXPORT',source,1,%s,%s,'receiver','COMPANY_WITH_ORIGINALS','OFFLINE_RELOCATION',%s,
                           now()+interval '20 minutes',version,'REQUESTED' FROM t_recovery_change WHERE position=0""",
                    (package,actor,actor,package))
                return package
            policy=root/"approval.json"
            grant=dict(approvalRef="v06-a",companyName="甲",departmentIds=[1,2,3],memberEmployeeIds=[3],
                       transferEmployeeIds=[3],transferRecipient="receiver",actions=["TRANSFER_EXPORT"],
                       fields=["CONTACT","SALARY"])
            policy.write_bytes(ops.canonical({"recruiting":{"approvals":[grant]}}))
            package=request()
            with self.assertRaises(ValueError):
                ops.capture(db,files,policy,root/"denied",key,package)
            self.assertFalse((root/"denied").exists())
            db.execute("INSERT INTO t_role_menu(role_id,menu_id) VALUES (3,430)")
            package=request()
            path=root/(package+".oats")
            approved=policy.read_bytes()
            policy.write_bytes(ops.canonical({"recruiting":{"approvals":[dict(grant,transferRecipient="other")]}}))
            with self.assertRaisesRegex(ValueError,"approval"):
                ops.capture(db,files,policy,path,key,package)
            self.assertFalse(path.exists())
            policy.write_bytes(approved)
            info=ops.capture(db,files,policy,path,key,package)
            _,data=ops.unpack(path,key,info["source"])
            self.assertNotIn(b"NEVER_EXPORTED",data["tables/t_employee.copy"])
            self.assertNotIn(b"a"*64,data["tables/t_portal_account.copy"])
            self.assertNotIn(b"c"*64,data["tables/t_portal_account.copy"])
            self.assertNotIn(b"d"*64,data["tables/t_portal_access.copy"])
            self.assertNotIn(b"pending-review",data["tables/t_portal_access.copy"])
            self.assertIn(b"INVALID",data["tables/t_portal_access.copy"])
            self.assertNotIn("tables/t_password_log.copy",data)
            self.assertNotIn("tables/t_guest_access.copy",data)
            with self.assertRaises(ValueError):
                ops.capture(db,files,policy,root/"duplicate",key,package)
            with self.assertRaises(ValueError):
                ops.seal_cutoff(db,files,policy,path,key,witness)
            db.execute("""UPDATE t_transfer_batch SET status='CLAIMED' WHERE package_id=%s""",(package,))
            with self.assertRaises(ValueError):
                ops.seal_cutoff(db,files,policy,path,key,witness)
            db.execute("""UPDATE t_transfer_batch SET status='DELIVERED',delivered_at=now()
                          WHERE package_id=%s""",(package,))
            ops.seal_cutoff(db,files,policy,path,key,witness)
            # B may be retained only as history. Anchor the later removal and opt-out in H,
            # have a distinct R03 deliver H, then re-export only after explicit target mapping.
            previous=path
            db.execute("UPDATE t_resume SET privacy_state='ERASED',name=NULL,email=NULL,phone=NULL,resume_text=NULL WHERE resume_id=4")
            db.execute("UPDATE t_candidate SET privacy_state='ERASED',name=NULL,email=NULL,phone=NULL WHERE candidate_id=4")
            db.execute("UPDATE t_application SET privacy_state='ERASED' WHERE application_id=4")
            db.execute("INSERT INTO t_portal_event(access_id,action,purpose,notice_version) VALUES(1,'REVOKE','INTERVIEW_CONTACT','INTERVIEW-1')")
            db.execute("DELETE FROM t_role_menu WHERE role_id=3 AND menu_id=430")
            db.execute("INSERT INTO t_role_menu(role_id,menu_id) VALUES(4,430)")
            db.execute("""UPDATE t_recruiting_assignment SET actions='TRANSFER_EXPORT',department_id=NULL,
                    valid_until=now()+interval '1 hour' WHERE assignment_id=4""")
            grant.update(memberEmployeeIds=[4],managerEmployeeIds=[4],transferEmployeeIds=[4])
            policy.write_bytes(ops.canonical({"recruiting":{"approvals":[grant]}}))
            package=request(db,4)
            path=root/(package+".oats")
            info=ops.capture(db,files,policy,path,key,package)
            db.execute("UPDATE t_transfer_batch SET status='DELIVERED',delivered_at=now() WHERE package_id=%s",(package,))
            proof=ops.seal_cutoff(db,files,policy,path,key,witness)
            with self.assertRaisesRegex(ValueError,"delta"):
                ops.reconcile(previous,previous,key,witness,proof,info["source"])
            db.execute("CREATE DATABASE portable_stage")
            with psycopg.connect(**dict(opts,dbname="portable_stage")) as target:
                directory=root/"new"
                self.assertEqual(ops.preflight(target,path,key,info["source"],"fixture_app")["kind"],"enterprise")
                self.assertIsNone(target.execute("SELECT to_regclass('t_employee')").fetchone()[0])
                # The authenticated envelope alone does not establish relational validity.
                # Independently submit malformed typed rows to the transactional loader.
                _,rows=ops.unpack(path,key,info["source"])
                for table,column,invalid in [("t_application","candidate_id",b"9999999"),
                        ("t_application","applied_date",b"2030-02-30"),
                        ("t_offer_content","amount",b"not-an-amount"),
                        ("t_stage_visit","flow_version",b"9999999"),
                        ("t_opening","opening_id",None)]:
                    name="tables/"+table+".copy"
                    keys=ops.fields(table,ops.inventory()[table],True)
                    first,tail=rows[name].split(b"\n",1)
                    parts=first.split(b"\t")
                    if invalid is None:
                        changed=first+b"\n"+rows[name]
                    else:
                        parts[keys.index(column)]=invalid
                        changed=b"\t".join(parts)+b"\n"+tail
                    with self.subTest(table=table,column=column):
                        with self.assertRaises(psycopg.Error),target.transaction(force_rollback=True):
                            ops.restore_data(target,info,dict(rows,**{name:changed}),"fixture_app")
                        self.assertIsNone(target.execute("SELECT to_regclass('t_application')").fetchone()[0])
                ops.restore(target,directory,previous,path,key,witness,proof,info["source"],"fixture_app")
                baseline.check_files(target,directory/"files")
                self.assertEqual(target.execute("SELECT count(*) FROM t_application").fetchone(),(18,))
                self.assertEqual(target.execute("SELECT count(*) FROM t_application_reader").fetchone(),(0,))
                self.assertEqual(target.execute("SELECT count(*) FROM t_team_item WHERE closed_at IS NOT NULL").fetchone(),(1,))
                self.assertEqual(target.execute("SELECT status FROM t_transfer_batch WHERE direction='EXPORT' AND package_id=%s",
                                 (package,)).fetchone(),("DELIVERED",))
                self.assertEqual(target.execute("SELECT count(*) FROM t_employee WHERE NOT disabled_flag").fetchone(),(0,))
                self.assertEqual(target.execute("SELECT count(*) FROM t_role_employee").fetchone(),(0,))
                passphrase=secrets.token_hex(16)+"!3Za"
                with self.assertRaises(ValueError):
                    ops.rebind(target,info["source"],package,3,"v06-4",1,"new-owner",passphrase)
                ops.rebind(target,info["source"],package,3,"v06-3",1,"new-owner",passphrase)
                self.assertEqual(target.execute("SELECT employee_id FROM t_employee WHERE NOT disabled_flag").fetchall(),[(3,)])
                self.assertEqual(target.execute("SELECT count(*) FROM t_recruiting_assignment "
                    "WHERE employee_id=3 AND (valid_until IS NULL OR valid_until>now())").fetchone(),(0,))
                self.assertEqual(target.execute("SELECT count(*) FROM t_role_employee").fetchone(),(0,))
                for employee in (1,5):
                    with self.assertRaises(ValueError):
                        ops.rebind(target,info["source"],package,employee,"v06-"+str(employee),1,"wrong",passphrase)
                ops.rebind(target,info["source"],package,1,"v06-1",1,"operator",passphrase,local_admin=True)
                self.assertEqual(target.execute("SELECT employee_id FROM t_employee WHERE administrator_flag").fetchall(),[(1,)])
                self.assertEqual(target.execute("SELECT count(*) FROM t_transfer_batch WHERE direction='IMPORT'").fetchone(),(1,))
                self.assertEqual(target.execute("SELECT privacy_state FROM t_application WHERE application_id=4").fetchone(),("ERASED",))
                with self.assertRaisesRegex(ValueError,"assignment"):
                    ops.rebind(target,info["source"],package,4,"v06-4",1,"manager",passphrase,assignments=[3])
                ops.rebind(target,info["source"],package,4,"v06-4",1,"manager",passphrase,assignments=[4])
                target.execute("INSERT INTO t_role(role_id,role_name,role_code) VALUES(4,'Mapped','mapped')")
                target.execute("INSERT INTO t_role_employee(role_id,employee_id) VALUES(4,4)")
                target.execute("INSERT INTO t_role_menu(role_id,menu_id) VALUES(4,430)")
                onward=request(target,4)
                export=root/"onward.oats"
                ops.capture(target,directory/"files",policy,export,key,onward)
                _,reexport=ops.unpack(export,key,info["source"])
                self.assertNotIn("# 手录".encode(),reexport["tables/t_resume.copy"])
                self.assertIn("# 手录".encode(),data["tables/t_resume.copy"])
                self.assertNotIn(b"NEVER_EXPORTED",reexport["tables/t_employee.copy"])
                self.assertEqual(target.execute("SELECT action FROM t_portal_event WHERE application_id=1 "
                    "AND purpose='INTERVIEW_CONTACT' ORDER BY event_id DESC LIMIT 1").fetchone(),("REVOKE",))
                self.assertTrue(target.execute("SELECT nextval('t_candidate_candidate_id_seq')>max(candidate_id) FROM t_candidate").fetchone()[0])

    def test_reject_ambiguous_or_unreviewed_package_structure(self):
        import io
        import json
        from zipfile import ZipFile
        from cryptography.hazmat.primitives.ciphers.aead import AESGCM
        key=secrets.token_bytes(32)
        source="reviewed"
        with tempfile.TemporaryDirectory() as tmp:
            path=Path(tmp)/"test.oats"
            for name in ("../unrelated","/absolute","bad\\\\key","https://example.invalid/unavailable","new-table"):
                with self.subTest(path=name):
                    buf=io.BytesIO()
                    with ZipFile(buf,"w") as z:
                        z.writestr("manifest.json",json.dumps(dict(source=source,schema=59,format=1,kind="enterprise")))
                        z.writestr(name,b"fixture")
                    nonce=secrets.token_bytes(12)
                    path.write_bytes(ops.MAGIC+nonce+AESGCM(key).encrypt(nonce,buf.getvalue(),ops.MAGIC))
                    with self.assertRaises(ValueError):
                        ops.inspect(path,key,source)
            buf=io.BytesIO()
            with ZipFile(buf,"w") as z:
                z.writestr("manifest.json","{}")
                with self.assertWarnsRegex(UserWarning,"Duplicate name"):
                    z.writestr("manifest.json","{}")
            nonce=secrets.token_bytes(12)
            path.write_bytes(ops.MAGIC+nonce+AESGCM(key).encrypt(nonce,buf.getvalue(),ops.MAGIC))
            with self.assertRaisesRegex(ValueError,"Unsafe archive entry"):
                ops.inspect(path,key,source)
            self.assertEqual(list(Path(tmp).iterdir()),[path])
