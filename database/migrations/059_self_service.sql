BEGIN;
LOCK TABLE t_portal_account,t_portal_access,t_interview_invite_item IN ACCESS EXCLUSIVE MODE;
DO $migration$
BEGIN
    IF to_regclass('public.t_guest_access') IS NULL OR
       (SELECT count(*) FROM information_schema.columns WHERE table_schema='public')<>1158
    THEN RAISE EXCEPTION 'Expected OpenATS 058'; END IF;
END $migration$;
ALTER TABLE t_portal_account
    ADD COLUMN personal_hash char(64),
    ADD COLUMN credential_version bigint NOT NULL DEFAULT 0 CHECK (credential_version>=0);
ALTER TABLE t_portal_access
    ADD COLUMN contact_version bigint NOT NULL DEFAULT 1 CHECK (contact_version>0),
    ADD COLUMN review_version bigint NOT NULL DEFAULT 0 CHECK (review_version>=0),
    ADD COLUMN review_state varchar(16) CHECK (review_state IN ('PENDING','APPROVED','REJECTED','COMPLETED','INVALID')),
    ADD COLUMN review_email varchar(120),
    ADD COLUMN review_actor bigint REFERENCES t_employee,
    ADD COLUMN review_owner bigint REFERENCES t_recruiting_assignment,
    ADD COLUMN review_reviewer bigint REFERENCES t_employee,
    ADD COLUMN review_until timestamptz,
    ADD COLUMN review_ticket_hash char(64),
    ADD COLUMN review_proof_hash char(64),
    ADD COLUMN review_history jsonb NOT NULL DEFAULT '[]' CHECK (jsonb_typeof(review_history)='array'),
    ADD CONSTRAINT ck_review_distinct CHECK (review_actor IS NULL OR review_actor<>review_reviewer),
    ADD CONSTRAINT ck_review_live CHECK (review_state NOT IN ('PENDING','APPROVED') OR
        (application_id IS NOT NULL AND review_email IS NOT NULL AND review_until IS NOT NULL
         AND review_actor IS NOT NULL AND review_owner IS NOT NULL));
CREATE UNIQUE INDEX uq_portal_review_ticket ON t_portal_access(review_ticket_hash) WHERE review_ticket_hash IS NOT NULL;
ALTER TABLE t_interview_invite_item
    ADD COLUMN bounced_at timestamptz,
    ADD COLUMN bounce_reason varchar(16),
    ADD CONSTRAINT ck_invite_bounce CHECK ((bounced_at IS NULL AND bounce_reason IS NULL)
        OR (bounced_at IS NOT NULL AND bounce_reason IS NOT NULL AND bounce_reason IN ('ADDRESS','MAILBOX','POLICY','OTHER')));
UPDATE t_portal_account SET proof_hash=NULL,proof_until=NULL,session_hash=NULL,session_until=NULL;
UPDATE t_portal_access SET account_id=NULL,proof_hash=NULL,proof_until=NULL,pending_email=NULL,
    new_proof_hash=NULL,session_hash=NULL,session_until=NULL;
UPDATE t_guest_access SET session_hash=NULL,session_until=NULL;
COMMIT;
