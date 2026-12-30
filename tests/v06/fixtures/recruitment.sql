-- Used only by tests/v06/baseline.py, after creating an isolated 056 cluster.
BEGIN;
DO $$ BEGIN
    IF current_user <> 'fixture_owner' OR current_database() NOT IN ('openats','openats_fixture')
       OR current_setting('openats.fixture', true) IS DISTINCT FROM 'v06'
       OR to_regclass('public.t_recovery_change') IS NULL OR to_regclass('public.t_transfer_batch') IS NULL
       OR EXISTS(SELECT FROM t_employee) OR EXISTS(SELECT FROM t_recruiting_company)
    THEN RAISE EXCEPTION 'Expected an empty temporary 056 database'; END IF;
END $$;
SET LOCAL TIME ZONE 'Asia/Shanghai';

-- C. Invalid credentials by design. The backup operator (17) has no application identity.
UPDATE t_department SET department_name='甲一' WHERE department_id=1;
INSERT INTO t_department(department_id,department_name,parent_id,sort)
VALUES(2,'甲二',1,2),(3,'乙一',1,3);
INSERT INTO t_employee(employee_id,employee_uid,login_name,actual_name,login_pwd,
    department_id,administrator_flag,disabled_flag,deleted_flag)
SELECT id,'v06-'||id,'v06-'||id,label,'!',CASE WHEN id=16 THEN 3 WHEN id=15 THEN 2 ELSE 1 END,id=1,false,false
FROM unnest(ARRAY['系统','配置','原办','管理','接手','评分一','审批','旁听','评分二','专项候选',
    '过期','只有按钮','只有分工','分工不完整','乙部门经办','乙公司经办','备份','团队只读'])
    WITH ORDINALITY AS x(label,id) WHERE id<>17;
INSERT INTO t_recruiting_company(approval_ref,company_name,created_by)
VALUES('v06-a','甲',1),('v06-b','乙',1);
INSERT INTO t_recruiting_department VALUES(1,1),(1,2),(2,3);
INSERT INTO t_recruiting_member
SELECT CASE department_id WHEN 3 THEN 2 ELSE 1 END,employee_id,department_id FROM t_employee WHERE employee_id>1;
INSERT INTO t_recruiting_assignment(assignment_id,company_id,employee_id,role_code,department_id,
    actions,fields,valid_until,granted_by,granted_at)
SELECT id,CASE id WHEN 16 THEN 2 ELSE 1 END,emp,role,dep,
    coalesce(actions,'OPENING_READ,APPLICATION_READ,APPLICATION_REGISTER,APPLICATION_ADVANCE,APPLICATION_RETURN_STAGE,APPLICATION_PAUSE,APPLICATION_RESUME,APPLICATION_CASE_CREATE,RESUME_READ,RESUME_REUSE,INTERVIEW_SCHEDULE,INTERVIEW_ATTENDANCE,OFFER_READ,OFFER_CREATE,SALARY_WRITE,OFFER_ISSUE,OFFER_RESPOND,OFFER_ARRIVAL,OFFER_RELEASE,ONBOARD_EXPORT'),
    fields,CASE WHEN id=11 THEN timestamptz '2024-03-12 11:00+08' END,CASE WHEN id=2 THEN 1 ELSE 2 END,'2024-03-01'
