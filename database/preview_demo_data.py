"""Fictional records for the disposable OpenATS preview."""

import psycopg


def populate_demo(db, business_actions, single_approval=False):
    """Populate only the new cluster created by the local preview launcher."""
    ids = {}
    manager = "OPENING_READ OPENING_REASSIGN OFFER_REASSIGN OPENING_REASSIGN_DISPOSITION".split()
    second = "OPENING_READ APPLICATION_READ RESUME_READ APPLICATION_REGISTER OFFER_READ OFFER_RELEASE OFFER_ARRIVAL APPLICATION_WITHDRAW OPENING_RESOLVE_DISPOSITION APPLICATION_CASE_READ APPLICATION_CASE_CREATE APPLICATION_CASE_DECISION APPLICATION_CORRECT APPLICATION_METRIC_ADJUST".split()
    hr = set(business_actions) - {
        "OPENING_REASSIGN",
        "OFFER_REASSIGN",
        "OPENING_REASSIGN_DISPOSITION",
        "INTERVIEW_RESULT",
    }
    assert len(hr) == 39
    with psycopg.connect(**db) as c, c.transaction():

        def one(query, *args):
            return c.execute(query, args).fetchone()[0]

        company_id = one(
            "INSERT INTO t_recruiting_company(approval_ref,company_name,created_by) VALUES('sample','Example',1) RETURNING company_id"
        )
        if company_id != 1:
            raise RuntimeError("Expected a fresh preview company")
        c.execute("INSERT INTO t_recruiting_department VALUES(1,1)")
        c.execute(
            "INSERT INTO t_recruiting_member SELECT 1,n,1 FROM generate_series(2,%s) n", (7 if single_approval else 6,)
        )
        for n, role, actions in [
            (2, "R02", ["MANAGE_ASSIGNMENTS"]),
            (3, "R04", hr),
            (4, "R03", manager),
            (5, "R04", second),
            (6, "R09", ["INTERVIEW_RESULT"]),
            *([(7, "R11", ["OFFER_APPROVE"])] if single_approval else []),
        ]:
            ids[n] = one(
                "INSERT INTO t_recruiting_assignment(company_id,employee_id,role_code,actions,fields,granted_by) VALUES(1,%s,%s,%s,%s,%s) RETURNING assignment_id",
                n,
                role,
                ",".join(sorted(actions)),
                "CONTACT,SALARY" if n == 3 else "SALARY" if n == 7 else "",
                1 if n == 2 else 2,
            )
        flow = one(
            "SELECT flow_revision_id FROM t_flow_revision WHERE company_id=1 AND flow_version=1"
        )
        for title, owner, seats in [
            ("数据分析师", 3, 2),
            ("产品经理", 3, 1),
            ("商业分析师", 5, 1),
        ]:
            job = one(
                """INSERT INTO t_opening(company_id,department_id,title,location,owner_employee_id,owner_assignment_id,seat_count,target_date,created_by,flow_revision_id)
                VALUES(1,1,%s,'上海',%s,%s,%s,current_date+30,3,%s) RETURNING opening_id""",
                title,
                owner,
                ids[owner],
                seats,
                flow,
            )
            c.execute(
                "INSERT INTO t_opening_period(company_id,opening_id,period_no,opened_at,owner_assignment_id,created_by,created_assignment_id) VALUES(1,%s,1,now()-interval '2 days',%s,3,%s)",
                (job, ids[owner], ids[3]),
            )
            for i in range(seats):
                c.execute(
                    """INSERT INTO t_opening_seat(company_id,opening_id,department_id,seat_no,location,owner_employee_id,owner_assignment_id,opened_at,target_date)
                     VALUES(1,%s,1,%s,'上海',%s,%s,now()-interval '2 days',current_date+30)""",
                    (job, i + 1, owner, ids[owner]),
                )
        for i, (name, job, skill) in enumerate(
            [
                ("林晓", 1, "SQL、Python、数据可视化"),
                ("陈宇", 1, "指标体系与用户分析"),
                ("周宁", 2, "产品规划与需求调研"),
                ("苏雨", 3, "运营分析与商业建模"),
            ],
            1,
        ):
            owner = 5 if job == 3 else 3
            email = f"demo{i}@example.invalid"
            cand = one(
                "INSERT INTO t_candidate(company_id,name,email,created_by) VALUES(1,%s,%s,%s) RETURNING candidate_id",
                name,
                email,
                owner,
            )
            resume = one(
                "INSERT INTO t_resume(company_id,candidate_id,resume_version,name,email,resume_text,body_format,created_by) VALUES(1,%s,1,%s,%s,%s,'MARKDOWN',%s) RETURNING resume_id",
                cand,
                name,
                email,
                f"# {name}\n\n## 经验\n\n- {skill}\n- 三年项目经验（虚构演示）",
                owner,
            )
            app = one(
                """INSERT INTO t_application(company_id,opening_id,candidate_id,resume_id,source_code,source_name,applied_date,precision,evidence_ref,created_by,assignment_id,stage,version)
                VALUES(1,%s,%s,%s,'EVENT','线下活动',current_date-1,'DATE',%s,%s,%s,%s,%s) RETURNING application_id""",
                job,
                cand,
                resume,
                f"DEMO-{i}",
                owner,
                ids[owner],
                "INTERVIEW" if i == 2 else "SCREENING",
                2 if i == 2 else 1,
            )
            visit = one(
                "INSERT INTO t_stage_visit(company_id,application_id,stage,entered_at,entered_by) VALUES(1,%s,'SCREENING',now()-interval '1 day',%s) RETURNING visit_id",
                app,
                owner,
            )
            if i == 2:
                c.execute(
                    "UPDATE t_stage_visit SET exited_at=now()-interval '3 hours',next_stage='INTERVIEW',exit_action='ADVANCE',exit_assignment_id=%s,exit_recorded_at=now()-interval '3 hours' WHERE visit_id=%s",
                    (ids[3], visit),
                )
                v = one(
                    "INSERT INTO t_stage_visit(company_id,application_id,stage,entered_at,entered_by,previous_stage) VALUES(1,%s,'INTERVIEW',now()-interval '3 hours',3,'SCREENING') RETURNING visit_id",
                    app,
                )
                meet = one(
                    """INSERT INTO t_interview(company_id,opening_id,department_id,application_id,starts_at,ends_at,zone_id,local_date,location,scheduled_by,scheduler_assignment_id,visit_id,attendance,actual_at,recorded_by,recorded_at)
                      VALUES(1,1,1,%s,now()-interval '2 hours',now()-interval '1 hour','Asia/Shanghai',((now()-interval '2 hours') AT TIME ZONE 'Asia/Shanghai')::date,'上海 · 会议室 A',3,%s,%s,'PRESENT',now()-interval '2 hours',3,now()) RETURNING interview_id""",
                    app,
                    ids[3],
                    v,
                )
                c.execute(
                    """INSERT INTO t_interview_participation(company_id,interview_id,interviewer_employee_id,interviewer_assignment_id,version)
                     VALUES(1,%s,6,%s,2)""",
                    (meet, ids[6]),
                )
        c.execute("""INSERT INTO t_opening_jd_revision(company_id,opening_id,revision_no,body_format,
                     responsibilities,requirements,created_by,created_assignment_id)
                     SELECT company_id,opening_id,1,'MARKDOWN','分析业务数据','熟悉 SQL',owner_employee_id,
                     owner_assignment_id FROM t_opening WHERE opening_id=1""")
        c.execute("UPDATE t_opening SET jd_revision_no=1 WHERE opening_id=1")
        c.execute("""INSERT INTO t_opening_publication(company_id,opening_id,period_id,revision_no,
                     created_by,starts_at,ends_at,content)
                     SELECT company_id,opening_id,period_id,1,3,now()-interval '1 hour',now()+interval '10 days',
                     '{"title":"数据分析师","englishTitle":"Data Analyst","description":"分析业务数据，熟悉 SQL",
                       "englishDescription":"Analyze business data using SQL","location":"上海","category":"SOCIAL",
                       "requiredFields":["EDUCATION"],"resumeOptional":true,"currency":"CNY","payPeriod":"MONTH"}'::jsonb
                     FROM t_opening_period WHERE opening_id=1""")
        expected = {"t_opening_publication": 1, "t_opening": 3, "t_application": 4, "t_interview": 1, "t_offer": 0}
        for table, count in expected.items():
            if one("SELECT count(*) FROM " + table) != count:
                raise RuntimeError(f"Unexpected sample count in {table}")
