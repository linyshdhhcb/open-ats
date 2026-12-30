"""Run only against a sealed local 048 installation or a completely migrated 056 database."""
import argparse
import getpass
import hashlib
import hmac
from dataclasses import dataclass
import json
import os
from pathlib import Path
import re
import shutil
from urllib.parse import urlsplit

import psycopg
from psycopg import sql
from continuity import (atomic, canonical, contents, digest, files, privileges, read_file,
                        require, sequences, signature)
from inventory import inventory, check_inventory

HERE=Path(__file__).resolve().parent

# PostgreSQL 16 contracts taken from independently provisioned v0.5 and v0.6 fixtures.
# Sort in Python to avoid locale-dependent ordering. Generated FK names and physical
# column order are not part of a logical upgrade contract.
EXPECTED = {
    48: (
        "6fece2bd2a5089ea7e28c01107b5bd9542cd9f5954400badbd23e292bc27defa",
        "baf3abf71e7d23d3e94823315b2e2032f264b52d1eb93bd666db52235d8332ef",
        "fae5079c1164dc6962ee34e76be556b30477bf8fa6abfad755cad85a0cca9b13",
        "8a05bdb3882c3a92a5c3560e569b6281baf609f443d22321db1f50f45219d083",
    ),
    56: (
        "ba2d59bbffad61aa72e10741b728bf691759ecf2db2be372842d6d0e894ae90b",
        "fcac372475a95a620e0bd9421516db69f6990fee80ee6d0f3b53b1a5c30cbfc2",
        "da12adaa905558ec2d73c54ab52db65711483084a9b69bc9a3fbe36eac3a727a",
        "a41e8e6ce20d53aabb09fb9c3b2b1e6b24b31d538704c0c50a8536c3d0ef14c5",
    ),
}
ACTIONS = {
    400:(310,"application:brand"),
    401:(340,"application:formRead"), 402:(340,"application:formEdit"), 403:(340,"application:formPublish"),
    404:(340,"application:migrate"),405:(340,"application:migrateExecute"),406:(340,"application:migrateRevert"),
    410:(330,"privacy:query"),411:(330,"privacy:register"),412:(330,"privacy:assign"),413:(330,"privacy:review"),
    414:(330,"privacy:execute"),415:(330,"privacy:download"),416:(330,"privacy:policy"),
    430:(310,"recruiting:transfer"),
}


def normalize_casts(definition):
    # pg_restore sometimes moves varchar-to-text casts from the string literals to the array.
    literal = r"'(?:[^']|'')*'::character varying"
    definition = re.sub(r"\((" + literal + r")\)::text", r"\1", definition)
    return re.sub(r"\((ARRAY\[" + literal + r"(?:, " + literal + r")*\])\)::text\[\]", r"\1", definition)


def contract(db):
    columns=db.execute("""SELECT table_name,column_name,data_type,is_nullable,column_default,is_identity,
        identity_generation,character_maximum_length,numeric_precision,numeric_scale,datetime_precision
        FROM information_schema.columns WHERE table_schema='public'""").fetchall()
    constraints=[(table, normalize_casts(definition)) for table, definition in db.execute("""
        SELECT conrelid::regclass::text,pg_get_constraintdef(oid) FROM pg_constraint
        WHERE connamespace='public'::regnamespace
        """)]
    indexes=[(normalize_casts(definition),) for (definition,) in db.execute(
        "SELECT indexdef FROM pg_indexes WHERE schemaname='public'")]
    triggers=db.execute("""SELECT tgenabled,pg_get_triggerdef(oid) FROM pg_trigger WHERE NOT tgisinternal
        AND tgrelid IN (SELECT oid FROM pg_class WHERE relnamespace='public'::regnamespace)""").fetchall()
    return tuple(digest(canonical(sorted(rows))) for rows in (columns,constraints,indexes,triggers))