FROM (VALUES
    (2,2,'R02',NULL,'MANAGE_ASSIGNMENTS',''),
    (3,3,'R04',1,NULL,'CONTACT,SALARY'),
    (4,4,'R03',1,'OPENING_READ,OPENING_REASSIGN,OFFER_REASSIGN',''),
    (5,5,'R04',1,NULL,'CONTACT,SALARY'),
    (6,6,'R09',1,'INTERVIEW_RESULT',''),
    (7,7,'R11',1,'OFFER_APPROVE','SALARY'),
    (8,8,'R09',1,'INTERVIEW_RESULT',''),
    (9,9,'R09',1,'INTERVIEW_RESULT',''),
    (10,10,'R03',1,'OPENING_READ,APPLICATION_READ','CONTACT'),
    (11,11,'R04',1,NULL,'CONTACT'),
    (13,13,'R04',1,NULL,'CONTACT'),
    (14,14,'R04',1,'OPENING_READ,APPLICATION_READ',''),
    (19,14,'R04',1,'RESUME_READ','CONTACT'),
    (15,15,'R04',2,'OPENING_READ,OPENING_CONFIDENTIAL_READ,APPLICATION_READ,RESUME_READ,APPLICATION_REGISTER','CONTACT'),
    (16,16,'R04',3,NULL,'CONTACT'),
    (18,18,'R03',1,'OPENING_READ','')
) AS x(id,emp,role,dep,actions,fields);
SELECT setval('t_recruiting_assignment_assignment_id_seq',19);
INSERT INTO t_role(role_id,role_name,role_code)
SELECT employee_id,actual_name,'v06-'||employee_id FROM t_employee WHERE employee_id>1;
INSERT INTO t_role_employee(role_id,employee_id) SELECT role_id,role_id FROM t_role;
INSERT INTO t_role_menu(role_id,menu_id)
SELECT role_id,menu_id FROM t_role CROSS JOIN t_menu WHERE menu_id=ANY(CASE
    WHEN role_id=2 THEN ARRAY[50,310,311,312,313,376,377,378,379]
    WHEN role_id IN (6,8,9) THEN ARRAY[50,350,351,353]
    WHEN role_id=7 THEN ARRAY[50,360,359]
    WHEN role_id=4 THEN ARRAY[50,320,321,323,330,331,340,341]
    WHEN role_id IN (10,18) THEN ARRAY[50,320,321,330,331,340,341]
    WHEN role_id=13 THEN ARRAY[50]
    WHEN role_id=5 THEN ARRAY[50,320,321,330,331,333,340,341,342,351,352,361,362,363,364,365,367,368]
    WHEN role_id=3 THEN ARRAY[50,314,315,316,320,321,330,331,332,333,334,340,341,342,350,351,352,353,360,361,362,363,364,365,367,368]
    ELSE ARRAY[50,320,321,330,331,332,333,334,340,341,342,350,351,352,353,360,361,362,363,364,365,367,368]
END);

-- F1 requires completed feedback for a return. F2 relabels. F3 relaxes the condition.
INSERT INTO t_flow_revision(company_id,flow_key,flow_version,name,status,definition,created_by,
    created_assignment_id,published_by,published_assignment_id,published_at,version)
SELECT 1,'V06',v,'F'||(v-1),'PUBLISHED',
    jsonb_set(openats_initial_flow(),'{nodes,0,label}',to_jsonb(CASE WHEN v=3 THEN '初步核验' ELSE '初筛' END::text))
    || jsonb_build_object('edges',(openats_initial_flow()->'edges') || jsonb_build_object('from','INTERVIEW',
        'to','SCREENING','action','RETURN','permission','APPLICATION_RETURN_STAGE','roles',ARRAY['R04'],
        'conditions',CASE WHEN v=4 THEN ARRAY[]::text[] ELSE ARRAY['INTERVIEW_COMPLETED'] END,
        'reasonRequired',true,'reasonCodes',ARRAY['REVIEW']),
        'reasons','[{"code":"REVIEW","label":"再核验","needsNote":false}]'::jsonb),
    2,2,2,2,'2024-03-02',2 FROM generate_series(2,4) v;
INSERT INTO t_opening(company_id,department_id,title,location,owner_employee_id,owner_assignment_id,seat_count,
    opened_at,created_by,confidential,flow_revision_id)
SELECT co,dep,x.name,'上海',emp,emp,seats,'2024-03-03',emp,dep=2,f.flow_revision_id
FROM (VALUES (1,1,'普通岗',3,8),(1,2,'保密岗',15,1),(2,3,'隔离岗',16,1)) x(co,dep,name,emp,seats)
JOIN t_flow_revision f ON f.company_id=co AND f.flow_version=CASE co WHEN 1 THEN 2 ELSE 1 END ORDER BY dep;
INSERT INTO t_opening_period(company_id,opening_id,period_no,opened_at,owner_assignment_id,created_by,created_assignment_id)
SELECT company_id,opening_id,1,opened_at,owner_assignment_id,created_by,owner_assignment_id FROM t_opening ORDER BY opening_id;
INSERT INTO t_opening_seat(company_id,opening_id,department_id,seat_no,location,owner_employee_id,owner_assignment_id,opened_at,status)
SELECT company_id,opening_id,department_id,n,location,owner_employee_id,owner_assignment_id,opened_at,
    CASE WHEN n=4 THEN 'FILLED' WHEN n BETWEEN 2 AND 6 THEN 'OCCUPIED' ELSE 'OPEN' END
