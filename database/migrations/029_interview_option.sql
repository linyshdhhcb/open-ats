BEGIN;
SET LOCAL search_path = public;
CREATE TABLE IF NOT EXISTS t_interview_option (
    option_id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    interview_id bigint NOT NULL REFERENCES t_interview ON DELETE CASCADE,
    starts_at timestamptz NOT NULL,
    selected_at timestamptz,
    UNIQUE(interview_id,starts_at)
);
CREATE UNIQUE INDEX IF NOT EXISTS uq_selected_option ON t_interview_option(interview_id) WHERE selected_at IS NOT NULL;
COMMIT;
