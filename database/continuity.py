"""Offline single-enterprise continuity tools. No web entry point or executable archive entries."""
import argparse
from datetime import datetime, timezone
from hashlib import sha256
import hmac
import io
import json
import os
from pathlib import Path, PurePosixPath
import re
import secrets
import shutil
import stat
import tempfile
import uuid
import zipfile

from cryptography.exceptions import InvalidTag
from cryptography.hazmat.primitives.ciphers.aead import AESGCM
import psycopg
from psycopg import sql
from inventory import check_inventory, inventory, LOCAL_ONLY

MAGIC = b"OpenATS-059-v1\0"
MAX_SIZE = 256 * 1024**2
MAX_ITEMS = 10000
SCHEMA = 59
PRIVATE = {
    "t_employee": {"login_pwd"},
    "t_portal_account": {"personal_hash", "proof_hash", "proof_until", "session_hash", "session_until"},
    "t_portal_access": {"reference_hash", "proof_hash", "proof_until", "session_hash",
                        "session_until", "pending_email", "new_proof_hash", "review_email", "review_ticket_hash", "review_proof_hash"},
}


def require(condition, message):
    if not condition:
        raise ValueError(message)


def canonical(value):
    return json.dumps(value, ensure_ascii=False, sort_keys=True, separators=(",", ":")).encode()


def digest(data):
    return sha256(data).hexdigest()


def signature(value, key):
    require(len(key) == 32, "Invalid independent key")
    return hmac.digest(key, b"openats-cutoff-v1\0" + canonical(value), "sha256").hex()


def head(db):
    value = db.execute("SELECT source::text,version FROM t_recovery_change WHERE position=0").fetchone()
    require(value, "Missing instance head")
    return value


def facts(db, high):
    return [list(r) for r in db.execute("""
        SELECT position,source::text,object_type,object_key,operation,version,
               (extract(epoch from happened_at)*1000000)::bigint
        FROM t_recovery_change WHERE position BETWEEN 1 AND %s ORDER BY position
    """,(high,))]


def journal(db, key):
    """An independent custodian seals the final head *after* the source has stopped writing."""
    with db.transaction():
        db.execute("SET TRANSACTION ISOLATION LEVEL REPEATABLE READ, READ ONLY")
        source, high = head(db)
        events = facts(db,high)
    proof = dict(source=source, high=high, events=events)
    proof["signature"] = signature(proof,key)
    validate_journal(dict(source=source,position=0),proof,key)
    return proof


def validate_journal(base, proof, key):
    source, high = proof["source"], proof["high"]
    require(source == base["source"] and high >= base["position"], "Wrong source or stale cutoff")
    events = {}
    for row in proof["events"]:
        i = row[0]
        require(row[1] == source and i == row[5] and 1 <= i <= high, "Invalid position")
        require(events.setdefault(i, row) == row, "Conflicting recovery fact")
    require(len(events) == high, "Incomplete recovery interval")
    if "ledger" in base:
        prefix=[events[n] for n in range(1,base["position"]+1)]
        require(digest(canonical(prefix))==base["ledger"],"Snapshot and cutoff histories diverge")
    normalized = dict(source=source,high=high,events=[events[n] for n in sorted(events)])
    require(hmac.compare_digest(signature(normalized,key),proof["signature"]), "Untrusted cutoff")
    return high


def safe_child(root, name):
    relative = PurePosixPath(name)
    require(name and str(relative) == name and name != "." and not relative.is_absolute()
            and not any(c in name for c in (":", "\\", "\0")) and ".." not in relative.parts,
            "Invalid relative path")
    path = root
    for part in relative.parts:
        path = path / part
        require(not path.is_symlink() and not path.is_junction() and part == part.rstrip(". ")
                and not PurePosixPath(part).is_absolute(), "Unsafe path")
    require(path.resolve().is_relative_to(root.resolve()), "Outside private store")
    return path


def read_file(path):
    require(path.is_file() and not path.is_symlink() and path.stat().st_size <= MAX_SIZE, "Missing or oversized file")
    with path.open("rb") as src:
        data = src.read(MAX_SIZE+1)
    require(len(data) <= MAX_SIZE, "Oversized file")
    return data


def atomic(path, data):
    require(not path.exists() and not path.is_symlink(), "Refusing overwrite")
    require(shutil.disk_usage(path.parent).free > len(data) + 1024**2, "Insufficient capacity")
    with tempfile.NamedTemporaryFile(dir=path.parent,delete=False) as f:
        tmp = Path(f.name)
        try:
            f.write(data)
            f.flush()
            os.fsync(f.fileno())
            f.close()
            os.link(tmp,path)
        finally:
            f.close()
            tmp.unlink(missing_ok=True)


def dictionary(db):
    queries = {
        "columns": """SELECT table_name,column_name,data_type,is_nullable,is_identity,identity_generation,
                       character_maximum_length,numeric_precision,numeric_scale
                       FROM information_schema.columns WHERE table_schema='public' ORDER BY 1,2""",
        "constraints": """SELECT conrelid::regclass::text,conname,pg_get_constraintdef(oid),convalidated
                           FROM pg_constraint WHERE connamespace='public'::regnamespace ORDER BY 1,2""",
        "indexes": "SELECT indexdef FROM pg_indexes WHERE schemaname='public' ORDER BY 1",
        "triggers": """SELECT pg_get_triggerdef(oid) FROM pg_trigger
                         WHERE NOT tgisinternal AND tgrelid IN (SELECT oid FROM pg_class
                         WHERE relnamespace='public'::regnamespace) ORDER BY 1""",
    }
    return {name:[list(r) for r in db.execute(query)] for name,query in queries.items()}