FROM t_opening CROSS JOIN LATERAL generate_series(1,seat_count) n ORDER BY opening_id,n;
INSERT INTO t_opening_jd_revision(company_id,opening_id,revision_no,body_format,responsibilities,requirements,created_by,created_assignment_id)
VALUES(1,1,1,'PLAIN','虚构职责','虚构要求',3,3);
UPDATE t_opening SET jd_revision_no=1 WHERE opening_id=1;
INSERT INTO t_opening_publication(company_id,opening_id,period_id,revision_no,created_by,starts_at,ends_at,content)
VALUES(1,1,1,1,3,'2024-03-04','2099-03-04','{"title":"普通岗","englishTitle":"Test","location":"上海",
    "description":"虚构","englishDescription":"Test","category":"SOCIAL","requiredFields":["EDUCATION"],
    "resumeOptional":false,"disclosePay":false,"currency":"CNY","payPeriod":"MONTH"}');

-- A1/A2 share a candidate but have distinct original assets. A3 only shares the email.
INSERT INTO t_candidate(candidate_id,company_id,name,email,created_by,created_at)
SELECT n,CASE WHEN n=18 THEN 2 ELSE 1 END,'样本'||n,
    'a'||CASE n WHEN 3 THEN 1 ELSE n END||'@example.invalid',CASE WHEN n=18 THEN 16 ELSE 3 END,'2024-03-05'
FROM generate_series(1,18) n WHERE n<>2;
SELECT setval('t_candidate_candidate_id_seq',18);
INSERT INTO t_resume_asset(asset_id,company_id,opening_id,assignment_id,uploader_id,original_name,pdf,extracted_text)
VALUES
('00000000-0000-4000-8000-000000000001',1,1,3,3,'原件.pdf',decode('@original@','hex'),'sample'),
('00000000-0000-4000-8000-000000000002',1,2,15,15,'同内容.pdf',decode('@original@','hex'),'sample');
INSERT INTO t_resume(company_id,candidate_id,resume_version,name,email,body_format,asset_id,resume_text,created_by,created_at)
SELECT company_id,candidate_id,CASE WHEN n=2 THEN 2 ELSE 1 END,name,email,
    CASE n WHEN 4 THEN 'MARKDOWN' ELSE 'PLAIN' END,
    CASE WHEN n<=2 THEN '00000000-0000-4000-8000-00000000000'||n END,
    CASE WHEN n=4 THEN '# 手录' WHEN n>2 THEN '虚构正文'||n END,
    CASE n WHEN 2 THEN 15 WHEN 18 THEN 16 ELSE 3 END,'2024-03-05'
FROM generate_series(1,18) n JOIN t_candidate ON candidate_id=CASE n WHEN 2 THEN 1 ELSE n END ORDER BY n;

-- B1–B13 use applications 5–17. 18 is the isolation control.
INSERT INTO t_application(company_id,opening_id,candidate_id,resume_id,source_code,source_name,applied_date,
    precision,evidence_ref,created_by,assignment_id,flow_version,stage,version,accepted_at,verified_at,created_at,
    terminal_at,terminal_recorded_at)
SELECT company_id,CASE resume_id WHEN 2 THEN 2 WHEN 18 THEN 3 ELSE 1 END,candidate_id,resume_id,'EVENT','线下活动',
    '2024-03-05','DATE','fixture-'||resume_id,created_by,created_by,CASE company_id WHEN 1 THEN 2 ELSE 1 END,
    CASE WHEN resume_id IN (8,9,12) THEN 'INTERVIEW' WHEN resume_id IN (13,17) THEN 'WAIT_RESPONSE'
         WHEN resume_id=14 THEN 'PENDING_ARRIVAL' WHEN resume_id=15 THEN 'ARRIVED'
         WHEN resume_id=16 THEN 'REJECTED' ELSE 'SCREENING' END,
    CASE WHEN resume_id IN (6,8,9,12) THEN 2 WHEN resume_id IN (10,13,17) THEN 3
         WHEN resume_id IN (14,16) THEN 4 WHEN resume_id=15 THEN 5 ELSE 1 END,
    '2024-03-05 09:00','2024-03-05 09:00','2024-03-05 09:00',
    CASE resume_id WHEN 15 THEN timestamptz '2024-03-09 09:00' WHEN 16 THEN '2024-03-08 09:00' END,
    CASE resume_id WHEN 15 THEN timestamptz '2024-03-09 09:00' WHEN 16 THEN '2024-03-08 09:00' END
