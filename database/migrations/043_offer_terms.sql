CREATE TABLE IF NOT EXISTS t_offer_config_revision (
    company_id bigint NOT NULL REFERENCES t_recruiting_company(company_id),
    kind varchar(10) NOT NULL CHECK (kind IN ('ITEM','TEMPLATE')),
    code varchar(40) NOT NULL,
    revision integer NOT NULL CHECK (revision > 0),
    label varchar(100) NOT NULL,
    enabled boolean NOT NULL,
    period varchar(8),
    required boolean NOT NULL,
    visible boolean NOT NULL,
    body text,
    assignment_id bigint NOT NULL,
    created_by bigint NOT NULL,
    created_at timestamptz NOT NULL DEFAULT statement_timestamp(),
    PRIMARY KEY(company_id,kind,code,revision),
    FOREIGN KEY(company_id,assignment_id,created_by)
        REFERENCES t_recruiting_assignment(company_id,assignment_id,employee_id)
);
ALTER TABLE t_offer_content
    ADD COLUMN IF NOT EXISTS terms_snapshot jsonb,
    ADD COLUMN IF NOT EXISTS author_id bigint,
    ADD COLUMN IF NOT EXISTS revision_request varchar(64),
    ADD COLUMN IF NOT EXISTS draft_version bigint;
CREATE UNIQUE INDEX IF NOT EXISTS idx_offer_revision_request
    ON t_offer_content(offer_id,author_id,revision_request) WHERE revision_request IS NOT NULL;