def privileges(db):
    return [list(r) for r in db.execute("""SELECT table_name,grantee,privilege_type
        FROM information_schema.table_privileges WHERE table_schema='public' ORDER BY 1,2,3""")]


def sequences(db):
    rows = db.execute("""SELECT c.relname,a.attname,s.relname FROM pg_class c
        JOIN pg_attribute a ON a.attrelid=c.oid AND a.attnum>0 AND NOT a.attisdropped
        JOIN pg_class s ON s.oid=pg_get_serial_sequence(quote_ident(c.relname),a.attname)::regclass
        WHERE c.relnamespace='public'::regnamespace AND c.relkind='r' ORDER BY 1,2""").fetchall()
    result = {}
    for table,column,name in rows:
        if db.execute("SELECT has_sequence_privilege(%s,'SELECT')",(name,)).fetchone()[0]:
            state = db.execute(sql.SQL("SELECT last_value,is_called FROM {}").format(sql.Identifier(name))).fetchone()
        else:
            state = db.execute("SELECT coalesce(last_value,start_value),last_value IS NOT NULL FROM pg_sequences "
                               "WHERE schemaname='public' AND sequencename=%s",(name,)).fetchone()
        result[name] = [table,column,*state]
    return result


def fields(name, entry, portable):
    return [c for c in entry["columns"].split() if not portable or c not in PRIVATE.get(name,())]


def contents(db, name, columns, portable, *, pending=None):
    identifiers = sql.SQL(",").join(map(sql.Identifier,columns))
    if portable and name=="t_portal_access":
        identifiers=sql.SQL(",").join(
            sql.SQL("CASE WHEN review_state IN ('PENDING','APPROVED') THEN 'INVALID' ELSE review_state END")
            if column=="review_state" else sql.Identifier(column) for column in columns)
    if pending is not None and name=="t_transfer_batch":
        # Only the signed batch can differ from its REQUESTED row in the immutable export.
        mask=sql.SQL("direction='EXPORT' AND package_id={}").format(sql.Literal(uuid.UUID(pending)))
        replacements={"digest":None,"delivered_at":None,"status":"REQUESTED"}
        identifiers=sql.SQL(",").join(
            sql.SQL("CASE WHEN {} THEN {} ELSE {} END").format(mask,sql.Literal(value),sql.Identifier(c))
            if c in replacements else sql.Identifier(c) for c,value in
            ((c,replacements.get(c)) for c in columns))
    where = sql.SQL("")
    if portable and name == "t_config":
        where = sql.SQL(" WHERE lower(btrim(config_key))='careers_site'")
    # Ordered text COPY preserves exact numeric, null, escaped newlines, JSON and original bytea.
    statement = sql.SQL("COPY (SELECT {} FROM {} t {} ORDER BY to_jsonb(ROW({}))::text COLLATE \"C\") TO STDOUT").format(
        identifiers,sql.Identifier(name),where,identifiers)
    data = bytearray()
    with db.cursor().copy(statement) as stream:
        for row in stream:
            data.extend(row)
            require(len(data)<=MAX_SIZE, "Table exceeds offline limit")
    return bytes(data)


def files(db, root):
    for key, size in db.execute("SELECT file_key,file_size FROM t_file ORDER BY file_key"):
        path = safe_child(root,key)
        data = read_file(path)
        require(len(data)==size, "File length changed")
        yield "files/"+key,data


def originals(db):
    result = {}
    for table, key, binary in (("t_resume_asset","asset_id","pdf"),("t_onboarding_event","event_id","document")):
        query = sql.SQL("SELECT {},{} FROM {} WHERE {} IS NOT NULL").format(
            *map(sql.Identifier,(key,binary,table,binary)))
        for ident, data in db.execute(query):
            result[f"{table}/{ident}"] = [len(data),digest(data)]
    return result


def batch_grant(db, package, policy, *, status="REQUESTED"):
    require(policy is not None, "Current deployment policy required")
    row = db.execute("""
        SELECT b.company_id,b.actor_id,b.assignment_id,b.recipient,b.position,
               a.role_code,c.approval_ref,c.company_name,a.actions,a.fields
        FROM t_transfer_batch b JOIN t_recruiting_assignment a USING(company_id,assignment_id)
        JOIN t_recruiting_company c ON c.company_id=b.company_id
        JOIN t_employee e ON e.employee_id=b.actor_id
        JOIN t_recruiting_member m ON m.employee_id=e.employee_id AND m.company_id=b.company_id
        WHERE b.package_id=%s AND b.direction='EXPORT' AND b.status=%s
          AND a.employee_id=b.actor_id AND a.revoked_at IS NULL AND a.department_id IS NULL
          AND a.valid_until>=b.valid_until AND b.valid_until>clock_timestamp()
          AND a.role_code IN ('R03','R04') AND 'TRANSFER_EXPORT'=ANY(string_to_array(a.actions,','))
          AND NOT e.deleted_flag AND NOT e.disabled_flag AND m.department_id=e.department_id
          AND b.scope='COMPANY_WITH_ORIGINALS' AND b.purpose='OFFLINE_RELOCATION'
          AND b.source=(SELECT source FROM t_recovery_change WHERE position=0)
          AND openats_transfer_allowed()
          AND EXISTS (SELECT FROM t_role_employee re JOIN t_role_menu rm USING(role_id)
            JOIN t_menu mu USING(menu_id) JOIN t_role r USING(role_id)
            WHERE re.employee_id=b.actor_id AND mu.menu_id=430 AND NOT mu.disabled_flag AND NOT mu.deleted_flag)
        """,(package,status)).fetchone()
    require(row and row[4]==head(db)[1], "Export authorization expired or changed")
    employer,actor,_,recipient,_,role,ref,name,actions,fields=row
    approvals=json.loads(read_file(policy))["recruiting"]["approvals"]
    matches=[a for a in approvals if a.get("approvalRef")==ref]
    require(len(matches)==1,"No unique deployment approval")
    approved=matches[0]
    departments=[d for d, in db.execute("SELECT department_id FROM t_recruiting_department "
                                       "WHERE company_id=%s ORDER BY department_id",(employer,))]
    require(approved.get("companyName")==name and departments==sorted(approved.get("departmentIds",[]))
            and actor in approved.get("memberEmployeeIds",[]) and actor in approved.get("transferEmployeeIds",[])
            and recipient==approved.get("transferRecipient") and set(actions.split(","))<=set(approved.get("actions",[]))
            and set(filter(None,fields.split(",")))<=set(approved.get("fields",[]))
            and (role!="R03" or actor in approved.get("managerEmployeeIds",[]))
            and (not any(a.startswith("PRIVACY_") and a!="PRIVACY_REGISTER" for a in actions.split(","))
                 or actor in approved.get("privacyEmployeeIds",[])), "Deployment approval changed")
    return row


