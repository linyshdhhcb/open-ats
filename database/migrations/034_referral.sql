BEGIN;
SET LOCAL search_path=public;
SET LOCAL lock_timeout='5s';
DO $migration$
BEGIN
    IF to_regclass('public.t_referral') IS NOT NULL THEN
        IF to_regclass('public.t_referral_decision') IS NULL OR to_regclass('public.t_referral_reward') IS NULL
            OR (SELECT count(*) FROM t_menu WHERE menu_id BETWEEN 304 AND 308 AND NOT deleted_flag)<>5 THEN
            RAISE EXCEPTION 'Incomplete referral schema';
        END IF;
        RETURN;
    END IF;
    IF EXISTS(SELECT FROM t_role_menu WHERE menu_id BETWEEN 304 AND 308) THEN
        RAISE EXCEPTION 'Review residual referral grants';
    END IF;
CREATE TABLE t_referral (
    referral_id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    company_id bigint NOT NULL,
    opening_id bigint NOT NULL,
    publication_id bigint NOT NULL REFERENCES t_opening_publication,
    employee_id bigint NOT NULL,
    request_id uuid NOT NULL,
    name varchar(80) NOT NULL,
    email varchar(120) NOT NULL,
    created_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    status varchar(16) NOT NULL DEFAULT 'PENDING' CHECK(status IN ('PENDING','DECLINED','CONFIRMED','EXISTING')),
    application_id bigint,
    verified_by bigint REFERENCES t_employee,
    verified_at timestamptz,
    evidence varchar(120),
    rule_version integer NOT NULL DEFAULT 1 CHECK(rule_version>0),
    protected_until timestamptz,
    UNIQUE(employee_id,request_id),
    UNIQUE(application_id,referral_id),
    FOREIGN KEY(company_id,employee_id) REFERENCES t_recruiting_member,
    FOREIGN KEY(company_id,opening_id) REFERENCES t_opening(company_id,opening_id),
    FOREIGN KEY(company_id,opening_id,application_id) REFERENCES t_application(company_id,opening_id,application_id),
    CHECK ((status IN ('CONFIRMED','EXISTING'))=(application_id IS NOT NULL)),
    CHECK ((status='PENDING')=(verified_at IS NULL)),
    CHECK ((status='CONFIRMED')=(protected_until IS NOT NULL))
);
CREATE INDEX idx_referral_opening ON t_referral(opening_id,lower(email));
CREATE TABLE t_referral_decision (
    application_id bigint NOT NULL REFERENCES t_application,
    version integer NOT NULL,
    referral_id bigint NOT NULL,
    disputed boolean NOT NULL,
    reason varchar(240) NOT NULL,
    actor bigint NOT NULL REFERENCES t_employee,
    created_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    PRIMARY KEY(application_id,version),
    FOREIGN KEY(application_id,referral_id) REFERENCES t_referral(application_id,referral_id)
);
CREATE TABLE t_referral_reward (
    application_id bigint NOT NULL,
    version integer NOT NULL,
    action varchar(16) NOT NULL CHECK(action IN ('ELIGIBLE','DENIED','PAID','REVERSED')),
    amount numeric(14,2) NOT NULL CHECK(amount>=0),
    currency char(3) NOT NULL,
    receipt varchar(120) NOT NULL,
    actor bigint NOT NULL REFERENCES t_employee,
    created_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    PRIMARY KEY(application_id,action),
    FOREIGN KEY(application_id,version) REFERENCES t_referral_decision
);
CREATE UNIQUE INDEX uq_referral_payment ON t_referral_reward(receipt) WHERE action='PAID';
INSERT INTO t_menu VALUES (304, '员工内推', 2, 50, 47, '/referral', '/application/referral.vue', 1, NULL, NULL, 'TeamOutlined', NULL, FALSE, NULL, FALSE, TRUE, FALSE, FALSE, 1, CURRENT_TIMESTAMP, 1, CURRENT_TIMESTAMP);
INSERT INTO t_menu VALUES (305, '推荐与进度', 3, 304, NULL, NULL, NULL, 1, 'referral:submit', 'referral:submit', NULL, 304, FALSE, NULL, FALSE, TRUE, FALSE, FALSE, 1, CURRENT_TIMESTAMP, 1, CURRENT_TIMESTAMP);
INSERT INTO t_menu VALUES (306, '核实推荐', 3, 304, NULL, NULL, NULL, 1, 'referral:verify', 'referral:verify', NULL, 304, FALSE, NULL, FALSE, TRUE, FALSE, FALSE, 1, CURRENT_TIMESTAMP, 1, CURRENT_TIMESTAMP);
INSERT INTO t_menu VALUES (307, '裁定归属', 3, 304, NULL, NULL, NULL, 1, 'referral:decide', 'referral:decide', NULL, 304, FALSE, NULL, FALSE, TRUE, FALSE, FALSE, 1, CURRENT_TIMESTAMP, 1, CURRENT_TIMESTAMP);
INSERT INTO t_menu VALUES (308, '奖励记账', 3, 304, NULL, NULL, NULL, 1, 'referral:finance', 'referral:finance', NULL, 304, FALSE, NULL, FALSE, TRUE, FALSE, FALSE, 1, CURRENT_TIMESTAMP, 1, CURRENT_TIMESTAMP);
END;
$migration$;
COMMIT;