FROM t_resume ORDER BY resume_id;
INSERT INTO t_application_receipt(company_id,actor_id,request_id,content_digest,application_id,assignment_id,version,stage,completed_at)
SELECT company_id,created_by,'register-'||application_id,repeat('a',64),application_id,assignment_id,1,'SCREENING',accepted_at
FROM t_application WHERE application_id<>3;
WITH paths AS (
    SELECT a.*,
        CASE WHEN application_id IN (8,9,12) THEN ARRAY['SCREENING','INTERVIEW']
             WHEN application_id=10 THEN ARRAY['SCREENING','INTERVIEW','SCREENING']
             WHEN application_id BETWEEN 13 AND 17 THEN ARRAY['SCREENING','INTERVIEW','WAIT_RESPONSE']
                 || CASE WHEN application_id IN (14,15) THEN ARRAY['PENDING_ARRIVAL'] ELSE ARRAY[]::text[] END
             ELSE ARRAY['SCREENING'] END steps FROM t_application a
), visits AS (
    SELECT p.*,n,steps[n] current_step,coalesce(steps[n+1],CASE WHEN terminal_at IS NOT NULL THEN stage END) next_step,
        accepted_at+(n-1)*interval '1 day' at_time FROM paths p CROSS JOIN LATERAL generate_subscripts(steps,1) n
)
INSERT INTO t_stage_visit(visit_id,company_id,application_id,flow_version,stage,entered_at,recorded_at,entered_by,
    previous_stage,next_stage,exited_at,exit_action,exit_assignment_id,exit_recorded_at,reason_code)
SELECT application_id*10+n,company_id,application_id,flow_version,current_step,at_time,at_time,created_by,
    steps[n-1],next_step,CASE WHEN next_step IS NOT NULL THEN at_time+interval '1 day' END,
    CASE next_step WHEN 'INTERVIEW' THEN 'ADVANCE' WHEN 'SCREENING' THEN 'RETURN' WHEN 'WAIT_RESPONSE' THEN 'ISSUE'
        WHEN 'PENDING_ARRIVAL' THEN 'ACCEPT' WHEN 'REJECTED' THEN 'REJECT' WHEN 'ARRIVED' THEN 'ARRIVE' END,
    CASE WHEN next_step IS NOT NULL THEN assignment_id END,
    CASE WHEN next_step IS NOT NULL THEN at_time+interval '1 day' END,CASE WHEN next_step='SCREENING' THEN 'REVIEW' END
FROM visits;
SELECT setval('t_stage_visit_visit_id_seq',181);
INSERT INTO t_advance_receipt(company_id,actor_id,request_id,content_digest,application_id,assignment_id,version,stage,
    completed_at,source_visit_id,result_visit_id,target_stage,reason_code,digest_version,command)
SELECT company_id,entered_by,'advance-'||visit_id,repeat('b',64),application_id,exit_assignment_id,visit_id%10+1,next_stage,
    exited_at,visit_id,visit_id+1,next_stage,reason_code,2,exit_action FROM t_stage_visit WHERE exit_action IN ('ADVANCE','RETURN');
INSERT INTO t_stage_pause(company_id,application_id,visit_id,created_by,created_assignment_id,started_at,
    reason_code,resume_condition,review_date,handler_assignment_id)
VALUES(1,6,61,3,3,'2024-03-05 11:00','VERIFY','补充材料','2024-03-12',3);
INSERT INTO t_work_deadline(company_id,item_key,application_id,visit_id,due_at,calendar_version,remaining_ms,paused_at,updated_by)
VALUES(1,'SCREENING-51',5,51,'2024-03-05 12:00',1,NULL,NULL,4),
      (1,'SCREENING-61',6,61,'2024-03-05 12:00',1,3600000,'2024-03-05 11:00',4);