def capture(db, root, config, output, key, package=None):
    portable = package is not None
    catalog = inventory()
    archive = io.BytesIO()
    total = 0
    with db.transaction(), zipfile.ZipFile(archive,"w",compression=zipfile.ZIP_STORED) as z:
        db.execute("SET TRANSACTION ISOLATION LEVEL REPEATABLE READ, READ ONLY")
        db.execute("SET LOCAL timezone='UTC'")
        check_inventory(db,catalog)
        source, position = head(db)
        grant = batch_grant(db,package,config) if portable else None
        manifest = dict(format=1, schema=SCHEMA, source=source, position=position,
                        kind="enterprise" if portable else "backup", package=str(package or uuid.uuid4()),
                        company=grant[0] if grant else None, time=datetime.now(timezone.utc).isoformat(),
                        dictionary=dictionary(db), sequences=sequences(db), originals=originals(db),
                        ledger=digest(canonical(facts(db,position))),
                        grants=[] if portable else privileges(db), entries={}, counts={}, omitted={})
        def add(name,data):
            nonlocal total
            total += len(data)
            require(total<=MAX_SIZE and len(manifest["entries"])<MAX_ITEMS, "Offline capacity exceeded")
            manifest["entries"][name]=[len(data),digest(data)]
            z.writestr(name,data)
        for name,item in catalog.items():
            if portable and item["policy"] in LOCAL_ONLY:
                manifest["omitted"][name] = item["policy"]
                continue
            data=contents(db,name,fields(name,item,portable),portable)
            manifest["counts"][name]=data.count(b"\n")
            add("tables/"+name+".copy",data)
        for name,data in files(db,root):
            add(name,data)
        if not portable:
            require(config is not None,"Deployment configuration required")
            add("deployment/config",read_file(config))
        for name,data in files(db,root):
            require(manifest["entries"][name]==[len(data),digest(data)],"File drift during snapshot")
        z.writestr("manifest.json",canonical(manifest))
    nonce=secrets.token_bytes(12)
    sealed=MAGIC+nonce+AESGCM(key).encrypt(nonce,archive.getvalue(),MAGIC)
    require(len(sealed)<=MAX_SIZE,"Offline capacity exceeded")
    require(head(db)==(source,position),"Source changed during capture")
    if portable:
        require(grant==batch_grant(db,package,config),"Grant changed during capture")
    atomic(output,sealed)
    if portable:
        try:
            with db.transaction():
                db.execute("SELECT company_id FROM t_recruiting_company WHERE company_id=%s FOR UPDATE",(grant[0],))
                require(grant==batch_grant(db,package,config),"Authorization changed")
                require(db.execute("""UPDATE t_transfer_batch SET status='READY',digest=%s
                    WHERE package_id=%s AND direction='EXPORT' AND status='REQUESTED'""",
                    (digest(sealed),package)).rowcount==1,"Export no longer available")
        except Exception:
            output.unlink(missing_ok=True)
            raise
    return manifest


def unpack(path,key,source):
    sealed=read_file(path)
    require(len(key)==32 and sealed.startswith(MAGIC),"Not an encrypted OpenATS package")
    n=len(MAGIC)
    try:
        content=AESGCM(key).decrypt(sealed[n:n+12],sealed[n+12:],MAGIC)
        with zipfile.ZipFile(io.BytesIO(content)) as z:
            entries=z.infolist()
            require(len(entries)<=MAX_ITEMS+1 and sum(i.file_size for i in entries)<=MAX_SIZE,"Archive limit")
            data={}
            for i in entries:
                safe_child(Path("."),i.filename)
                require(i.compress_type==zipfile.ZIP_STORED and not i.is_dir() and i.filename not in data
                        and not stat.S_ISLNK(i.external_attr>>16),"Unsafe archive entry")
                data[i.filename]=z.read(i)
    except (InvalidTag,zipfile.BadZipFile) as error:
        raise ValueError("Package authentication failed") from error
    require("manifest.json" in data,"Missing manifest")
    manifest=json.loads(data.pop("manifest.json"))
    require(manifest["source"]==source and manifest["schema"]==SCHEMA and manifest["format"]==1,"Wrong source or format")
    require(manifest["kind"] in ("enterprise","backup"),"Unknown package")
    portable=manifest["kind"]=="enterprise"
    require((not portable)==("deployment/config" in data),"Wrong configuration scope")
    catalog=inventory()
    expect={k for k,v in catalog.items() if not portable or v["policy"] not in LOCAL_ONLY}
    require({f"tables/{k}.copy" for k in expect}=={k for k in data if not k.startswith("files/") and k!="deployment/config"},
            "Incomplete table coverage")
    require(manifest["entries"]=={k:[len(v),digest(v)] for k,v in data.items()},"Invalid checksum")
    require(manifest["counts"]=={k:data[f"tables/{k}.copy"].count(b"\n") for k in expect},"Invalid counts")
    return manifest,data


