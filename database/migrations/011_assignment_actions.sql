-- V02-T02: preserve existing grant strings exactly. No automatic role expansion.
BEGIN;
SET LOCAL lock_timeout = '5s';
DO $upgrade$
DECLARE
    existing text;
BEGIN
    SELECT format_type(atttypid, atttypmod) INTO existing
    FROM pg_attribute
    WHERE attrelid = 'public.t_recruiting_assignment'::regclass
      AND attname = 'actions' AND attnotnull AND NOT attisdropped;
    IF existing = 'text' THEN
        RETURN;
    END IF;
    IF existing IS DISTINCT FROM 'character varying(320)'
       OR to_regclass('public.t_resume_asset') IS NULL THEN
        RAISE EXCEPTION 'Expected complete v0.1 baseline with actions varchar(320) NOT NULL';
    END IF;
    ALTER TABLE public.t_recruiting_assignment ALTER COLUMN actions TYPE text;
END
$upgrade$;
COMMIT;
