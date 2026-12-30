BEGIN;
SET LOCAL search_path = public;
ALTER TABLE t_interview ADD COLUMN IF NOT EXISTS arrangement_version bigint NOT NULL DEFAULT 1 CHECK(arrangement_version > 0),
    ADD COLUMN IF NOT EXISTS revised_at timestamptz,
    ADD COLUMN IF NOT EXISTS cancelled_at timestamptz,
    ADD COLUMN IF NOT EXISTS handling_assignment_id bigint;
DO $$
BEGIN
    IF NOT EXISTS (SELECT FROM pg_constraint WHERE conrelid='t_interview'::regclass AND conname='fk_interview_handler') THEN
        ALTER TABLE t_interview ADD CONSTRAINT fk_interview_handler FOREIGN KEY(company_id,handling_assignment_id)
            REFERENCES t_recruiting_assignment(company_id,assignment_id);
    END IF;
END $$;
ALTER TABLE t_interview_option ADD COLUMN IF NOT EXISTS retired boolean NOT NULL DEFAULT false;
ALTER TABLE t_interview_option DROP CONSTRAINT IF EXISTS t_interview_option_interview_id_starts_at_key;
CREATE UNIQUE INDEX IF NOT EXISTS uq_current_option_time ON t_interview_option(interview_id,starts_at) WHERE NOT retired;
DROP INDEX IF EXISTS uq_selected_option;
CREATE UNIQUE INDEX uq_selected_option ON t_interview_option(interview_id) WHERE selected_at IS NOT NULL AND NOT retired;
COMMIT;