def check_schema(db,version):
    for label,actual,expected in zip(("columns","constraints","indexes","triggers"),contract(db),EXPECTED[version]):
        require(actual==expected,"Unexpected "+label+" for schema "+str(version))
    require(not db.execute("""SELECT 1 FROM pg_constraint WHERE connamespace='public'::regnamespace AND NOT convalidated
        UNION ALL SELECT 1 FROM pg_index i JOIN pg_class c ON c.oid=i.indrelid
            WHERE c.relnamespace='public'::regnamespace AND (NOT i.indisvalid OR NOT i.indisready)
        UNION ALL SELECT 1 FROM pg_trigger t JOIN pg_class c ON c.oid=t.tgrelid
            WHERE c.relnamespace='public'::regnamespace AND t.tgenabled NOT IN ('O','A') LIMIT 1""").fetchone(),
        "Inactive database enforcement")
    if version==56:
        # Compare the enforcement bodies to the trusted, offline release, including delivery eligibility.
        baseline=(HERE/"baseline.sql").read_text("utf8")
        for name in ("openats_assert_current_visit","openats_purpose_anchor","openats_erase_resume",
                     "openats_recovery_fact","openats_transfer_allowed"):
            definition=re.search(r"CREATE OR REPLACE FUNCTION "+name+r"\([^)]*\).*? AS (\$\w*\$)(.*?)\1;",baseline,re.S)
            row=db.execute("""SELECT prosrc,prosecdef FROM pg_proc WHERE pronamespace='public'::regnamespace
                AND proname=%s""",(name,)).fetchall()
            require(definition and len(row)==1 and not row[0][1]
                    and row[0][0].replace("\r\n","\n")==definition.group(2),"Missing or changed "+name)
        require(db.execute("""SELECT h.version=count(e.position) AND h.version=coalesce(max(e.position),0)
            AND coalesce(bool_and(e.source=h.source AND e.version=e.position),true)
            FROM t_recovery_change h LEFT JOIN t_recovery_change e ON e.position>0
            WHERE h.position=0 GROUP BY h.version,h.source""").fetchone()==(True,), "Inconsistent recovery log")


def check_actions(db,version):
    codes=[code for _,code in ACTIONS.values()]
    rows=db.execute("""SELECT menu_id,parent_id,context_menu_id,menu_type,perms_type,api_perms,
                      web_perms,disabled_flag,deleted_flag FROM t_menu
        WHERE menu_id=ANY(%s) OR api_perms=ANY(%s) OR web_perms=ANY(%s) ORDER BY menu_id""",
        (list(ACTIONS),codes,codes)).fetchall()
    if version==48:
        require(not rows,"Menu ID or permission collision")
        require(not db.execute("SELECT 1 FROM t_role_menu WHERE menu_id=ANY(%s) LIMIT 1",(list(ACTIONS),)).fetchone(),
                "Stale grant prevents upgrade")
        require(not db.execute("""SELECT 1 FROM t_recruiting_assignment WHERE revoked_at IS NULL
            AND string_to_array(actions,',') && ARRAY['TRANSFER_EXPORT','APPLICATION_MIGRATE','APPLICATION_MIGRATE_REVERT',
                'PRIVACY_REGISTER','PRIVACY_ASSIGN','PRIVACY_REVIEW','PRIVACY_EXECUTE','PRIVACY_DOWNLOAD','PRIVACY_POLICY']
            LIMIT 1""").fetchone(),"Existing assignment contains an unapproved v0.6 action")
    else:
        require(rows==[(ident,parent,parent,3,1,action,action,False,False)
            for ident,(parent,action) in ACTIONS.items()],"Unexpected menu assignment or disabled action")


def check_role(db,role):
    require(db.execute("""SELECT 1 FROM pg_roles r WHERE rolname=%s AND rolcanlogin AND NOT rolsuper
        AND NOT rolcreatedb AND NOT rolcreaterole AND NOT rolreplication AND NOT rolbypassrls
        AND has_schema_privilege(r.oid,'public','USAGE') AND NOT has_schema_privilege(r.oid,'public','CREATE')
        AND NOT EXISTS(SELECT 1 FROM pg_class c WHERE c.relnamespace='public'::regnamespace
            AND ((c.relkind='r' AND NOT (has_table_privilege(r.oid,c.oid,'SELECT')
                 AND has_table_privilege(r.oid,c.oid,'INSERT') AND has_table_privilege(r.oid,c.oid,'UPDATE')
                 AND has_table_privilege(r.oid,c.oid,'DELETE')))
              OR (c.relkind='S' AND NOT has_sequence_privilege(r.oid,c.oid,'USAGE'))))""",(role,)).fetchone(),
        "Application role unavailable, overprivileged or missing required permissions")


