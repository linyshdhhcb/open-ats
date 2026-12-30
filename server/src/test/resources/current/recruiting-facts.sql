-- Current. One aggregate per company with openings in the isolated recruitment fixture.
WITH handoffs AS (
    SELECT h.*,
           row_number() OVER chain + 1 AS expected_version,
           lag(new_assignment_id) OVER chain AS last_assignment,
           lag(new_employee_id) OVER chain AS last_employee
    FROM t_opening_handoff h
    WINDOW chain AS (PARTITION BY company_id, opening_id ORDER BY version)
), owner_check AS (
    SELECT o.company_id, o.opening_id,
           count(h.handoff_id) <> o.version - 1
           OR coalesce(bool_or(
               h.version <> h.expected_version
               OR (h.expected_version > 2 AND
                   (h.previous_assignment_id, h.previous_employee_id)
                   IS DISTINCT FROM (h.last_assignment, h.last_employee))
               OR (h.version = o.version AND
                   (h.new_assignment_id, h.new_employee_id)
                   IS DISTINCT FROM (o.owner_assignment_id, o.owner_employee_id))
           ), false)
           OR EXISTS (
               SELECT 1 FROM t_opening_seat s
               WHERE s.company_id = o.company_id AND s.opening_id = o.opening_id
                 AND (s.owner_assignment_id, s.owner_employee_id)
                     IS DISTINCT FROM (o.owner_assignment_id, o.owner_employee_id)
           ) AS invalid
    FROM t_opening o
    LEFT JOIN handoffs h USING (company_id, opening_id)
    GROUP BY o.company_id, o.opening_id
), visit_summary AS (
    SELECT a.company_id, a.application_id, a.opening_id, a.stage, a.flow_version,
           count(v.visit_id) AS total,
           count(v.visit_id) FILTER (WHERE v.flow_version <> 1 OR v.stage NOT IN
               ('SCREENING','INTERVIEW','WAIT_RESPONSE','PENDING_ARRIVAL')) AS invalid,
           count(v.visit_id) FILTER (WHERE v.exited_at IS NULL) AS active,
           count(v.visit_id) FILTER (WHERE v.exited_at IS NULL AND v.stage = a.stage) AS matching,
           count(v.visit_id) FILTER (WHERE v.stage = 'INTERVIEW') AS interview_visits
    FROM t_application a
    LEFT JOIN t_stage_visit v USING (company_id, application_id)
    GROUP BY a.company_id, a.application_id
), application_check AS (
    SELECT v.company_id, v.application_id,
           v.flow_version <> 1 OR v.invalid > 0 OR v.total = 0
           OR CASE
               WHEN v.stage IN ('REJECTED','ARRIVED') THEN v.active <> 0
               WHEN v.stage IN ('SCREENING','INTERVIEW','WAIT_RESPONSE','PENDING_ARRIVAL')
                   THEN v.active <> 1 OR v.matching <> 1
               ELSE true
           END AS invalid
    FROM visit_summary v
), targets AS (
    SELECT company_id, opening_id, application_id, 'INTERVIEW' AS kind FROM t_interview
    UNION ALL
    SELECT company_id, opening_id, application_id, 'OFFER' FROM t_offer
), target_check AS (
    SELECT t.company_id, t.application_id, t.kind,
           v.application_id IS NULL OR v.flow_version <> 1
               OR v.invalid > 0 OR v.interview_visits <> 1 AS invalid
    FROM targets t
    LEFT JOIN visit_summary v USING (company_id, opening_id, application_id)
), target_counts AS (
    SELECT company_id, application_id,
           count(*) FILTER (WHERE kind = 'INTERVIEW') AS interviews,
           count(*) FILTER (WHERE kind = 'OFFER') AS offers,
           count(*) FILTER (WHERE kind = 'INTERVIEW' AND invalid) AS interview_errors,
           count(*) FILTER (WHERE kind = 'OFFER' AND invalid) AS offer_errors
    FROM target_check
    GROUP BY company_id, application_id
), totals AS (
    SELECT company_id, count(*) AS openings, count(*) FILTER (WHERE invalid) AS owner_errors
    FROM owner_check GROUP BY company_id
), results AS (
    SELECT o.company_id, o.openings, count(a.application_id) AS applications,
           coalesce(sum(t.interviews), 0)::bigint AS interviews,
           coalesce(sum(t.offers), 0)::bigint AS offers,
           count(*) FILTER (WHERE t.offers > 1) AS multi_offer_apps,
           o.owner_errors, count(*) FILTER (WHERE a.invalid) AS flow_errors,
           coalesce(sum(t.interview_errors), 0)::bigint AS interview_errors,
           coalesce(sum(t.offer_errors), 0)::bigint AS offer_errors
    FROM totals o
    LEFT JOIN application_check a USING (company_id)
    LEFT JOIN target_counts t USING (company_id, application_id)
    GROUP BY o.company_id, o.openings, o.owner_errors
)
SELECT results.*, owner_errors + flow_errors + interview_errors + offer_errors AS mapping_errors
FROM results ORDER BY company_id
