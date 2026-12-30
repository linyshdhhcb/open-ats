ALTER TABLE t_recruiting_assignment DROP CONSTRAINT IF EXISTS t_recruiting_assignment_role_code_check,
    ADD CONSTRAINT t_recruiting_assignment_role_code_check CHECK (role_code IN ('R02','R03','R04','R09','R11'));
CREATE UNIQUE INDEX IF NOT EXISTS idx_offer_company_identity ON t_offer(company_id,offer_id);
CREATE TABLE IF NOT EXISTS t_offer_review (
    offer_id bigint NOT NULL,
    round_no integer NOT NULL CHECK (round_no > 0),
    company_id bigint NOT NULL,
    content_version bigint NOT NULL,
    rule_version varchar(64) NOT NULL,
    submitter_id bigint NOT NULL,
    submit_assignment bigint NOT NULL,
    reviewer_id bigint NOT NULL,
    reviewer_assignment bigint NOT NULL,
    task_version bigint NOT NULL CHECK (task_version > 0),
    status varchar(12) NOT NULL CHECK (status IN ('PENDING','SUPERSEDED','APPROVED','RETURNED')),
    created_at timestamptz NOT NULL DEFAULT statement_timestamp(),
    PRIMARY KEY(offer_id,round_no),
    FOREIGN KEY(company_id,offer_id) REFERENCES t_offer(company_id,offer_id),
    FOREIGN KEY(offer_id,content_version) REFERENCES t_offer_content,
    FOREIGN KEY(company_id,submit_assignment,submitter_id) REFERENCES t_recruiting_assignment(company_id,assignment_id,employee_id),
    FOREIGN KEY(company_id,reviewer_assignment,reviewer_id) REFERENCES t_recruiting_assignment(company_id,assignment_id,employee_id),
    CHECK (submitter_id <> reviewer_id)
);
CREATE UNIQUE INDEX IF NOT EXISTS idx_offer_one_review ON t_offer_review(offer_id) WHERE status='PENDING';
CREATE INDEX IF NOT EXISTS idx_offer_review_employee ON t_offer_review(reviewer_id,company_id) WHERE status='PENDING';
CREATE TABLE IF NOT EXISTS t_offer_review_event (
    offer_id bigint NOT NULL,
    round_no integer NOT NULL,
    task_version bigint NOT NULL,
    actor_id bigint NOT NULL,
    request_id varchar(64) NOT NULL,
    previous_assignment bigint,
    reviewer_assignment bigint NOT NULL,
    reason varchar(200) NOT NULL,
    created_at timestamptz NOT NULL DEFAULT statement_timestamp(),
    PRIMARY KEY(offer_id,round_no,task_version),
    UNIQUE(offer_id,actor_id,request_id),
    FOREIGN KEY(offer_id,round_no) REFERENCES t_offer_review
);
INSERT INTO t_menu VALUES (359, '查看本人录用审批', 3, 360, NULL, NULL, NULL, 1, 'offer:review', 'offer:review', NULL, 360, FALSE, NULL, FALSE, TRUE, FALSE, FALSE, 1, CURRENT_TIMESTAMP, 1, CURRENT_TIMESTAMP) ON CONFLICT (menu_id) DO NOTHING;
DO $$
BEGIN
    IF NOT EXISTS (SELECT FROM t_menu WHERE menu_id=359 AND api_perms='offer:review' AND web_perms='offer:review') THEN
        RAISE EXCEPTION 'Menu 359 already in use';
    END IF;
END $$;