def inspect(path,key,source):
    return unpack(path,key,source)[0]


def seal_cutoff(db, root, config, latest, key, witness):
    """Bind the independent final head to the reviewed *business* image, including non-journaled writes."""
    require(key != witness, "Independent witness key required")
    proof = journal(db,witness)
    manifest = inspect(latest,key,proof["source"])
    require(manifest["position"]==proof["high"],"New business image required")
    portable = manifest["kind"]=="enterprise"
    validate_journal(manifest,proof,witness)
    delivery=None
    with db.transaction():
        db.execute("SET TRANSACTION ISOLATION LEVEL REPEATABLE READ, READ ONLY")
        db.execute("SET LOCAL timezone='UTC'")
        catalog=inventory()
        check_inventory(db,catalog)
        if portable:
            grant=batch_grant(db,manifest["package"],config,status="DELIVERED")
            row=db.execute("""SELECT digest,delivered_at::text FROM t_transfer_batch
                WHERE package_id=%s AND direction='EXPORT' AND valid_until>clock_timestamp()""",
                (manifest["package"],)).fetchone()
            require(row and row[0]==digest(read_file(latest)) and row[1],"Missing recipient acknowledgement")
            delivery=dict(company=grant[0],actor=grant[1],assignment=grant[2],recipient=grant[3],
                          digest=row[0],time=row[1])
        else:
            require(config is not None and digest(read_file(config))==manifest["entries"]["deployment/config"][1],"Deployment changed")
        for name in manifest["counts"]:
            data=contents(db,name,fields(name,catalog[name],portable),portable,
                          pending=manifest["package"] if portable else None)
            require(digest(data)==manifest["entries"]["tables/"+name+".copy"][1],"Business delta required: "+name)
        for name,data in files(db,root):
            require(digest(data)==manifest["entries"][name][1],"Independent file changed")
        require(head(db)==(proof["source"],proof["high"]),"Source not frozen")
    record=dict(proof=proof,latest=digest(read_file(latest)),kind=manifest["kind"],package=manifest["package"],
                manifest=digest(canonical(manifest)),delivery=delivery,
                files={n:v[1] for n,v in manifest["entries"].items() if n.startswith("files/")})
    return dict(record=record,signature=signature(record,witness))


def reconcile(base,latest,key,witness,cutoff,source):
    require(key!=witness and hmac.compare_digest(signature(cutoff["record"],witness),cutoff["signature"]),
            "Missing independent cutoff")
    start=inspect(base,key,source)
    record=cutoff["record"]
    high=validate_journal(start,record["proof"],witness)
    require(record["latest"]==digest(read_file(latest)), "Missing business delta")
    result,data=unpack(latest,key,source)
    validate_journal(result,record["proof"],witness)
    require(record["manifest"]==digest(canonical(result)) and result["position"]==high
            and result["kind"]==record["kind"]==start["kind"]
            and result["company"]==start["company"] and result["package"]==record["package"],
            "Mismatched business snapshot")
    return result,data


def load_table(db,name,item,portable,data):
    cols=fields(name,item,portable)
    names=sql.SQL(",").join(map(sql.Identifier,cols))
    table=sql.Identifier(name)
    staged=portable and name in ("t_employee","t_portal_access")
    if staged:
        db.execute(sql.SQL("CREATE TEMP TABLE transfer_rows ON COMMIT DROP AS SELECT {} FROM {} WITH NO DATA")
                   .format(names,table))
    target=sql.Identifier("transfer_rows") if staged else table
    with db.cursor().copy(sql.SQL("COPY {} ({}) FROM STDIN").format(target,names)) as stream:
        stream.write(data)
    if staged:
        key=sql.Identifier("login_pwd" if name=="t_employee" else "reference_hash")
        fresh=sql.SQL("''") if name=="t_employee" else sql.SQL("encode(sha256(gen_random_uuid()::text::bytea),'hex')")
        db.execute(sql.SQL("INSERT INTO {} ({},{}) OVERRIDING SYSTEM VALUE SELECT {},{} FROM transfer_rows")
                   .format(table,names,key,names,fresh))
        db.execute("DROP TABLE transfer_rows")


