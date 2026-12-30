"""Run only against a verified local release. Own a fresh Docker volume and isolated network."""
import hashlib
import json
import os
from pathlib import Path
import secrets
import socket
import subprocess
import sys
import tempfile
from urllib.request import build_opener, ProxyHandler

HERE=Path(__file__).resolve().parents[2]
sys.path.insert(0,str(HERE/"scripts/offline"))
import install


def port():
    with socket.socket() as s:
        s.bind(("127.0.0.1",0))
        return s.getsockname()[1]


def check_db(site):
    assert site.sql("SELECT count(*) FROM t_employee WHERE administrator_flag")=="1"
    assert site.sql("SELECT count(*) FROM t_recruiting_assignment")=="0"
    assert site.sql("SELECT count(*) FROM t_interview_invite_item")=="0"
    assert site.sql("SELECT count(*) FROM t_menu WHERE menu_id=430")=="1"
    assert site.sql("SELECT count(*) FROM t_role_menu")=="0"


def exercise(release, checksum):
    images=install.verify(release,checksum)
    assert install.digest(release/"install.py")==install.digest(HERE/"scripts/offline/install.py")
    install.HERE=release
    install.local_engine()
    for metadata in json.loads((release/"manifest.json").read_text(encoding="utf8"))["images"].values():
        previous=install.docker("image","inspect","--format","{{.Id}}",metadata["name"],check=False)
        assert not previous or metadata["id"]==previous,"Refuse to change a different local tag"
    with tempfile.TemporaryDirectory(prefix="openats-056-") as temp:
        private=Path(temp)
        site=install.Installation(private/"instance",images,"oats-"+secrets.token_hex(8),port())
        try:
            site.initialize(secrets.token_urlsafe(28)+"1!xZ",checksum)
            check_db(site)
            client=build_opener(ProxyHandler({}))
            def site_request():
                with client.open(site.origin+"/api/portal/account/site",data=b"{}",timeout=15) as response:
                    return json.load(response)
            assert site_request()["code"]==0
            assert "testCandidateEmail" not in site_request()["data"]
            site.sql("INSERT INTO t_dict(dict_name,dict_code) VALUES ('isolated','offline056')")
            site.stop()
            site.start_db()
            site.start_services()
            assert site.sql("SELECT count(*) FROM t_dict WHERE dict_code='offline056'")=="1"
            check_db(site)
            site.stop()
            gate=site.root/"admission/ADMISSION"
            gate.write_text("ISOLATED",encoding="ascii")
            try:
                site.check_open()
            except ValueError:
                pass
            else:
                raise AssertionError("Isolated application admitted")
            maintenance=port()
            site.start_db(maintenance)
            common=["--database","openats","--user","postgres","--port",str(maintenance)]
            tools=release/"maintenance"
            env={k:v for k,v in os.environ.items() if not k.startswith(("PG","OPENATS_"))}
            env["OPENATS_MAINTENANCE_PASSWORD"]=(site.root/"db-owner").read_text(encoding="utf8")
            def run(name,*args):
                command=[sys.executable,"-B",str(tools/(name+".py")),*map(str,args)]
                result=subprocess.run(command,env=env,capture_output=True,timeout=150)
                if result.returncode:
                    raise AssertionError((name,args[0],result.stderr.decode(errors="replace")[-180:]))
                return result.stdout
            result=run("upgrade","check",*common,"--app-role","openats_app","--files",site.root/"uploads",
                       "--web",release/"web","--admission",gate)
            assert b"056" in result or b"56" in result
            key=private/"key"
            witness=private/"witness"
            cutoff=private/"cutoff"
            snap=private/"B.oats"
            for out in (key,witness):
                run("continuity","key","--output",out)
            take=[*common,"--files",site.root/"uploads","--key",key,"--config",site.root/"policy.json","--source-stopped"]
            info=json.loads(run("continuity","backup",*take,"--output",snap))
            run("continuity","seal",*take,"--image",snap,"--witness",witness,"--output",cutoff)
            site.sql("CREATE DATABASE isolated_stage")
            common[1]="isolated_stage"
            replay=[*common,"--app-role","openats_app","--source",info["source"],"--image",snap,"--key",key]
            run("continuity","preflight",*replay)
            ready=["--cutoff",cutoff,"--witness",witness]
            stage=private/"stage"
            status=json.loads(run("continuity","restore",*replay,*ready,"--base",snap,"--output",stage))
            assert status["status"]=="ISOLATED" and status["unknown"]==0
            run("continuity","verify",*common,*ready,"--stage",stage)
            assert (stage/"ADMISSION").read_bytes().strip()==b"ISOLATED"
            print("056 install, no implicit grants, restart, isolation, maintenance, backup, cutoff, preflight and recovery verified.")
        finally:
            site.stop()
            for kind,name in (("volume",site.name("pgdata")),("network",site.name("entry")),("network",site.instance)):
                if install.docker(kind,"inspect","--format","{{.Name}}",name,check=False):
                    site.owned(kind,name)
                    install.docker(kind,"rm",name)


if __name__=="__main__":
    if not __debug__:
        raise RuntimeError("Run with assertions enabled")
    exercise(Path(sys.argv[1]).resolve(),sys.argv[2])
