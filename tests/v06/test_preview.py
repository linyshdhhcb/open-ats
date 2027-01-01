"""Preview fixtures use the current catalog and independent policy expectations, with no running app."""
import json
from pathlib import Path
import secrets
import sys
import unittest
from unittest.mock import patch

import psycopg

ROOT=Path(__file__).resolve().parents[2]
sys.path.insert(0,str(ROOT/"scripts"))
import preview


class GovernanceDemoTest(unittest.TestCase):
    def test_governance_flag_without_fictional_records_never_starts_services(self):
        with patch.object(preview,"temporary_database") as start, self.assertRaisesRegex(ValueError,"demo-data"):
            preview.run(secrets.token_hex(16),True,governance_demo=True)
        start.assert_not_called()

    def test_standard_demo_keeps_original_scope(self):
        self.check_profile(False,False)

    def test_governance_profile_and_independent_reviewer(self):
        self.check_profile(True,True)

    def check_profile(self,governance,single):
        with preview.temporary_database() as opts:
            settings={}
            preview.seed(opts,"Qw1!"+secrets.token_hex(16),settings,True,single,governance_demo=governance)
            preview.populate_demo(opts,preview.BUSINESS,single,governance_demo=governance)
            service=json.loads(settings["SPRING_APPLICATION_JSON"])["openats"]
            approval,=service["recruiting"]["approvals"]
            rule,=service["offer"]["rules"]
            self.assertEqual(rule["approvalMode"],"SINGLE" if single else "EXEMPT")
            self.assertEqual(approval["managerEmployeeIds"],[4])
            self.assertEqual(approval.get("privacyEmployeeIds",[]),[4] if governance else [])
            self.assertEqual(approval.get("approverEmployeeIds",[]),[7] if single else [])
            self.assertEqual(approval.get("transferEmployeeIds",[]),[])
            catalog=json.loads((ROOT/"contracts/recruiting.json").read_text("utf8"))
            allowed={item["code"]:item["roles"] for group in catalog["groups"] for item in group["actions"]}
            config={item["code"] for item in catalog["management"]["configuration"]}
            self.assertEqual(len(approval["actions"]),len(set(approval["actions"])))
            self.assertEqual(set(approval["configActions"]),config if governance else
                {"TEMPLATE_QUERY","TEMPLATE_SAVE","FLOW_READ","FLOW_EDIT","FLOW_PUBLISH","FLOW_RETIRE"})
            self.assertTrue(set(approval["actions"])<=allowed.keys())
            self.assertFalse(set(approval["actions"]) & {"PRIVACY_EXECUTE","PRIVACY_DOWNLOAD","PRIVACY_POLICY","TRANSFER_EXPORT"})
            with psycopg.connect(**opts) as db:
                menus={}
                for person,menu in db.execute("""SELECT re.employee_id,m.menu_id FROM t_role_menu m
                        JOIN t_role_employee re USING(role_id) WHERE menu_id>=400"""):
                    menus.setdefault(person,set()).add(menu)
                expected={2:{400,401,402,403},3:{404,405,406,410,411},4:{410,411,412,413}}
                self.assertEqual(menus,expected if governance else {})
                grants=db.execute("SELECT employee_id,role_code,actions,fields FROM t_recruiting_assignment").fetchall()
                self.assertEqual(len(grants),5+int(single))
                for person,role,actions,fields in grants:
                    if role=="R02":
                        self.assertEqual((person,actions,fields),(2,"MANAGE_ASSIGNMENTS",""))
                        continue
                    actions=set(actions.split(","))
                    self.assertTrue(actions<=set(approval["actions"]))
                    self.assertTrue(all(role in allowed[a] for a in actions))
                    self.assertTrue(set(filter(None,fields.split(",")))<=set(catalog["roles"][role]["fields"]))
                    self.assertEqual("TEAM_COLLABORATE" in actions,governance and person in (3,4,5))
                    extras={a for a in actions if a.startswith(("PRIVACY_","APPLICATION_MIGRATE"))}
                    current={3:{"APPLICATION_MIGRATE","APPLICATION_MIGRATE_REVERT","PRIVACY_REGISTER"},
                             4:{"PRIVACY_REGISTER","PRIVACY_ASSIGN","PRIVACY_REVIEW"}}
                    self.assertEqual(extras,current.get(person,set()) if governance else set())
                forms=db.execute("""SELECT kind,code,revision,version,status,definition,created_by,published_by
                    FROM t_form_revision ORDER BY kind""").fetchall()
                self.assertEqual(len(forms),2 if governance else 0)
                for kind,code,revision,version,status,definition,author,publisher in forms:
                    self.assertEqual(code,"SOCIAL" if kind=="APPLICATION" else "DEFAULT")
                    self.assertEqual((revision,version,status,author,publisher),(1,2,"PUBLISHED",2,2))
                    if kind=="APPLICATION":
                        self.assertEqual(set(definition["notice"]),{"zh_CN","zh_TW","en_US"})
                    self.assertTrue(definition["fields"])
                    for field in definition["fields"]:
                        self.assertEqual(set(field["label"]),{"zh_CN","zh_TW","en_US"})
                self.assertEqual(db.execute("""SELECT count(*) FROM t_opening_publication p JOIN t_form_revision r
                        USING(company_id,form_revision_id) WHERE r.kind='APPLICATION' AND r.code=p.content->>'category'""").fetchone(),(int(governance),))
                self.assertEqual(db.execute("""SELECT count(*) FROM t_interview i JOIN t_form_revision r
                        USING(company_id,form_revision_id) WHERE r.kind='INTERVIEW'""").fetchone(),(int(governance),))
                self.assertEqual(db.execute("SELECT count(*) FROM t_candidate").fetchone(),(4,))
                self.assertEqual(db.execute("SELECT count(*) FROM t_retention_rule").fetchone(),(0,))
                self.assertEqual(db.execute("SELECT count(*) FROM t_transfer_batch").fetchone(),(0,))
                self.assertEqual(db.execute("SELECT count(*) FROM t_interview_invite_item").fetchone(),(0,))
                with self.assertRaises(RuntimeError):
                    preview.populate_demo(opts,preview.BUSINESS,single,governance_demo=governance)


if __name__=="__main__":
    unittest.main()
