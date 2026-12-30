ALTER TABLE t_offer_review_event ADD COLUMN IF NOT EXISTS decision varchar(8) CHECK (decision IN ('APPROVED','RETURNED'));
ALTER TABLE t_offer_issue ADD COLUMN IF NOT EXISTS approval_mode varchar(8) CHECK (approval_mode IN ('EXEMPT','SINGLE')),
    ADD COLUMN IF NOT EXISTS approval_round integer;
DO $$ BEGIN
    IF NOT EXISTS (SELECT FROM pg_constraint WHERE conrelid='t_offer_issue'::regclass AND conname='fk_issue_review') THEN
        ALTER TABLE t_offer_issue ADD CONSTRAINT fk_issue_review FOREIGN KEY(offer_id,approval_round)
            REFERENCES t_offer_review(offer_id,round_no);
    END IF;
END $$;
