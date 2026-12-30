"""Validate PostgreSQL 056 or correct its shipped menu components during an isolated maintenance window."""
import argparse
import getpass
import hmac
import json
import os
from pathlib import Path
import re
import secrets
from urllib.parse import urlsplit

import psycopg
from continuity import atomic, canonical, digest, files, head, read_file, require, signed_state, verify_admission
from inventory import inventory, check_inventory

HERE=Path(__file__).resolve().parent

# Independent 056 fingerprints, verified against the initial 056 release.
# Never bless drift by replacing them with output from an operating installation.
EXPECTED=(
        "ba2d59bbffad61aa72e10741b728bf691759ecf2db2be372842d6d0e894ae90b",
        "fcac372475a95a620e0bd9421516db69f6990fee80ee6d0f3b53b1a5c30cbfc2",
        "da12adaa905558ec2d73c54ab52db65711483084a9b69bc9a3fbe36eac3a727a",
        "a41e8e6ce20d53aabb09fb9c3b2b1e6b24b31d538704c0c50a8536c3d0ef14c5",
)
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


def check_schema(db):
    require(db.info.server_version//10000==16,"PostgreSQL 16 required")
    check_inventory(db,inventory())
    for label,actual,expected in zip(("columns","constraints","indexes","triggers"),contract(db),EXPECTED):
        require(actual==expected,"Unexpected "+label+" for schema 056")
    require(not db.execute("""SELECT 1 FROM pg_constraint WHERE connamespace='public'::regnamespace AND NOT convalidated
        UNION ALL SELECT 1 FROM pg_index i JOIN pg_class c ON c.oid=i.indrelid
            WHERE c.relnamespace='public'::regnamespace AND (NOT i.indisvalid OR NOT i.indisready)
        UNION ALL SELECT 1 FROM pg_trigger t JOIN pg_class c ON c.oid=t.tgrelid
            WHERE c.relnamespace='public'::regnamespace AND t.tgenabled NOT IN ('O','A') LIMIT 1""").fetchone(),
        "Inactive database enforcement")
    # Compare the enforcement bodies to the trusted, offline release, including delivery eligibility.
    baseline=(HERE/"baseline.sql").read_text("utf8")
    for name in ("openats_assert_current_visit","openats_purpose_anchor","openats_erase_resume",
                 "openats_recovery_fact","openats_transfer_allowed"):
        definition=re.search(r"CREATE FUNCTION "+name+r"\([^)]*\).*? AS (\$\w*\$)(.*?)\1;",baseline,re.S)
        row=db.execute("""SELECT prosrc,prosecdef FROM pg_proc WHERE pronamespace='public'::regnamespace
            AND proname=%s""",(name,)).fetchall()
        require(definition and len(row)==1 and not row[0][1]
                and row[0][0].replace("\r\n","\n")==definition.group(2),"Missing or changed "+name)
    require(db.execute("""SELECT h.version=count(e.position) AND h.version=coalesce(max(e.position),0)
        AND coalesce(bool_and(e.source=h.source AND e.version=e.position),true)
        FROM t_recovery_change h LEFT JOIN t_recovery_change e ON e.position>0
        WHERE h.position=0 GROUP BY h.version,h.source""").fetchone()==(True,), "Inconsistent recovery log")
    check_actions(db)


def check_actions(db):
    codes=[code for _,code in ACTIONS.values()]
    rows=db.execute("""SELECT menu_id,parent_id,context_menu_id,menu_type,perms_type,api_perms,
                      web_perms,disabled_flag,deleted_flag FROM t_menu
        WHERE menu_id=ANY(%s) OR api_perms=ANY(%s) OR web_perms=ANY(%s) ORDER BY menu_id""",
        (list(ACTIONS),codes,codes)).fetchall()
    require(rows==[(ident,parent,parent,3,1,action,action,False,False)
        for ident,(parent,action) in ACTIONS.items()],"Unexpected menu assignment or disabled action")


def check_role(db,role):
    require(db.execute("""SELECT 1 FROM pg_roles r WHERE rolname=%s AND rolcanlogin AND NOT rolsuper
        AND NOT rolcreatedb AND NOT rolcreaterole AND NOT rolreplication AND NOT rolbypassrls
        AND has_table_privilege(r.oid,'v_flow_node','SELECT')
        AND has_schema_privilege(r.oid,'public','USAGE') AND NOT has_schema_privilege(r.oid,'public','CREATE')
        AND has_function_privilege(r.oid,'public.openats_transfer_allowed()','EXECUTE')
        AND (SELECT count(*)=95 AND bool_and(has_table_privilege(r.oid,c.oid,'SELECT')
                 AND has_table_privilege(r.oid,c.oid,'INSERT') AND has_table_privilege(r.oid,c.oid,'UPDATE')
                 AND has_table_privilege(r.oid,c.oid,'DELETE'))
              FROM pg_class c WHERE c.relnamespace='public'::regnamespace AND c.relkind='r')
        AND (SELECT bool_and(has_sequence_privilege(r.oid,c.oid,'USAGE'))
              FROM pg_class c WHERE c.relnamespace='public'::regnamespace AND c.relkind='S')""",(role,)).fetchone(),
        "Application role unavailable, overprivileged or missing required permissions")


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


# Only these shipped 056 page components can be corrected. URL, identity and
# organization fields never come from an executable file or a caller-supplied mapping.
PAGES = {
    26:(50,"/menu/list","/authorization/menu/menu-list.vue","/permission/menu/menu-list.vue"),
    76:(45,"/organization/role","/authorization/role/role-list.vue","/permission/role/role-list.vue"),
    81:(213,"/support/operate-log/operate-log-list","/audit/operate-log/operate-log-list.vue","/audit/operation/operation-list.vue"),
    109:(50,"/config/config-list","/settings/config/config-list.vue","/system/config/config-list.vue"),
    110:(50,"/setting/dict","/settings/dict/dict-list.vue","/system/dictionary/dictionary-list.vue"),
    143:(213,"/support/login-log/login-log-list","/identity/login-log/login-log-list.vue","/auth/history/history-list.vue"),
    206:(111,"/support/heart-beat/heart-beat-list","/operations/heartbeat/heartbeat-list.vue","/system/health/health-list.vue"),
    214:(213,"/support/login-fail","/identity/login-fail/login-fail-list.vue","/auth/login-fail/login-fail-list.vue"),
    250:(213,"/support/level3protect/level3-protect-config-index","/settings/security-policy/security-policy.vue","/system/security-policy/security-policy.vue"),
}


def menu_preview(db):
    """Validate the complete seed scope before returning any change, including on replays."""
    check_schema(db)
    rows=db.execute("""SELECT menu_id,parent_id,menu_type,path,component,frame_flag
        FROM t_menu ORDER BY menu_id""").fetchall()
    by_id={row[0]:row for row in rows}
    changes=[]
    for ident,(parent,path,before,after) in PAGES.items():
        row=by_id.get(ident)
        require(row and row[1:4]==(parent,2,path) and not row[5] and row[4] in (before,after),
                f"Menu conflict at {ident}")
        require(not any(i!=ident and (url==path or view in (before,after))
                        for i,_,_,url,view,_ in rows),f"Conflicting route at {ident}")
        if row[4]==before:
            changes.append(dict(id=ident,path=path,before=before,after=after))
    return dict(schema="056",changes=changes,digest=digest(canonical([head(db),changes])))


def menu_apply(db,expected,*,stage=None,cutoff=None,witness=None):
    """Compare a fresh plan under the write lock. Staged restores also require signed provenance."""
    require(isinstance(expected,str) and re.fullmatch("[0-9a-f]{64}",expected),"Invalid preview digest")
    if stage is not None:
        require(db.info.transaction_status==psycopg.pq.TransactionStatus.IDLE,"Restore correction needs its own transaction")
    receipt=None
    with db.transaction():
        db.execute("SET LOCAL lock_timeout='5s'")
        db.execute("LOCK TABLE t_menu IN SHARE ROW EXCLUSIVE MODE")
        if stage is not None:
            require(cutoff and witness,"Restoration proof required")
            require(not stage.is_symlink() and not stage.is_junction(),"Unexpected restore directory")
            state=json.loads(read_file(stage/"reconciliation.json"),object_pairs_hook=unique)
            verify_admission(db,stage,state,cutoff,witness)
        plan=menu_preview(db)
        if not plan["changes"]:
            return []
        require(hmac.compare_digest(expected,plan["digest"]),"Stale preview, repeat menu-preview")
        for item in plan["changes"]:
            ident=item["id"]
            parent,path,before,after=PAGES[ident]
            changed=db.execute("""UPDATE t_menu SET component=%s
                WHERE menu_id=%s AND parent_id=%s AND menu_type=2 AND path=%s
                    AND component=%s AND NOT frame_flag""",(after,ident,parent,path,before))
            require(changed.rowcount==1,"Menu changed during update")
        db.execute("SET CONSTRAINTS ALL IMMEDIATE")
        require(not menu_preview(db)["changes"],"Incomplete menu correction")
        if stage is not None:
            updated=signed_state(db,state,witness)
            verify_admission(db,stage,updated,cutoff,witness)
            receipt=stage/("menu-"+secrets.token_hex(8))
            atomic(receipt,canonical(updated))
    if receipt:
        receipt.replace(stage/"reconciliation.json")
    return [item["id"] for item in plan["changes"]]


def check(db,store,role,origins=(),web=None):
    check_role(db,role)
    plan=menu_preview(db)
    for _ in files(db,store):
        pass
    brand(db,origins,web)
    return plan


def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument("mode",choices=("check","menu-preview","menu-apply"))
    parser.add_argument("--database",required=True)
    parser.add_argument("--port",required=True,type=int)
    parser.add_argument("--user",required=True)
    parser.add_argument("--app-role",required=True)
    for name in ("files","web","admission"):
        parser.add_argument("--"+name,type=Path,required=True)
    parser.add_argument("--trusted-origin",action="append",default=[])
    parser.add_argument("--preview-digest")
    parser.add_argument("--stage",type=Path)
    parser.add_argument("--cutoff",type=Path)
    parser.add_argument("--witness",type=Path)
    args=parser.parse_args()
    require(1<=args.port<=65535 and re.fullmatch("[A-Za-z0-9_-]+",args.database),"Explicit local target required")
    require(read_file(args.admission).strip()==b"ISOLATED","Seal the source first")
    require(args.files.is_dir() and args.web.is_dir(),"Missing private or web directory")
    with psycopg.connect(host="127.0.0.1",hostaddr="127.0.0.1",port=args.port,dbname=args.database,user=args.user,
            password=os.getenv("OPENATS_MAINTENANCE_PASSWORD") or getpass.getpass("Local DB password: "),
            autocommit=True,connect_timeout=5,options="-c search_path=public -c timezone=UTC") as db:
        require(not db.execute("SELECT 1 FROM pg_stat_activity WHERE datname=current_database() AND pid<>pg_backend_pid() "
                               "AND backend_type='client backend' LIMIT 1").fetchone(),"Stop other clients first")
        with db.transaction():
            db.execute("SET TRANSACTION ISOLATION LEVEL REPEATABLE READ, READ ONLY")
            plan=check(db,args.files,args.app_role,args.trusted_origin,args.web)
        if args.mode=="check":
            require(not plan["changes"],"Pending seed corrections. Run menu-preview.")
            print("056 schema, actions, menu, runtime role and files verified.")
        elif args.mode=="menu-preview":
            print(json.dumps(plan,ensure_ascii=False))
        else:
            options={}
            parents={args.admission.parent.resolve(),args.files.parent.resolve()}
            stages=[p for p in parents if (p/"reconciliation.json").exists()]
            if args.stage or args.cutoff or args.witness or stages:
                require(args.stage and args.cutoff and args.witness,"Supply stage, cutoff and witness")
                require(args.stage.resolve() in parents and all(p==args.stage.resolve() for p in stages),
                        "Mismatched restoration stage")
                options=dict(stage=args.stage,cutoff=json.loads(read_file(args.cutoff)),witness=read_file(args.witness))
            require(read_file(args.admission).strip()==b"ISOLATED","Isolation changed")
            changed=menu_apply(db,args.preview_digest,**options)
            print(json.dumps(dict(schema="056",updated=changed)))


if __name__=="__main__":
    try:
        main()
    except (ValueError,KeyError,TypeError,psycopg.Error,OSError) as failure:
        reason=str(failure) if type(failure) is ValueError and len(str(failure))<=100 else type(failure).__name__
        raise SystemExit("Check stopped. Remain isolated. "+reason) from None