def restore_data(db, manifest, data, app_role=None, delivery=None):
    """Owner-only. The caller created an empty database for this operation; all changes are transactional."""
    require(not db.execute("""SELECT 1 FROM pg_class WHERE relnamespace='public'::regnamespace
        UNION ALL SELECT 1 FROM pg_proc WHERE pronamespace='public'::regnamespace LIMIT 1""").fetchone(),
            "Target is not empty")
    portable=manifest["kind"]=="enterprise"
    baseline=Path(__file__).with_name("baseline.sql").read_text(encoding="utf8")
    db.execute(re.sub(r"(?im)^(?:BEGIN|COMMIT);\s*$","",baseline))
    db.execute("SET LOCAL timezone='UTC'")
    check_inventory(db,inventory())
    require(dictionary(db)==manifest["dictionary"],"Schema mismatch")
    if app_role:
        role=sql.Identifier(app_role)
        for command in ("GRANT USAGE ON SCHEMA public TO {}",
                        "GRANT SELECT,INSERT,UPDATE,DELETE ON ALL TABLES IN SCHEMA public TO {}",
                        "GRANT USAGE ON ALL SEQUENCES IN SCHEMA public TO {}"):
            db.execute(sql.SQL(command).format(role))
    if not portable:
        require(privileges(db)==manifest["grants"],"Review restored database grants")
    db.execute("SET CONSTRAINTS ALL IMMEDIATE")
    # Defer only referential checks. Keep identity and visit consistency checks enabled.
    fks=db.execute("""SELECT conrelid::regclass::text,conname FROM pg_constraint
        WHERE connamespace='public'::regnamespace AND contype='f' AND NOT condeferrable""").fetchall()
    for table, constraint in fks:
        db.execute(sql.SQL("ALTER TABLE {} ALTER CONSTRAINT {} DEFERRABLE INITIALLY DEFERRED")
                   .format(sql.Identifier(table),sql.Identifier(constraint)))
    effects=db.execute("""SELECT tgrelid::regclass::text,tgname FROM pg_trigger
        WHERE tgname IN ('seed_company_flow','recovery_fact','trg_purpose_anchor')
          AND tgrelid IN (SELECT oid FROM pg_class WHERE relnamespace='public'::regnamespace)""").fetchall()
    for table,trigger in effects:
        db.execute(sql.SQL("ALTER TABLE {} DISABLE TRIGGER {}").format(sql.Identifier(table),sql.Identifier(trigger)))
    db.execute("SET CONSTRAINTS ALL DEFERRED")
    for name in ("t_department","t_config","t_menu","t_application_source","t_mail_template","t_recovery_change"):
        if name in manifest["counts"]:
            if name=="t_config" and portable:
                db.execute("DELETE FROM t_config WHERE lower(btrim(config_key))='careers_site'")
            else:
                db.execute(sql.SQL("DELETE FROM {}").format(sql.Identifier(name)))
    catalog=inventory()
    for name in sorted(manifest["counts"]):
        load_table(db,name,catalog[name],portable,data["tables/"+name+".copy"])
    db.execute("SET CONSTRAINTS ALL IMMEDIATE")
    for table,constraint in fks:
        db.execute(sql.SQL("ALTER TABLE {} ALTER CONSTRAINT {} NOT DEFERRABLE")
                   .format(sql.Identifier(table),sql.Identifier(constraint)))
    for table,trigger in effects:
        db.execute(sql.SQL("ALTER TABLE {} ENABLE TRIGGER {}").format(sql.Identifier(table),sql.Identifier(trigger)))
    require(dictionary(db)==manifest["dictionary"],"Restored constraints or indexes differ")
    require(head(db)==(manifest["source"],manifest["position"]),"Wrong source head")
    require(digest(canonical(facts(db,manifest["position"])))==manifest["ledger"],"History fingerprint mismatch")
    for name in manifest["counts"]:
        actual=contents(db,name,fields(name,catalog[name],portable),portable)
        require(actual==data["tables/"+name+".copy"],"Table drift: "+name)
    require(originals(db)==manifest["originals"],"Original file mismatch")
    local=sequences(db)
    require(set(local)==set(manifest["sequences"]),"Sequence mismatch")
    for seq,(name,column,value,called) in manifest["sequences"].items():
        require(local[seq][:2]==[name,column],"Sequence owner mismatch")
        if name not in manifest["counts"]:
            continue
        largest=db.execute(sql.SQL("SELECT max({}) FROM {}").format(
            sql.Identifier(column),sql.Identifier(name))).fetchone()[0]
        if largest is not None and largest>=value:
            value,called=largest,True
        db.execute("SELECT setval(%s::regclass,%s,%s)",(seq,value,called))
    if portable:
        # Keep original numeric identifiers to preserve attribution. A new deployment
        # grants fresh roles only after local identity verification.
        # Previously disabled subjects cannot be revived by a normal mapping. No password
        # or reusable authentication material is imported, including for former admins.
        db.execute("""UPDATE t_employee SET disabled_flag=true,administrator_flag=false,
            login_pwd=CASE WHEN disabled_flag OR deleted_flag THEN '!inactive'
                           WHEN administrator_flag THEN '!local-admin' ELSE '' END""")
        db.execute("DELETE FROM t_application_reader")
        db.execute("UPDATE t_team_item SET closed_at=clock_timestamp(),closed_by=actor_id WHERE closed_at IS NULL")
        db.execute("UPDATE t_talent_access SET until_at=least(until_at,clock_timestamp()),downloadable=false")
        if delivery:
            require(db.execute("""UPDATE t_transfer_batch SET status='DELIVERED',delivered_at=%s,digest=%s
                WHERE package_id=%s AND direction='EXPORT' AND status='REQUESTED' AND company_id=%s AND actor_id=%s
                AND assignment_id=%s AND recipient=%s""",(delivery["time"],delivery["digest"],manifest["package"],
                delivery["company"],delivery["actor"],delivery["assignment"],delivery["recipient"])).rowcount==1,
                "Receipt mismatch")
        db.execute("""INSERT INTO t_transfer_batch(package_id,source,direction,company_id,actor_id,assignment_id,
            recipient,scope,purpose,request_id,valid_until,position,status,digest)
            SELECT package_id,source,'IMPORT',company_id,actor_id,assignment_id,recipient,scope,purpose,
                request_id,valid_until,position,'ISOLATED',%s FROM t_transfer_batch
            WHERE package_id=%s AND direction='EXPORT'""",(digest(canonical(manifest)),manifest["package"]))
    # No restored login references, leases, old copies or implicit dispatch.
    db.execute("UPDATE t_guest_access SET session_hash=NULL,session_until=NULL,revoked_at=coalesce(revoked_at,clock_timestamp())")
    db.execute("UPDATE t_portal_account SET personal_hash=NULL,session_hash=NULL,session_until=NULL,proof_hash=NULL,proof_until=NULL")
    db.execute("""UPDATE t_portal_access SET account_id=NULL,review_ticket_hash=NULL,review_proof_hash=NULL,review_email=NULL,
        review_state=CASE WHEN review_state IN ('PENDING','APPROVED') THEN 'INVALID' ELSE review_state END,session_hash=NULL,session_until=NULL,proof_hash=NULL,
        proof_until=NULL,pending_email=NULL,new_proof_hash=NULL,
        reference_hash=encode(sha256(gen_random_uuid()::text::bytea),'hex')""")
    db.execute("""UPDATE t_interview_invite_item SET lease_until=NULL,
        status=CASE WHEN status='SENDING' THEN 'UNKNOWN' ELSE 'INVALID' END
        WHERE status IN ('SENDING','CLAIMED','QUEUED')""")
    db.execute("UPDATE t_transfer_batch SET status='REVOKED' WHERE status IN ('READY','REQUESTED','CLAIMED')")
    db.execute("""UPDATE t_privacy_request SET status='RECHECK',version=version+1,available_until=NULL,
        copy_digest=NULL,recheck_at=clock_timestamp() WHERE status='READY'""")
    db.execute("DELETE FROM t_report_snapshot")
    return db.execute("SELECT count(*) FROM t_interview_invite_item WHERE status='UNKNOWN'").fetchone()[0]


