"""Prepare eight separate candidate identities in the disposable database."""
import hashlib
import json
import math
import secrets
import urllib.request


def prepare(url, conn):
    opener = urllib.request.build_opener(urllib.request.ProxyHandler({}))

    def post(path, body, session=None, denied=False):
        headers = {"Content-Type":"application/json"}
        if session:
            headers["X-Portal-Session"] = session
        req = urllib.request.Request(url+"/api/portal/"+path,json.dumps(body).encode(),headers)
        with opener.open(req,timeout=15) as response:
            result=json.load(response)
        if denied:
            if result["code"] == 0 or result.get("data") is not None:
                raise RuntimeError("Foreign application opened")
        elif result["code"] != 0:
            raise RuntimeError(f"{path}: {result.get('msg')}")
        return result.get("data")

    identities = []
    for n in range(8):
        email = f"reader{n}@example.invalid"
        proof = secrets.token_urlsafe(24)
        # Prepare the test challenge without external mail. Session issuance uses the account API.
        conn.execute("""INSERT INTO t_portal_account(email,proof_hash,proof_until)
                        VALUES(%s,%s,now()+interval '5 minutes')""",
                     (email,hashlib.sha256(proof.encode()).hexdigest()))
        account = post("account/login",dict(email=email,proof=proof,personal=secrets.token_hex(32),enroll=True))
        session = post("account/draft",dict(id=1),account)
        post("submit",dict(publicationId=1,revision=0,intentConfirmed=True,
                           answers=dict(name=f"Fixture {n}",EDUCATION="Demo",resumeText="Example CV")),session)
        items = post("account/mine",{},account)
        if len(items)!=1 or not items[0].get("applicationId"):
            raise RuntimeError("Expected exactly one formal application per candidate")
        identities.append(dict(email=email,account=account,session=session,
                               application=items[0]["applicationId"],access=items[0]["accessId"]))
    for index, identity in enumerate(identities):
        other=identities[(index+1)%len(identities)]
        post("account/open",dict(id=other["access"]),identity["account"],denied=True)
    return identities


def summarize(samples, out):
    rows=[]
    for label in ("account-mine","portal-profile"):
        group=[s for s in samples if s["label"]==label]
        if not group:
            raise RuntimeError(f"No samples for {label}")
        elapsed=sorted(int(s["elapsed"]) for s in group)
        rows.append(dict(endpoint=label,samples=len(group),errors=sum(s["success"]!="true" for s in group),
                         p95_ms=elapsed[math.ceil(.95*len(group))-1]))
    (out/"candidate-reads.json").write_text(json.dumps(rows,indent=2),encoding="utf8")