@dataclass(frozen=True)
class Seal:
    snapshot: Path
    legacy_image: Path
    witness: bytes
    admission: Path


def marker(path):
    require(read_file(path).strip()==b"ISOLATED","Seal the source first")
    info=path.stat()
    return [info.st_dev,info.st_ino,info.st_mtime_ns,info.st_ctime_ns]


def legacy_hash(path):
    require(path.is_file() and not path.is_symlink() and path.stat().st_size>0,"Missing legacy backup")
    with path.open("rb") as f:
        return hashlib.file_digest(f,"sha256").hexdigest()


def fingerprint(db,store,version):
    # Capture every table, including operational tables omitted from the restriction journal.
    # No applicant material, login data or private file names leave the source.
    db.execute("SET LOCAL timezone='UTC'")
    catalog=inventory() if version==56 else inventory(HERE/"inventory-048.csv")
    return dict(tables={name:digest(contents(db,name,item["columns"].split(),False))
                        for name,item in catalog.items()},
                files=digest(canonical(sorted((name,digest(data)) for name,data in files(db,store)))),
                sequences=digest(canonical(sequences(db))),
                grants=digest(canonical(sorted(privileges(db)))))


def signed_record(record,witness):
    return dict(record=record,signature=signature(dict(upgrade=record),witness))


def read_record(path,witness):
    envelope=json.loads(read_file(path),object_pairs_hook=unique)
    record=envelope["record"]
    require(hmac.compare_digest(signature(dict(upgrade=record),witness),envelope["signature"]),
            "Invalid upgrade receipt")
    return record


def identity(db):
    return list(db.execute("""SELECT system_identifier::text,oid::text,datname FROM pg_control_system(),
                           pg_database WHERE datname=current_database()""").fetchone())


def seal(db,store,role,proof,origins=(),web=None):
    with db.transaction():
        db.execute("SET TRANSACTION ISOLATION LEVEL REPEATABLE READ, READ ONLY")
        require(preflight(db,store,origins,web,role)==48,"Require a sealed 048 database")
        admission=marker(proof.admission)
        old=dict(kind="sealed-048",role=role,database=identity(db),admission=admission,
                 legacy=legacy_hash(proof.legacy_image),facts=fingerprint(db,store,48))
        require(marker(proof.admission)==admission,"Isolation changed")
        atomic(proof.snapshot,canonical(signed_record(old,proof.witness)))


def verify_legacy_rows(db,old,current):
    # Only the reviewed action seeds are new in pre-existing tables. Re-project extended
    # tables onto their exact old columns to detect unintended rewrites inside migrations.
    catalog=inventory()
    for table,entry in inventory(HERE/"inventory-048.csv").items():
        if table=="t_menu":
            columns=sql.SQL(",").join(sql.Identifier(name) for name in entry["columns"].split())
            query=sql.SQL('COPY (SELECT {} FROM t_menu WHERE NOT (menu_id=ANY({})) '
                          'ORDER BY to_jsonb(ROW({}))::text COLLATE "C") TO STDOUT').format(
                columns,sql.Literal(list(ACTIONS)),columns)
            h=hashlib.sha256()
            with db.cursor().copy(query) as stream:
                for part in stream:
                    h.update(part)
            checksum=h.hexdigest()
        elif entry["columns"]!=catalog[table]["columns"]:
            checksum=digest(contents(db,table,entry["columns"].split(),False))
        else:
            checksum=current["tables"][table]
        require(old["tables"][table]==checksum,"Legacy data changed in "+table)


def verified_source(role,proof):
    require(proof is not None,"Missing independent snapshot")
    old=read_record(proof.snapshot,proof.witness)
    require(old["kind"]=="sealed-048" and old["role"]==role
            and old["legacy"]==legacy_hash(proof.legacy_image),"Wrong legacy backup or application role")
    return old


def check_restored(db,store,role,proof,origins=(),web=None):
    with db.transaction():
        db.execute("SET TRANSACTION ISOLATION LEVEL REPEATABLE READ, READ ONLY")
        require(preflight(db,store,origins,web,role)==48,"Only an isolated old restore can be verified")
        old=verified_source(role,proof)
        require(old["facts"]==fingerprint(db,store,48),"Restored 048 facts, files or grants differ")


def post_path(proof):
    return proof.snapshot.with_name(proof.snapshot.name+".056")