INSERT INTO t_screen_round(company_id,application_id,visit_id,resume_id,round_no,approved_summary,issued_by)
VALUES(1,7,71,7,1,'虚构摘要',3);
INSERT INTO t_screen_task(round_id,employee_id,assignment_id,assigned_by) VALUES(1,6,6,3);
INSERT INTO t_application_case(company_id,case_type,source_application_id,target_opening_id,correction_reason,created_by,created_assignment_id)
VALUES(1,'CORRECTION',11,2,'待核实',3,3);
INSERT INTO t_interview(company_id,opening_id,department_id,application_id,starts_at,ends_at,zone_id,local_date,
    location,scheduled_by,scheduler_assignment_id,scheduled_at,visit_id,round_no,attendance,actual_at,recorded_by,recorded_at)
SELECT 1,1,1,app,t,t+interval '45 minutes','Asia/Shanghai',t::date,'甲',3,3,'2024-03-06 09:30',app*10+2,
    round,CASE app WHEN 8 THEN 'PENDING' ELSE 'PRESENT' END,CASE WHEN app<>8 THEN t END,
    CASE WHEN app<>8 THEN 3 END,CASE WHEN app<>8 THEN t+interval '45 minutes' END
FROM (VALUES (8,1,timestamptz '2099-03-06 10:00'),(9,1,'2024-03-06 10:00'),(9,2,'2024-03-06 11:00'),
    (10,1,'2024-03-06 14:00')) x(app,round,t) ORDER BY app,round;
INSERT INTO t_interview_option(interview_id,starts_at,selected_at)
SELECT interview_id,starts_at,scheduled_at FROM t_interview;
INSERT INTO t_interview_participation(company_id,interview_id,interviewer_employee_id,interviewer_assignment_id,participant_role)
SELECT 1,interview_id,n,n,CASE n WHEN 8 THEN 'OBSERVER' ELSE 'SCORER' END FROM t_interview CROSS JOIN unnest(ARRAY[6,8,9]) n;
INSERT INTO t_interview_evaluation(company_id,participation_id,submitted_by,conclusion,score,private_note,submitted_at)
SELECT 1,participation_id,interviewer_employee_id,'虚构结论',CASE interviewer_employee_id WHEN 6 THEN 5 ELSE 4 END,
    '作者私注'||interviewer_employee_id,recorded_at+interval '1 minute'
FROM t_interview_participation JOIN t_interview USING(interview_id)
WHERE participant_role='SCORER' AND attendance='PRESENT';

INSERT INTO t_portal_account(email,verified_at) VALUES('a1@example.invalid','2024-03-05');
INSERT INTO t_portal_access(company_id,application_id,email,reference_hash,account_id,verified_at)
SELECT 1,application_id,'a1@example.invalid',encode(sha256(convert_to('v06-'||application_id,'UTF8')),'hex'),
    CASE WHEN application_id<>3 THEN 1 END,'2024-03-05' FROM t_application WHERE application_id<=3 ORDER BY application_id;
INSERT INTO t_portal_access(company_id,publication_id,email,reference_hash,account_id,verified_at,expires_at)
VALUES(1,1,'a1@example.invalid',repeat('d',64),1,'2024-03-05','2099-03-05');
INSERT INTO t_portal_intake(access_id,company_id,opening_id,publication_id,revision,answers,status)
VALUES(4,1,1,1,7,'{"name":"旧稿","EDUCATION":"原答案"}','DRAFT');
INSERT INTO t_portal_intake(access_id,company_id,opening_id,publication_id,revision,answers,status,submitted_at,digest,reviewed_by,reviewed_at)
VALUES(3,1,1,1,3,'{"name":"样本3","EDUCATION":"旧版提交","resumeText":"虚构正文3"}','ACCEPTED',
    '2024-03-05 08:00',repeat('e',64),3,'2024-03-05 09:00');
UPDATE t_candidate SET created_by=NULL,portal_access_id=3 WHERE candidate_id=3;
UPDATE t_resume SET created_by=NULL,portal_access_id=3 WHERE resume_id=3;
UPDATE t_application SET created_by=NULL,portal_access_id=3,received_by=3,entry_mode='CAREERS',
    source_code='CAREERS',source_name='招聘官网' WHERE application_id=3;