def preflight(db, image, key, source, app_role):
    """Exercise all typed COPY, FK, uniqueness and content checks in a rollback-only blank store."""
    manifest,data=unpack(image,key,source)
    with db.transaction(force_rollback=True):
        restore_data(db,manifest,data,app_role)
        refs={"files/"+k:size for k,size in db.execute("SELECT file_key,file_size FROM t_file")}
        require(refs=={k:len(v) for k,v in data.items() if k.startswith("files/")},"File relationship mismatch")
    return cutoff_summary(manifest)


def target_fingerprint(db):
    """Check the entire isolated result, including transformations performed after raw verification."""
    with db.transaction():
        db.execute("SET LOCAL timezone='UTC'")
        entries=inventory()
        check_inventory(db,entries)
        image={name:digest(contents(db,name,entry["columns"].split(),False)) for name,entry in entries.items()}
        return digest(canonical([image,dictionary(db),sequences(db),privileges(db)]))


def signed_state(db,state,witness):
    review={**state,"target":target_fingerprint(db)}
    review.pop("signature",None)
    return dict(review,signature=signature(review,witness))


def check_state(db,state,witness):
    fields={k:v for k,v in state.items() if k!="signature"}
    require(hmac.compare_digest(signature(fields,witness),state["signature"]),"Untrusted restoration state")
    require(state["target"]==target_fingerprint(db),"Target changed since reconciliation")


def restore(db, root, base, latest, key, witness, cutoff, source, app_role=None):
    manifest,data=reconcile(base,latest,key,witness,cutoff,source)
    package_digest=digest(canonical(manifest))
    root=root.absolute()
    pending=root.with_name(root.name+".pending-"+package_digest[:20])
    require(not root.is_symlink() and not root.is_junction() and not pending.is_symlink()
            and not pending.is_junction() and root.parent.resolve()==root.parent,"Invalid target parent")
    # A completed database with an interrupted directory switch is resumed only for the
    # same signed package. Never replace a pre-existing target, even for a valid export.
    for stage in (root,pending):
        receipt=stage/"reconciliation.json"
        if not receipt.is_file():
            continue
        state=json.loads(read_file(receipt))
        require(state["digest"]==package_digest and state["package"]==manifest["package"]
                and state["database"]==db.info.dbname and state["source"]==source,"Conflicting package or target")
        if stage==pending and not db.execute("SELECT to_regclass('public.t_recovery_change')").fetchone()[0]:
            # The transaction rolled back, while the already verified files survived.
            require(not root.exists(),"Existing target")
            break
        verify_admission(db,stage,state,cutoff,witness)
        if stage==pending:
            require(not root.exists(),"Existing target")
            pending.rename(root)
        return state
    require(not root.exists(),"Refusing existing store")
    require(shutil.disk_usage(root.parent).free>sum(len(v) for v in data.values())*2,"Insufficient target capacity")
    if not pending.exists():
        with tempfile.TemporaryDirectory(dir=root.parent) as temp:
            stage=Path(temp)/"isolated"
            stage.mkdir()
            (stage/"files").mkdir()
            for name,value in data.items():
                if name.startswith("files/") or name=="deployment/config":
                    path=safe_child(stage,name)
                    path.parent.mkdir(parents=True,exist_ok=True)
                    atomic(path,value)
            atomic(stage/"ADMISSION",b"ISOLATED\n")
            atomic(stage/"package",package_digest.encode())
            stage.rename(pending)
    require(read_file(pending/"package")==package_digest.encode()
            and read_file(pending/"ADMISSION").strip()==b"ISOLATED","Invalid interrupted staging area")
    for name,value in data.items():
        if name.startswith("files/") or name=="deployment/config":
            require(read_file(safe_child(pending,name))==value,"File verification failed")
    with db.transaction():
        unknown=restore_data(db,manifest,data,app_role,cutoff["record"]["delivery"])
        require(dict(files(db,pending/"files"))=={k:v for k,v in data.items() if k.startswith("files/")},
                "Unmatched files")
        state=signed_state(db,dict(source=source,package=manifest["package"],position=manifest["position"],
                    status="ISOLATED",unknown=unknown,digest=package_digest,database=db.info.dbname,
                    files={k:digest(v) for k,v in data.items() if k.startswith("files/")}),witness)
        tmp=pending/("reconciliation-"+secrets.token_hex(6))
        atomic(tmp,canonical(state))
        tmp.replace(pending/"reconciliation.json")
    require(not root.exists(),"Target appeared during restore")
    pending.rename(root)
    return state


