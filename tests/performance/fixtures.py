"""Synthetic data for a newly created preview database only."""


def publish(conn, total):
    existing = conn.execute("SELECT count(*) FROM t_opening_publication").fetchone()[0]
    conn.execute("""
        INSERT INTO t_opening(company_id,department_id,title,location,owner_employee_id,
            owner_assignment_id,seat_count,created_by,flow_revision_id)
        SELECT company_id,department_id,'Load job ' || n,location,owner_employee_id,
            owner_assignment_id,1,created_by,flow_revision_id
        FROM t_opening CROSS JOIN generate_series(%s::int,%s::int) n WHERE opening_id=1
    """, (existing+1,total))
    conn.execute("""
        INSERT INTO t_opening_period(company_id,opening_id,period_no,opened_at,owner_assignment_id,created_by,created_assignment_id)
        SELECT company_id,opening_id,1,now(),owner_assignment_id,created_by,owner_assignment_id
        FROM t_opening o WHERE title LIKE 'Load job %%' AND NOT EXISTS
            (SELECT 1 FROM t_opening_period p WHERE p.opening_id=o.opening_id)
    """)
    conn.execute("""
        INSERT INTO t_opening_jd_revision(company_id,opening_id,revision_no,body_format,responsibilities,
            requirements,created_by,created_assignment_id)
        SELECT company_id,opening_id,1,'MARKDOWN','Demo','Demo',created_by,owner_assignment_id
        FROM t_opening o WHERE title LIKE 'Load job %%' AND NOT EXISTS
            (SELECT 1 FROM t_opening_jd_revision r WHERE r.opening_id=o.opening_id)
    """)
    conn.execute("""
        INSERT INTO t_opening_publication(company_id,opening_id,period_id,revision_no,created_by,starts_at,ends_at,content)
        SELECT o.company_id,o.opening_id,p.period_id,1,o.created_by,now(),now()+interval '1 day',
            jsonb_set(sample.content,'{title}',to_jsonb(o.title))
        FROM t_opening o JOIN t_opening_period p USING(opening_id)
        CROSS JOIN t_opening_publication sample
        WHERE sample.opening_id=1 AND o.title LIKE 'Load job %%' AND NOT EXISTS
            (SELECT 1 FROM t_opening_publication live WHERE live.opening_id=o.opening_id)
    """)


def competing_applications(conn, opening):
    seat = conn.execute("""
        INSERT INTO t_opening_seat(company_id,opening_id,department_id,seat_no,location,owner_employee_id,
            owner_assignment_id,opened_at,target_date)
        SELECT company_id,opening_id,department_id,1,location,owner_employee_id,owner_assignment_id,now(),current_date+7
        FROM t_opening WHERE opening_id=%s RETURNING seat_id
    """, (opening,)).fetchone()[0]
    apps = conn.execute("""
        WITH versions AS (
            INSERT INTO t_resume(company_id,candidate_id,resume_version,name,email,resume_text,body_format,created_by)
            SELECT company_id,candidate_id,%s,name,email,resume_text,body_format,created_by
            FROM t_resume WHERE resume_id IN (1,2)
            RETURNING candidate_id,resume_id
        )
        INSERT INTO t_application(company_id,opening_id,candidate_id,resume_id,source_code,source_name,
            applied_date,precision,evidence_ref,created_by,assignment_id,stage,version)
        SELECT a.company_id,%s,a.candidate_id,v.resume_id,a.source_code,a.source_name,a.applied_date,a.precision,
            'performance fixture',a.created_by,a.assignment_id,'INTERVIEW',2
        FROM t_application a JOIN versions v USING(candidate_id) WHERE a.application_id IN (1,2)
        RETURNING application_id
    """, (opening,opening)).fetchall()
    visits = []
    for (app,) in apps:
        visit = conn.execute("""
            INSERT INTO t_stage_visit(company_id,application_id,stage,entered_at,entered_by,previous_stage)
            VALUES(1,%s,'INTERVIEW',now(),3,'SCREENING')
            RETURNING application_id,flow_version,visit_id
        """, (app,)).fetchone()
        visits.append(visit)
    return seat, visits


def verify_race(conn, seat, offers):
    rows = conn.execute("""
        SELECT o.status, a.stage, o.version, i.offer_id, s.offer_id
        FROM t_offer o JOIN t_application a USING(application_id)
        LEFT JOIN t_offer_issue i ON i.offer_id=o.offer_id
        LEFT JOIN t_seat_occupation s ON s.occupation_id=i.occupation_id AND s.released_at IS NULL AND s.seat_id=o.seat_id
        WHERE o.seat_id=%s AND o.offer_id=ANY(%s) ORDER BY o.status
    """, (seat, offers)).fetchall()
    occupations = conn.execute("SELECT count(*) FROM t_seat_occupation WHERE seat_id=%s AND released_at IS NULL", (seat,)).fetchone()[0]
    if (len(rows) != 2 or rows[0] != ('DRAFT','INTERVIEW',1,None,None)
            or rows[1][:3] != ('ISSUED','WAIT_RESPONSE',2)
            or rows[1][3] is None or rows[1][3] != rows[1][4] or occupations != 1):
        raise RuntimeError("Inconsistent drafts, application stages, issue receipt or seat occupation")