UPDATE t_stage_visit SET entered_by=NULL,portal_access_id=3 WHERE application_id=3;
INSERT INTO t_portal_event(access_id,action,purpose,notice_version,created_at)
VALUES(1,'GRANT','TALENT','TALENT-1','2024-03-06'),(1,'GRANT','INTERVIEW_CONTACT','INTERVIEW-1','2024-03-06'),
    (2,'GRANT','TALENT','TALENT-1','2024-03-06');
INSERT INTO t_resume_asset(asset_id,company_id,opening_id,portal_access_id,original_name,pdf,extracted_text)
VALUES('00000000-0000-4000-8000-000000000003',1,1,1,'补件扫描.pdf',decode('@scan@','hex'),'');
INSERT INTO t_resume(company_id,candidate_id,resume_version,name,email,asset_id,portal_access_id)
VALUES(1,1,3,'样本1','a1@example.invalid','00000000-0000-4000-8000-000000000003',1);
INSERT INTO t_application_supplement(company_id,application_id,candidate_id,resume_id,request_id,content_digest)
VALUES(1,1,1,19,'00000000-0000-4000-8000-000000000019',repeat('1',64));
INSERT INTO t_application_reader(company_id,application_id,assignment_id,owner_assignment_id)
VALUES(1,1,5,3),(1,1,11,3),(1,1,13,3),(1,1,14,3),(1,1,19,3);
INSERT INTO t_talent_member(company_id,owner_id,application_id,candidate_id,resume_id,consent_id,category,tags)
VALUES(1,3,1,1,19,1,'样本','A1');
INSERT INTO t_talent_access(member_id,employee_id,until_at,downloadable)
VALUES(1,5,'2099-03-12',false),(1,11,'2024-03-12',true);
INSERT INTO t_talent_invite(member_id,opening_id,created_at,until_at,status,verified_at,evidence,result_id)
VALUES(1,2,'2024-03-05','2099-03-05','CONVERTED','2024-03-06','fixture',2),
    (1,1,'2024-03-06','2099-03-06','PENDING',NULL,NULL,NULL);
INSERT INTO t_file(folder_type,file_name,file_key,file_size,file_type,creator_id)
VALUES(1,'通用.txt','v06/local.txt',@length@,'txt',3);

-- Offer 1 pending review, 2 corrected, 3 pending arrival, 4 arrived, 5 rejected, 6 abandoned.
INSERT INTO t_offer(company_id,opening_id,application_id,seat_id,assignment_id,created_by,request_id,application_version,
    created_at,status,version,visit_id)
SELECT 1,1,11+n,n,3,3,'draft-'||n,2,'2024-03-06 16:00',
    CASE WHEN n=1 THEN 'DRAFT' WHEN n IN (3,4) THEN 'ACCEPTED' WHEN n=5 THEN 'REJECTED' ELSE 'ISSUED' END,
    CASE n WHEN 1 THEN 1 WHEN 2 THEN 5 WHEN 3 THEN 3 WHEN 4 THEN 7 WHEN 5 THEN 3 ELSE 4 END,(11+n)*10+2
FROM generate_series(1,6) n;
INSERT INTO t_offer_content(offer_id,content_version,title,department_id,department_name,location,seat_location,seat_no,
    amount,currency,period,terms_snapshot,author_id,draft_version)
SELECT offer_id,v,'普通岗',1,'甲一','上海','上海',seat_id,10000.11+v,'CNY','MONTH',
    '{"validDays":7,"items":[{"code":"INTERNAL","revision":1,"label":"内部","amount":"1.00","visible":false}]}'::jsonb,
    3,v FROM t_offer CROSS JOIN LATERAL generate_series(1,CASE WHEN offer_id=2 THEN 2 ELSE 1 END) v;
INSERT INTO t_offer_review(offer_id,round_no,company_id,content_version,rule_version,submitter_id,submit_assignment,
    reviewer_id,reviewer_assignment,task_version,status,created_at)
VALUES(1,1,1,1,'v1',3,3,7,7,1,'PENDING','2024-03-06 16:10'),
      (4,1,1,1,'v1',3,3,7,7,2,'APPROVED','2024-03-06 16:10');