def rebind(db, source, package, employee, uid, department, login, password, *, local_admin=False, assignments=()):
    """Local operator approves one stable identity. No access derived from matching names."""
    from argon2 import PasswordHasher
    require(len(password)>=12 and all(re.search(pattern,password) for pattern in
            (r"[a-z]",r"[A-Z]",r"[0-9]",r"[^a-zA-Z0-9]")), "Password policy not met")
    require(uid and re.fullmatch(r"[A-Za-z0-9_.-]{1,30}",login), "Invalid identity mapping")
    encoded=PasswordHasher(time_cost=2,memory_cost=16384,parallelism=1).hash(
        f"{password}_{uid.upper()}_{uid.lower()}")
    with db.transaction():
        require(head(db)[0]==source,"Source mismatch")
        require(db.execute("""SELECT 1 FROM t_transfer_batch WHERE source=%s AND package_id=%s
            AND direction='IMPORT' AND status='ISOLATED' FOR UPDATE""",(source,package)).fetchone(),"Not staged")
        available={x[0] for x in db.execute("""SELECT assignment_id FROM t_recruiting_assignment
            WHERE employee_id=%s AND revoked_at IS NULL AND (valid_until IS NULL OR valid_until>now()) FOR UPDATE""",
            (employee,))}
        require(set(assignments)<=available and len(assignments)==len(set(assignments)),"Invalid assignment mapping")
        if local_admin:
            require(not db.execute("SELECT 1 FROM t_employee WHERE administrator_flag LIMIT 1").fetchone(),
                    "A local administrator is already configured")
        require(db.execute("""UPDATE t_employee SET login_name=%s,login_pwd=%s,disabled_flag=false,administrator_flag=%s
            WHERE employee_id=%s AND employee_uid=%s AND department_id=%s AND NOT deleted_flag
              AND disabled_flag AND login_pwd=%s AND NOT administrator_flag
              AND NOT EXISTS(SELECT 1 FROM t_role_employee WHERE employee_id=%s)""",
            (login,encoded,local_admin,employee,uid,department,"!local-admin" if local_admin else "",employee)).rowcount==1,
            "Unverified or already mapped employee")
        # The source grant remains attributable. Omitted assignments expire and must be granted anew.
        db.execute("""UPDATE t_recruiting_assignment SET valid_until=clock_timestamp(),version=version+1
            WHERE employee_id=%s AND assignment_id=ANY(%s)""",(employee,list(available-set(assignments))))


def check_files_for_delivery(db, root):
    """Remove expired encrypted outputs only under the controlled, private package directory."""
    require(root.is_dir() and not root.is_symlink() and not root.is_junction(),"Private store unavailable")
    rows=db.execute("""SELECT b.package_id::text FROM t_transfer_batch b
        JOIN t_recruiting_assignment a USING(company_id,assignment_id)
        JOIN t_employee e ON b.actor_id=e.employee_id
        WHERE b.direction='EXPORT' AND (b.status IN ('REVOKED','DELIVERED') OR b.valid_until<=now()
            OR b.position<>(SELECT version FROM t_recovery_change WHERE position=0) OR a.revoked_at IS NOT NULL
            OR e.disabled_flag OR e.deleted_flag)""").fetchall()
    for (ident,) in rows:
        path=safe_child(root,ident+".oats")
        if path.is_file():
            path.unlink()
        db.execute("UPDATE t_transfer_batch SET status='REVOKED' WHERE package_id=%s AND direction='EXPORT' "
                   "AND status IN ('REQUESTED','READY','CLAIMED')",(ident,))
    return len(rows)


def verify_admission(db, root, state, proof, witness):
    check_state(db,state,witness)
    require(state["status"]=="ISOLATED" and state["database"]==db.info.dbname,"Unverified target")
    require(hmac.compare_digest(signature(proof["record"],witness),proof["signature"]), "Invalid cutoff")
    record=proof["record"]
    require(state["digest"]==record["manifest"] and state["files"]==record["files"]
            and record["package"]==state["package"] and record["proof"]["high"]==state["position"]
            and record["proof"]["source"]==state["source"]==head(db)[0], "Wrong source or cutoff")
    require(read_file(root/"ADMISSION").strip()==b"ISOLATED","Target not in isolation")
    current=facts(db,state["position"])
    require(current==record["proof"]["events"],"Cutoff facts differ from restored history")
    checks=[
        "SELECT 1 FROM t_portal_access WHERE session_hash IS NOT NULL OR proof_hash IS NOT NULL OR pending_email IS NOT NULL OR review_email IS NOT NULL OR review_ticket_hash IS NOT NULL OR review_proof_hash IS NOT NULL OR account_id IS NOT NULL",
        "SELECT 1 FROM t_guest_access WHERE session_hash IS NOT NULL OR revoked_at IS NULL",
        "SELECT 1 FROM t_portal_account WHERE personal_hash IS NOT NULL OR session_hash IS NOT NULL OR proof_hash IS NOT NULL",
        "SELECT 1 FROM t_interview_invite_item WHERE status IN ('SENDING','QUEUED','CLAIMED')",
        "SELECT 1 FROM t_transfer_batch WHERE status IN ('REQUESTED','READY','CLAIMED')",
        "SELECT 1 FROM t_privacy_request WHERE status='READY'",
        "SELECT 1 FROM pg_constraint WHERE connamespace='public'::regnamespace AND NOT convalidated",
    ]
    for query in checks:
        require(db.execute(query+" LIMIT 1").fetchone() is None,"Unresolved credentials, jobs or constraints")
    require({n:digest(v) for n,v in files(db,root/"files")}==state["files"],"File verification required")
    check_inventory(db,inventory())


def cutoff_summary(info):
    return {k:info[k] for k in ("source","position","kind","package","schema","time")}


