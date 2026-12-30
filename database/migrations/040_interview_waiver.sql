BEGIN;
SET LOCAL search_path = public;
CREATE TABLE IF NOT EXISTS t_interview_waiver (
    participation_id bigint PRIMARY KEY,
    company_id bigint NOT NULL,
    interview_id bigint NOT NULL,
    participation_version bigint NOT NULL CHECK (participation_version > 0),
    reason varchar(200) NOT NULL CHECK (btrim(reason) <> ''),
    actor_id bigint NOT NULL,
    request_id varchar(64) NOT NULL,
    waived_at timestamptz NOT NULL DEFAULT statement_timestamp(),
    FOREIGN KEY(company_id,participation_id,interview_id)
        REFERENCES t_interview_participation(company_id,participation_id,interview_id),
    FOREIGN KEY(company_id,actor_id,request_id)
        REFERENCES t_advance_receipt(company_id,actor_id,request_id)
);
COMMIT;
