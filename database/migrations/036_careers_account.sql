BEGIN;
SET LOCAL search_path=public;
SET LOCAL lock_timeout='5s';
CREATE TABLE IF NOT EXISTS t_portal_account (
    account_id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    email varchar(120) NOT NULL UNIQUE,
    proof_hash char(64), proof_until timestamptz,
    session_hash char(64) UNIQUE, session_until timestamptz,
    verified_at timestamptz,
    created_at timestamptz NOT NULL DEFAULT now(),
    CHECK ((session_hash IS NULL) = (session_until IS NULL)),
    CHECK ((proof_hash IS NULL) = (proof_until IS NULL))
);
ALTER TABLE t_portal_access ADD COLUMN IF NOT EXISTS account_id bigint REFERENCES t_portal_account;
CREATE INDEX IF NOT EXISTS idx_portal_account_access ON t_portal_access(account_id,access_id) WHERE account_id IS NOT NULL;
INSERT INTO t_config(config_name,config_key,config_value,remark)
SELECT '招聘官网品牌与内容','careers_site','{"headline":"和我们一起，做有影响力的事","headlineEn":"Make an impact together","intro":"探索适合你的机会，和团队一起把想法变成现实。","introEn":"Find your next opportunity and turn ideas into reality.","hero":"/careers/team.png"}','公开展示，请勿填写内部信息'
WHERE NOT EXISTS (SELECT 1 FROM t_config WHERE config_key='careers_site');
COMMIT;
