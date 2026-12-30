BEGIN;
-- Row zero is a transactional head. A rollback returns its numbers to the stream.
CREATE TABLE IF NOT EXISTS t_recovery_change (
    position bigint PRIMARY KEY CHECK (position>=0),
    source uuid NOT NULL,
    object_type varchar(64) NOT NULL,
    object_key jsonb NOT NULL CHECK (jsonb_typeof(object_key)='object'),
    operation varchar(16) NOT NULL,
    version bigint NOT NULL CHECK (version>=0),
    happened_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    CHECK ((position=0) = (operation='HEAD'))
);
INSERT INTO t_recovery_change(position,source,object_type,object_key,operation,version)
VALUES(0,gen_random_uuid(),'instance','{}','HEAD',0) ON CONFLICT (position) DO NOTHING;

CREATE OR REPLACE FUNCTION openats_recovery_fact() RETURNS trigger
LANGUAGE plpgsql SET search_path=pg_catalog,public AS $fact$
DECLARE
    data jsonb;
    ref jsonb;
    head t_recovery_change%ROWTYPE;
BEGIN
    IF TG_OP='DELETE' THEN data=to_jsonb(OLD); ELSE data=to_jsonb(NEW); END IF;
    SELECT coalesce(jsonb_object_agg(key,value),'{}') INTO ref FROM jsonb_each(data)
    WHERE key IN ('company_id','employee_id','department_id','assignment_id','role_id','menu_id','application_id',
        'candidate_id','resume_id','access_id','account_id','event_id','reader_id','owner_assignment_id','request_id',
        'visit_id','opening_id','member_id','interview_id','offer_id','onboarding_id','item_id','participation_id',
        'status','state','action','purpose','disabled_flag','deleted_flag','revoked_at','expires_at','valid_until',
        'owner_employee_id','owner_assignment_id','handler_assignment_id','privacy_state','operation','result','version')
        AND jsonb_typeof(value) IN ('number','boolean','string') AND length(value::text)<=96;
    UPDATE t_recovery_change SET version=version+1 WHERE position=0 RETURNING * INTO STRICT head;
    INSERT INTO t_recovery_change(position,source,object_type,object_key,operation,version)
      VALUES(head.version,head.source,TG_TABLE_NAME,ref,TG_OP,head.version);
    RETURN NULL;
END $fact$;

DO $triggers$
DECLARE
    relation regclass;
BEGIN
    FOREACH relation IN ARRAY ARRAY[
        't_employee','t_role_employee','t_role_menu','t_role_data_scope','t_role','t_menu',
        't_recruiting_assignment','t_recruiting_member','t_application_reader','t_opening_handoff',
        't_portal_access','t_portal_event','t_portal_account','t_talent_access','t_talent_member','t_talent_invite',
        't_application','t_candidate','t_resume','t_privacy_request','t_privacy_event','t_retention_rule',
        't_interview_invite_item','t_interview_participation','t_offer_issue','t_offer_dispatch','t_offer_response',
        't_onboarding','t_onboarding_event','t_onboarding_handoff','t_seat_occupation'
    ]::regclass[] LOOP
        IF NOT EXISTS (SELECT FROM pg_trigger WHERE tgrelid=relation AND tgname='recovery_fact') THEN
            EXECUTE format('CREATE CONSTRAINT TRIGGER recovery_fact AFTER INSERT OR UPDATE OR DELETE ON %s
                DEFERRABLE INITIALLY DEFERRED FOR EACH ROW EXECUTE FUNCTION openats_recovery_fact()',relation);
        END IF;
    END LOOP;
END $triggers$;
COMMIT;
