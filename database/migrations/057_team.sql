BEGIN;
LOCK TABLE t_recruiting_assignment IN ACCESS EXCLUSIVE MODE;
DO $$ BEGIN
    IF to_regclass('public.t_team_item') IS NOT NULL OR to_regclass('public.t_recovery_change') IS NULL
       OR (SELECT count(*) FROM information_schema.columns WHERE table_schema='public')<>1125
    THEN RAISE EXCEPTION 'Expected OpenATS 056'; END IF;
END $$;
ALTER TABLE t_recruiting_assignment DROP CONSTRAINT t_recruiting_assignment_role_code_check;
ALTER TABLE t_recruiting_assignment ADD CONSTRAINT t_recruiting_assignment_role_code_check CHECK(role_code IN ('R02','R03','R04','R06','R07','R08','R09','R11'));
ALTER TABLE t_interview ADD COLUMN peer_sharing boolean NOT NULL DEFAULT FALSE;
ALTER TABLE t_interview_participation ADD COLUMN draft jsonb;
ALTER TABLE t_interview_participation ADD COLUMN draft_version bigint NOT NULL DEFAULT 0;
ALTER TABLE t_interview_evaluation ADD COLUMN revisions jsonb NOT NULL DEFAULT '[]' CHECK(jsonb_typeof(revisions)='array');

-- Collaboration records are scoped to one opening tenure. A task may narrow it to one application.
CREATE TABLE t_team_item (
    item_id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    company_id bigint NOT NULL,
    opening_id bigint NOT NULL,
    application_id bigint,
    owner_assignment_id bigint NOT NULL,
    actor_id bigint NOT NULL,
    assignment_id bigint NOT NULL,
    target_id bigint NOT NULL,
    target_assignment_id bigint NOT NULL,
    kind varchar(12) NOT NULL CHECK(kind IN ('COMMENT','FOLLOW','TASK','DELEGATE','MEMBER','READER')),
    body varchar(500) NOT NULL DEFAULT '',
    starts_at timestamptz NOT NULL DEFAULT statement_timestamp(),
    ends_at timestamptz,
    closed_at timestamptz,
    closed_by bigint,
    version bigint NOT NULL DEFAULT 1,
    request_id varchar(64) NOT NULL,
    digest varchar(64) NOT NULL,
    created_at timestamptz NOT NULL DEFAULT statement_timestamp(),
    UNIQUE(company_id,actor_id,request_id),
    FOREIGN KEY(company_id,opening_id) REFERENCES t_opening(company_id,opening_id) ON DELETE CASCADE,
    FOREIGN KEY(company_id,application_id) REFERENCES t_application(company_id,application_id) ON DELETE CASCADE,
    FOREIGN KEY(company_id,owner_assignment_id) REFERENCES t_recruiting_assignment(company_id,assignment_id),
    FOREIGN KEY(company_id,assignment_id,actor_id) REFERENCES t_recruiting_assignment(company_id,assignment_id,employee_id),
    FOREIGN KEY(company_id,target_assignment_id,target_id) REFERENCES t_recruiting_assignment(company_id,assignment_id,employee_id),
    CHECK(ends_at IS NULL OR ends_at>starts_at),
    CHECK(kind NOT IN ('DELEGATE','MEMBER','READER','TASK') OR ends_at IS NOT NULL),
    CHECK(kind<>'READER' OR application_id IS NOT NULL),
    CHECK((closed_at IS NULL)=(closed_by IS NULL))
);
CREATE INDEX idx_team_target ON t_team_item(company_id,target_id,opening_id) WHERE closed_at IS NULL;
CREATE INDEX idx_team_thread ON t_team_item(company_id,opening_id,application_id,item_id);
CREATE UNIQUE INDEX uq_team_follow ON t_team_item(company_id,opening_id,coalesce(application_id,0),actor_id)
    WHERE kind='FOLLOW' AND closed_at IS NULL;
CREATE CONSTRAINT TRIGGER recovery_fact AFTER INSERT OR UPDATE OR DELETE ON t_team_item
    DEFERRABLE INITIALLY DEFERRED FOR EACH ROW EXECUTE FUNCTION openats_recovery_fact();

DO $$ DECLARE grantee_name name;
BEGIN
  FOR grantee_name IN SELECT DISTINCT grantee FROM information_schema.role_table_grants
    WHERE table_schema='public' AND table_name='t_recruiting_assignment'
      AND grantee<>current_user AND grantee<>'PUBLIC'
    GROUP BY grantee HAVING count(DISTINCT privilege_type) FILTER (WHERE privilege_type IN ('SELECT','INSERT','UPDATE','DELETE'))=4
  LOOP
    EXECUTE format('GRANT SELECT,INSERT,UPDATE,DELETE ON t_team_item TO %I', grantee_name);
    EXECUTE format('GRANT USAGE,SELECT ON SEQUENCE t_team_item_item_id_seq TO %I', grantee_name);
  END LOOP;
END $$;
COMMIT;