def client():
    """No database, port, instance, key or restoration target is inferred from the application."""
    import getpass
    cli=argparse.ArgumentParser(description=__doc__)
    commands=cli.add_subparsers(dest="mode",required=True)
    for mode in ("key","backup","export","journal","seal","inspect","preflight","restore","verify","bind","clean"):
        command=commands.add_parser(mode)
        if mode not in ("key","inspect"):
            command.add_argument("--port",required=True,type=int)
            command.add_argument("--database",required=True)
            command.add_argument("--user",required=True)
        if mode in ("backup","export","inspect","preflight","restore","seal"):
            command.add_argument("--key",required=True,type=Path)
        if mode in ("restore","journal","seal","verify","bind"):
            command.add_argument("--witness",required=True,type=Path)
        if mode in ("backup","export","journal","seal","restore","key"):
            command.add_argument("--output",required=True,type=Path)
        if mode in ("restore","inspect","preflight","bind"):
            command.add_argument("--source",required=True,type=uuid.UUID)
        if mode in ("backup","export","seal","clean"):
            command.add_argument("--files",required=True,type=Path)
        if mode in ("backup","seal","export"):
            command.add_argument("--config",type=Path,required=True)
        if mode in ("export","bind"):
            command.add_argument("--package",required=True,type=uuid.UUID)
        if mode in ("restore","seal","inspect","preflight"):
            command.add_argument("--image",required=True,type=Path)
        if mode in ("restore","verify","bind"):
            command.add_argument("--cutoff",required=True,type=Path)
        if mode in ("verify","bind"):
            command.add_argument("--stage",required=True,type=Path)
        if mode=="restore":
            command.add_argument("--base",required=True,type=Path)
        if mode in ("restore","preflight"):
            command.add_argument("--app-role",required=True)
        if mode=="bind":
            command.add_argument("--assignment",action="append",type=int,default=[])
            command.add_argument("--local-admin",action="store_true",help="Reapprove the original active administrator only")
            for attr in ("employee","department","uid","login"):
                command.add_argument("--"+attr,required=True,type=int if attr in ("employee","department") else str)
        if mode in ("seal","backup","export"):
            command.add_argument("--source-stopped",required=True,action="store_true")
    args=cli.parse_args()
    mode=args.mode
    if mode=="key":
        atomic(args.output,secrets.token_bytes(32))
        return
    key=read_file(args.key) if hasattr(args,"key") else None
    witness=read_file(args.witness) if hasattr(args,"witness") else None
    if key is not None:
        require(len(key)==32 and key!=witness,"Invalid encryption material")
    if mode=="inspect":
        print(json.dumps(cutoff_summary(inspect(args.image,key,str(args.source)))))
        return
    require(1<=args.port<=65535 and re.fullmatch("[A-Za-z0-9_-]+",args.database),"Explicit local target required")
    with psycopg.connect(host="127.0.0.1",hostaddr="127.0.0.1",port=args.port,dbname=args.database,
            user=args.user,password=os.environ.get("OPENATS_MAINTENANCE_PASSWORD") or getpass.getpass("Local DB password: "),
            autocommit=True,connect_timeout=5,options="-c search_path=public -c timezone=UTC") as db:
        if mode not in ("inspect","journal"):
            require(db.execute("SELECT 1 FROM pg_stat_activity WHERE datname=current_database() "
                               "AND pid<>pg_backend_pid() AND backend_type='client backend' LIMIT 1").fetchone()
                    is None,"Stop application and other connections first")
        if mode in ("backup","export"):
            package=str(args.package) if mode=="export" else None
            dest=safe_child(args.output,package+".oats") if package else args.output
            print(json.dumps(cutoff_summary(capture(db,args.files,getattr(args,"config",None),dest,key,package))))
        elif mode=="journal":
            atomic(args.output,canonical(journal(db,witness)))
        elif mode=="clean":
            print("Expired or delivered batches:",check_files_for_delivery(db,args.files))
        elif mode=="seal":
            atomic(args.output,canonical(seal_cutoff(db,args.files,args.config,args.image,key,witness)))
        elif mode=="preflight":
            print(json.dumps(preflight(db,args.image,key,str(args.source),args.app_role)))
        elif mode=="restore":
            status=restore(db,args.output,args.base,args.image,key,witness,
                           json.loads(read_file(args.cutoff)),str(args.source),args.app_role)
            print(json.dumps({k:status[k] for k in ("status","package","position","unknown")}))
        elif mode=="verify":
            state=json.loads(read_file(args.stage/"reconciliation.json"))
            verify_admission(db,args.stage,state,json.loads(read_file(args.cutoff)),witness)
            print("ISOLATED. Local checks complete. Outstanding unknown deliveries:",state["unknown"])
            print("Review source fence, identity mappings, fresh Redis and delivery receipts before admission.")
        elif mode=="bind":
            state=json.loads(read_file(args.stage/"reconciliation.json"))
            verify_admission(db,args.stage,state,json.loads(read_file(args.cutoff)),witness)
            require(str(args.package)==state["package"] and str(args.source)==state["source"],"Wrong import batch")
            password=getpass.getpass("New staff password: ")
            require(password==getpass.getpass("Repeat password: "),"Password mismatch")
            with db.transaction():
                rebind(db,str(args.source),str(args.package),args.employee,args.uid,args.department,args.login,password,
                       local_admin=args.local_admin,assignments=args.assignment)
                db.execute("SET CONSTRAINTS ALL IMMEDIATE")
                new=signed_state(db,state,witness)
                receipt=args.stage/("binding-"+secrets.token_hex(8))
                atomic(receipt,canonical(new))
            receipt.replace(args.stage/"reconciliation.json")


if __name__=="__main__":
    try:
        client()
    except (ValueError,KeyError,TypeError,OSError,psycopg.Error) as error:
        # Never interpolate database errors, key material, applicant fields or storage paths.
        reason=str(error) if type(error) is ValueError and len(str(error))<=100 else type(error).__name__
        raise SystemExit("Operation stopped. Target must remain isolated. "+reason) from None