def unique(pairs):
    require(len(dict(pairs))==len(pairs),"Duplicate JSON field")
    return dict(pairs)


def brand(db, origins=(), web=None):
    rows=db.execute("SELECT config_value FROM t_config WHERE lower(btrim(config_key))='careers_site'").fetchall()
    require(len(rows)<=1,"Duplicate brand keys")
    for (raw,) in rows:
        require(len(raw.encode())<=60000,"Oversized brand setting")
        site=json.loads(raw,object_pairs_hook=unique)
        keys={k+suffix for k in ("name","intro","headline","about","footer") for suffix in ("","En","Tw")}
        keys.update({"logo","hero","contact","privacy","registration","website","accent"})
        require(isinstance(site,dict) and set(site)<=keys,"Unrecognized public setting")
        for key,value in site.items():
            require(isinstance(value,str) and len(value)<=(2000 if key.startswith("about") else 512),"Invalid value")
            if not value:
                continue
            if key=="accent":
                require(re.fullmatch("#[0-9a-fA-F]{6}",value),"Invalid brand color")
            if key in ("logo","hero","website","privacy"):
                url=urlsplit(value)
                require(not any(x in value for x in ("\\","%","..","#","?")) and not url.username
                        and (value.startswith("/") and not value.startswith("//")
                             or url.scheme=="https" and "https://"+url.netloc in origins)
                        and not re.match(r"^/(api|portal)(/|$)",url.path,re.I),"Untrusted brand link")
                if key in ("logo","hero"):
                    require(re.fullmatch(r"/(careers|brand)/[a-zA-Z0-9/_-]+\.(png|jpe?g|webp)",url.path),"Invalid image")
                    if web and not url.scheme:
                        from continuity import safe_child
                        data=read_file(safe_child(web,url.path[1:]))
                        require(len(data)<=5*1024*1024 and (data.startswith((b"\x89PNG\r\n\x1a\n",b"\xff\xd8\xff"))
                                or data[:4]==b"RIFF" and data[8:12]==b"WEBP"),"Invalid or oversized brand image")


