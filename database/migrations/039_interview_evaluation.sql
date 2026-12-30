BEGIN;
SET LOCAL search_path = public;
-- A null score identifies a historical, author-only conclusion. Never infer a score from old prose.
ALTER TABLE t_interview_evaluation
    ADD COLUMN IF NOT EXISTS score smallint CHECK (score BETWEEN 1 AND 5),
    ADD COLUMN IF NOT EXISTS private_note varchar(1000)
        CHECK (private_note IS NULL OR (score IS NOT NULL AND btrim(private_note) <> ''));
COMMIT;