INSERT INTO t_offer_review_event(offer_id,round_no,task_version,actor_id,request_id,reviewer_assignment,reason,decision,created_at)
VALUES(4,1,2,7,'approve-4',7,'核实','APPROVED','2024-03-06 16:30');
INSERT INTO t_seat_occupation(company_id,opening_id,seat_id,offer_id,content_version,occupied_at,occupied_by)
SELECT 1,1,seat_id,offer_id,1,'2024-03-07 09:00',3 FROM t_offer WHERE offer_id<>1 ORDER BY offer_id;
INSERT INTO t_offer_issue(offer_id,occupation_id,company_id,application_id,content_version,expected_version,assignment_id,
    issued_by,issued_at,rule_version,rule_department_id,request_id,approval_mode,approval_round)
SELECT offer_id,occupation_id,1,offer_id+11,1,1,3,3,occupied_at,'v1',1,'issue-'||offer_id,
    CASE WHEN offer_id=4 THEN 'SINGLE' ELSE 'EXEMPT' END,CASE WHEN offer_id=4 THEN 1 END FROM t_seat_occupation;
INSERT INTO t_offer_dispatch(offer_id,issue_seq,content_version,issued_at,deadline,rule_version,approval_mode,approval_round,issued_by,request_id,state)
SELECT offer_id,1,1,issued_at,issued_at+interval '7 days',rule_version,approval_mode,approval_round,issued_by,request_id,
    CASE offer_id WHEN 2 THEN 'REPLACED' WHEN 6 THEN 'ABANDONED' ELSE 'LIVE' END FROM t_offer_issue;
INSERT INTO t_offer_dispatch(offer_id,issue_seq,content_version,issued_at,deadline,rule_version,approval_mode,issued_by,request_id)
VALUES(2,2,2,'2024-03-07 12:00','2024-03-14 12:00','v1','EXEMPT',3,'reissue-2');
INSERT INTO t_offer_followup(offer_id,issue_seq,actor_id,request_id,operation,evidence,recorded_at,request_digest,result_version)
VALUES(2,1,3,'fix-2','CORRECT','依据2','2024-03-07 10:00',repeat('a',64),3),
    (6,1,3,'stop-6','ABANDON','依据6','2024-03-07 10:00',repeat('b',64),4);
INSERT INTO t_offer_response(offer_id,company_id,decision,responded_at,recorded_at,recorded_by,evidence,handler_assignment_id,handler_employee_id)
SELECT n,1,CASE WHEN n=5 THEN 'REJECT' ELSE 'ACCEPT' END,'2024-03-08 09:00','2024-03-08 09:00',3,'线下核实',3,3
FROM generate_series(3,5) n;
INSERT INTO t_onboarding(offer_id,planned_date,actual_date,verified_at,verified_by,plan_confirmed,material_revision,material_verified)
VALUES(3,'2024-03-15',NULL,NULL,NULL,true,0,false),(4,'2024-03-09','2024-03-09','2024-03-09 09:00',3,true,2,true);
INSERT INTO t_onboarding_event(onboarding_id,version,actor_id,operation,reason,material_revision,document,recorded_at)
VALUES(2,4,3,'UPLOAD','初次',1,decode('@first@','hex'),'2024-03-08 10:00'),
    (2,5,3,'UPLOAD','补件',2,decode('@second@','hex'),'2024-03-08 11:00'),
    (2,6,3,'VERIFY','核对',2,NULL,'2024-03-08 12:00');
INSERT INTO t_onboarding_handoff(onboarding_id,source_version,actor_id,batch_id,channel,evidence,created_at)
VALUES(2,7,3,'v06-4','MANUAL','交接凭据','2024-03-09 10:00');
INSERT INTO t_offer_action(company_id,actor_id,assignment_id,operation,request_id,offer_id,version,occupation_id,content_digest,evidence,recorded_at)
SELECT 1,3,3,'respondOffline','respond-'||offer_id,offer_id,3,occupation_id,repeat('c',64),'线下核实','2024-03-08 09:00'
FROM t_offer_issue WHERE offer_id IN (3,4,5);
INSERT INTO t_offer_action(company_id,actor_id,assignment_id,operation,request_id,offer_id,version,occupation_id,content_digest,evidence,recorded_at)
VALUES(1,3,3,'confirmArrival','arrive-4',4,7,3,repeat('d',64),'核实到岗','2024-03-09 09:00');
COMMIT;
