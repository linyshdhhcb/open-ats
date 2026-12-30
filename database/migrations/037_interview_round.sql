BEGIN;
SET LOCAL search_path = public;
LOCK TABLE t_interview, t_interview_participation IN ACCESS EXCLUSIVE MODE;
DO $upgrade$
BEGIN
    IF EXISTS (SELECT FROM pg_constraint WHERE conrelid='t_interview'::regclass AND conname='uq_interview_round') THEN
        RETURN;
    END IF;
    IF EXISTS (SELECT FROM t_interview i LEFT JOIN t_interview_participation p USING(company_id,interview_id)
               GROUP BY i.interview_id HAVING count(p.participation_id) <> 1) THEN
        RAISE EXCEPTION 'An existing interview must have exactly one original participant';
    END IF;
    ALTER TABLE t_interview ADD COLUMN round_no integer NOT NULL DEFAULT 1 CHECK(round_no > 0),
        ADD COLUMN attendance varchar(12) NOT NULL DEFAULT 'PENDING', ADD COLUMN actual_at timestamptz,
        ADD COLUMN recorded_by bigint, ADD COLUMN recorded_at timestamptz;
    UPDATE t_interview i SET attendance=p.attendance,actual_at=p.actual_at,
        recorded_by=p.recorded_by,recorded_at=p.recorded_at
    FROM t_interview_participation p WHERE p.interview_id=i.interview_id;
    ALTER TABLE t_interview DROP CONSTRAINT uq_interview_visit,
        ADD CONSTRAINT uq_interview_round UNIQUE(company_id,application_id,visit_id,round_no),
        ADD CHECK ((attendance='PENDING' AND actual_at IS NULL AND recorded_by IS NULL AND recorded_at IS NULL)
            OR (attendance IN ('ABSENT','PRESENT') AND recorded_by IS NOT NULL AND recorded_at IS NOT NULL
                AND ((attendance='ABSENT' AND actual_at IS NULL) OR (attendance='PRESENT' AND actual_at IS NOT NULL))));
    ALTER TABLE t_interview_participation DROP CONSTRAINT t_interview_participation_interview_id_key,
        ADD UNIQUE(interview_id,interviewer_employee_id),
        ADD COLUMN participant_role varchar(12) NOT NULL DEFAULT 'SCORER' CHECK(participant_role IN ('SCORER','OBSERVER')),
        DROP COLUMN attendance, DROP COLUMN actual_at, DROP COLUMN recorded_by, DROP COLUMN recorded_at;
END
$upgrade$;
COMMIT;