def preflight(db,store,origins=(),web=None,role=None):
    require(db.info.server_version//10000==16,"PostgreSQL 16 required")
    installed=db.execute("SELECT to_regclass('public.t_transfer_batch') IS NOT NULL").fetchone()[0]
    version=56 if installed else 48
    check_inventory(db,inventory() if installed else inventory(HERE/"inventory-048.csv"))
    check_actions(db,version)
    check_schema(db,version)
    if role is not None:
        check_role(db,role)
    require(shutil.disk_usage(store).free>db.execute("SELECT pg_database_size(current_database())").fetchone()[0],
            "Insufficient snapshot space")
    for _ in files(db,store):
        pass
    brand(db,origins,web)
    return version


def script(number):
    path,=(HERE/"migrations").glob(f"{number:03}_*.sql")
    return re.sub(r"(?im)^(BEGIN|COMMIT);\s*$","",path.read_text(encoding="utf8"))


def apply(db,store,role,origins=(),web=None,*,proof=None):
    with db.transaction():
        db.execute("SET LOCAL lock_timeout='5s'")
        db.execute("SET LOCAL search_path=public")
        db.execute("LOCK TABLE t_recruiting_company,t_employee,t_menu,t_config IN ACCESS EXCLUSIVE MODE")
        prior=preflight(db,store,origins,web,role)
        if prior==48:
            old=verified_source(role,proof)
            require(old["database"]==identity(db) and old["admission"]==marker(proof.admission)
                    and old["facts"]==fingerprint(db,store,48),"Source changed after the 048 seal")
            for number in range(49,57):
                db.execute(script(number))
                db.execute("SET CONSTRAINTS ALL IMMEDIATE")
            grant=sql.Identifier(role)
            db.execute(sql.SQL("GRANT SELECT,INSERT,UPDATE,DELETE ON ALL TABLES IN SCHEMA public TO {}").format(grant))
            db.execute(sql.SQL("GRANT USAGE ON ALL SEQUENCES IN SCHEMA public TO {}").format(grant))
            require(preflight(db,store,origins,web,role)==56,"Incomplete migration")
            current=fingerprint(db,store,56)
            verify_legacy_rows(db,old["facts"],current)
            require(current["files"]==old["facts"]["files"] and old["admission"]==marker(proof.admission),
                    "Independent file or maintenance marker changed")
            # Write an independent, immutable post-migration receipt before committing. A crash
            # before commit leaves schema 048, so a new sealed snapshot can be used to resume.
            result=dict(kind="migrated-056",prior=digest(canonical(old)),facts=current)
            atomic(post_path(proof),canonical(signed_record(result,proof.witness)))
        return prior


def rollback_plan(db,opened,*,store=None,role=None,proof=None,origins=(),web=None):
    if opened or proof is None or role is None or store is None:
        return "FORWARD_ONLY"
    try:
        with db.transaction():
            db.execute("SET LOCAL search_path=public")
            version=preflight(db,store,origins,web,role)
            old=verified_source(role,proof)
            require(old["database"]==identity(db) and old["admission"]==marker(proof.admission),
                    "Wrong instance or reopened admission")
            expected=old["facts"]
            if version==56:
                upgraded=read_record(post_path(proof),proof.witness)
                require(upgraded["kind"]=="migrated-056" and upgraded["prior"]==digest(canonical(old)),
                        "Wrong post-migration receipt")
                expected=upgraded["facts"]
            require(fingerprint(db,store,version)==expected and marker(proof.admission)==old["admission"],
                    "Changes since maintenance")
    except (ValueError,KeyError,TypeError,OSError,psycopg.Error):
        return "FORWARD_ONLY"
    return "RESTORE_SEALED_SET"


if __name__=="__main__":
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument("mode",choices=("check","seal","apply","plan"))
    parser.add_argument("--database",required=True)
    parser.add_argument("--port",required=True,type=int)
    parser.add_argument("--user",required=True)
    parser.add_argument("--app-role",required=True)
    parser.add_argument("--files",type=Path,required=True)
    parser.add_argument("--web",type=Path,required=True)
    parser.add_argument("--trusted-origin",action="append",default=[])
    parser.add_argument("--admission",type=Path,required=True)
    parser.add_argument("--never-opened",action="store_true")
    parser.add_argument("--snapshot",type=Path)
    parser.add_argument("--legacy-image",type=Path)
    parser.add_argument("--witness",type=Path)
    args=parser.parse_args()
    try:
        require(1<=args.port<=65535 and re.fullmatch("[A-Za-z0-9_-]+",args.database),"Explicit local target required")
        marker(args.admission)
        proof=None
        if args.mode=="seal" or args.snapshot or args.legacy_image or args.witness:
            require(args.snapshot and args.legacy_image and args.witness,"Snapshot, legacy image and witness required")
            proof=Seal(args.snapshot,args.legacy_image,read_file(args.witness),args.admission)
        with psycopg.connect(host="127.0.0.1",hostaddr="127.0.0.1",port=args.port,user=args.user,dbname=args.database,
                password=os.getenv("OPENATS_MAINTENANCE_PASSWORD") or getpass.getpass("Local maintenance password: "),
                autocommit=True,connect_timeout=5,options="-c search_path=public") as db:
            require(not db.execute("SELECT 1 FROM pg_stat_activity WHERE datname=current_database() AND pid<>pg_backend_pid() "
                                   "AND backend_type='client backend' LIMIT 1").fetchone(),"Stop source clients")
            if args.mode=="plan":
                print(rollback_plan(db,not args.never_opened,store=args.files,role=args.app_role,
                                    proof=proof,origins=args.trusted_origin,web=args.web))
            elif args.mode=="seal":
                seal(db,args.files,args.app_role,proof,args.trusted_origin,args.web)
                print("Sealed schema 048. Keep isolated.")
            elif args.mode=="apply":
                prior=apply(db,args.files,args.app_role,args.trusted_origin,args.web,proof=proof)
                print(f"{prior:03} -> 056. Keep isolated until validation.")
            elif proof is not None:
                check_restored(db,args.files,args.app_role,proof,args.trusted_origin,args.web)
                print("Verified legacy 048 restoration. Keep isolated until approval.")
            else:
                print("Preflight schema",preflight(db,args.files,args.trusted_origin,args.web,args.app_role))
    except (ValueError,KeyError,TypeError,psycopg.Error,OSError) as failure:
        raise SystemExit("Upgrade blocked. "+(str(failure) if type(failure) is ValueError else type(failure).__name__)) from None
