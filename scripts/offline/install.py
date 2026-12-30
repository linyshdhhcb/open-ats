"""Install one private OpenATS instance. Requires Python 3.11+ and a local Linux Docker engine."""
import argparse
import getpass
import hashlib
import json
import os
from pathlib import Path
import re
import secrets
import shutil
import socket
import subprocess
import sys
import time
import urllib.request

# Generated from release.json for standalone verification without importing unverified files.
VERSION = "0.6.1"
SCHEMA = 56
HERE = Path(__file__).resolve().parent
LABEL = "org.openats.offline"
ENDPOINT = "http://127.0.0.1:{}"


def require(condition, message):
    if not condition:
        raise ValueError(message)


def digest(path):
    with path.open("rb") as data:
        return hashlib.file_digest(data, "sha256").hexdigest()


def verify(folder, expected):
    manifest = folder / "manifest.json"
    require(not manifest.is_symlink() and digest(manifest) == expected, "Manifest digest mismatch")
    document = json.loads(manifest.read_text(encoding="utf-8"))
    require(document["format"] == 1 and document["version"] == VERSION and document["schema"] == SCHEMA, "Unsupported distribution")
    paths = set()
    for file in folder.rglob("*"):
        require(not file.is_symlink(), "Symlinks are not supported")
        if file.is_dir() or file == manifest:
            continue
        key = file.relative_to(folder).as_posix()
        meta = document["files"].get(key)
        require(meta and file.is_file() and file.stat().st_size == meta["size"] and digest(file) == meta["sha256"],
                "Unexpected or modified release file: " + key)
        paths.add(key)
    require(paths == set(document["files"]), "Missing release files: " + str(set(document["files"]) - paths))
    return {service: item["id"] for service, item in document["images"].items()}


def docker(*args, data=None, check=True, timeout=120):
    command = ["docker", *map(str, args)]
    result = subprocess.run(command, input=data, capture_output=True, timeout=timeout)
    if check and result.returncode:
        # Do not echo SQL, application logs or bootstrap material.
        raise RuntimeError("Docker command failed: " + args[0] + " (" + str(result.returncode) + ")")
    return result.stdout.decode("utf-8", "replace").strip()


def local_engine():
    endpoint = os.environ.get("DOCKER_HOST") or docker("context", "inspect", "--format",
                                                       "{{.Endpoints.docker.Host}}")
    require(endpoint.startswith(("npipe://", "unix://")), "Use a local Docker context")
    require(docker("info", "--format", "{{.OSType}}/{{.Architecture}}") in ("linux/x86_64", "linux/amd64"),
            "A Linux x86-64 Docker engine is required")


def write_private(path, value):
    with path.open("x", encoding="utf-8", newline="\n") as output:
        if os.name != "nt":
            path.chmod(0o600)
        output.write(value)


def mount(path, target, writable=False):
    require("," not in str(path) and not path.is_symlink(), "Invalid mount path")
    return "type=bind,source=" + str(path) + ",target=" + target + ("" if writable else ",readonly")


def initial_hash(image, password):
    require(12 <= len(password) <= 64 and all(re.search(pattern, password) for pattern in
            (r"[A-Z]", r"[a-z]", r"[0-9]", r"[^a-zA-Z0-9]")) and not any(c in password for c in "\r\n\0"),
            "Use 12–64 characters with upper/lower case, digits and punctuation")
    output = docker("run", "--pull", "never", "--rm", "-i", "--network", "none", "--read-only",
                    "--log-driver", "none", "--mount", mount(HERE / "bootstrap", "/bootstrap"),
                    image, "java", "-cp", "/bootstrap:/bootstrap/*", "InitPassword",
                    data=(password + "\n").encode())
    require(re.fullmatch(r"[a-f0-9]{32} \$argon2id\$[A-Za-z0-9=/+$,]+", output), "Administrator initialization failed")
    return output.split()


def policy(path):
    config = json.loads(path.read_text(encoding="utf-8"))
    require(set(config) == {"recruiting", "offer"} and set(config["recruiting"]) == {"approvals"}
            and set(config["offer"]) == {"rules"}, "Expected recruiting.approvals and offer.rules")
    for rule in config["offer"]["rules"]:
        require(rule.get("approvalMode") in ("SINGLE", "EXEMPT") and isinstance(rule.get("issueEnabled"), bool)
                and rule.get("companyId") and rule.get("departmentId") and rule.get("version"), "Incomplete offer policy")
    settings = json.dumps({"openats": config}, ensure_ascii=False, separators=(",", ":"))
    require("$" not in settings and len(settings.encode()) < 24000, "Invalid settings or interpolation")
    return settings


class Installation:
    def __init__(self, root, images, instance, port):
        require(re.fullmatch("oats-[a-f0-9]{16}", instance), "Invalid installation identifier")
        require(1024 <= port <= 65535 and port != 5308, "Choose an unused local port other than 5308")
        self.root, self.images, self.instance, self.port = root, images, instance, port
        self.label = LABEL + "=" + instance
        self.origin = ENDPOINT.format(port)

    def name(self, service):
        return self.instance + "-" + service

    def owned(self, kind, name):
        found = docker(kind, "inspect", "--format",
                       '{{index .Config.Labels "org.openats.offline"}}' if kind == "container"
                       else '{{index .Labels "org.openats.offline"}}', name, check=False)
        require(found == self.instance, "Missing or unrelated " + kind + ": " + name)

    def remove(self, service):
        name = self.name(service)
        if docker("container", "inspect", "--format", "{{.Id}}", name, check=False):
            self.owned("container", name)
            docker("stop", "--time", "45", name)
            docker("rm", name)

    def stop(self):
        for service in ("web", "app", "cache", "db"):
            self.remove(service)

    def run(self, service, flags, command=(), *, ingress=False):
        name = self.name(service)
        self.owned("network", self.instance)
        require(docker("network", "inspect", "--format", "{{.Internal}}", self.instance) == "true",
                "Installation network must be internal")
        docker("create", "--pull", "never", "--name", name, "--label", self.label, "--network", self.instance,
               "--network-alias", service, "--security-opt", "no-new-privileges", "--log-opt", "max-size=10m",
               "--log-opt", "max-file=3", *flags, self.images[service], *command)
        if service == "web" or ingress:
            # Docker skips published ports on internal-only networks. Only the reverse proxy or the
            # isolated maintenance DB uses this extra bridge, without inter-container or NAT egress.
            ingress = self.name("entry")
            self.owned("network", ingress)
            options = json.loads(docker("network","inspect","--format","{{json .Options}}",ingress))
            require(all(options.get("com.docker.network.bridge." + key) == "false"
                        for key in ("enable_ip_masquerade","enable_icc")), "Invalid ingress bridge")
            docker("network", "connect", ingress, name)
        docker("start", name)

    def sql(self, statement):
        return docker("exec", "-u", "postgres", "-i", self.name("db"), "psql", "-X", "-qAt",
                      "-v", "ON_ERROR_STOP=1", "-U", "postgres", "-d", "openats", data=statement.encode())

    def start_db(self, maintenance_port=None):
        self.owned("volume", self.name("pgdata"))
        options = []
        if maintenance_port is not None:
            gate = self.root / "admission/ADMISSION"
            require(gate.is_file() and not gate.is_symlink() and gate.read_bytes().strip() == b"ISOLATED",
                    "Seal the instance before maintenance")
            require(1024 <= maintenance_port <= 65535 and maintenance_port not in (5308,self.port), "Invalid maintenance port")
            for service in ("app","web","cache","db"):
                require(not docker("container","inspect","--format","{{.Id}}",self.name(service),check=False),
                        "Stop all services before database maintenance")
            options = ["-p","127.0.0.1:" + str(maintenance_port) + ":5432"]
        self.run("db", ["--mount", mount(self.root / "db-owner", "/run/db-owner"),
                       "-e", "POSTGRES_PASSWORD_FILE=/run/db-owner", "-e", "POSTGRES_DB=openats",
                       "-v", self.name("pgdata") + ":/var/lib/postgresql/data", *options], ingress=bool(options))
        for _ in range(90):
            if "accepting connections" in docker("exec", self.name("db"), "pg_isready", "-h", "127.0.0.1",
                                                "-U", "postgres", "-d", "openats", check=False):
                return
            time.sleep(1)
        raise RuntimeError("PostgreSQL unavailable. Check container " + self.name("db"))

    def initialize(self, password, checksum):
        require(not self.root.exists() and HERE not in self.root.parents, "Choose a new directory outside the release")
        require(shutil.disk_usage(self.root.parent).free > 3 * 1024 ** 3, "At least 3 GiB of free disk space required")
        with socket.socket() as sock:
            sock.bind(("127.0.0.1", self.port))
        docker("image", "load", "-i", HERE / "runtime.tar", timeout=900)
        for image in self.images.values():
            require(docker("image", "inspect", "--format", "{{.Id}}", image) == image, "Missing runtime image")
        uid, encoded = initial_hash(self.images["app"], password)
        self.root.mkdir(mode=0o700)
        for name in ("admission", "transfers", "uploads", "logs"):
            (self.root / name).mkdir(mode=0o700)
        db, cache = secrets.token_hex(32), secrets.token_hex(32)
        write_private(self.root / "db-owner", secrets.token_hex(32))
        write_private(self.root / "app.properties", f"OPENATS_DB_PASSWORD={db}\nOPENATS_REDIS_PASSWORD={cache}\n")
        write_private(self.root / "cache.conf", f'bind 0.0.0.0\nrequirepass {cache}\nsave ""\nappendonly no\n')
        # The private 0700 parent blocks traversal. The receiving containers run under their own UIDs.
        if os.name != "nt":
            for name in ("db-owner", "cache.conf"):
                (self.root / name).chmod(0o644)
        write_private(self.root / "policy.json", '{"recruiting":{"approvals":[]},"offer":{"rules":[]}}\n')
        write_private(self.root / "instance.json", json.dumps({"instance": self.instance, "port": self.port,
                                                             "manifest": checksum}))
        docker("network", "create", "--internal", "--label", self.label, self.instance)
        docker("network", "create", "--label", self.label, "--opt", "com.docker.network.bridge.enable_ip_masquerade=false",
               "--opt", "com.docker.network.bridge.enable_icc=false", self.name("entry"))
        docker("volume", "create", "--label", self.label, self.name("pgdata"))
        self.start_db()
        require(self.sql("SELECT to_regclass('public.t_employee') IS NULL;") == "t", "Target database must be empty")
        self.sql((HERE / "baseline.sql").read_text(encoding="utf-8"))
        self.sql(f"""
            BEGIN;
            LOCK TABLE public.t_employee IN SHARE ROW EXCLUSIVE MODE;
            INSERT INTO public.t_employee(employee_id,employee_uid,login_name,login_pwd,actual_name,department_id,
                                          disabled_flag,deleted_flag,administrator_flag)
            SELECT 1,'{uid}','admin','{encoded}','OpenATS Admin',1,false,false,true
            WHERE NOT EXISTS(SELECT FROM public.t_employee) AND EXISTS(
              SELECT FROM public.t_department WHERE department_id=1 AND department_name='OpenATS');
            CREATE ROLE openats_app LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE NOREPLICATION PASSWORD '{db}';
            REVOKE CREATE ON SCHEMA public FROM PUBLIC;
            GRANT USAGE ON SCHEMA public TO openats_app;
            GRANT SELECT,INSERT,UPDATE,DELETE ON ALL TABLES IN SCHEMA public TO openats_app;
            GRANT USAGE,SELECT ON ALL SEQUENCES IN SCHEMA public TO openats_app;
            COMMIT;
        """)
        require(self.sql("SELECT count(*) FROM public.t_employee WHERE employee_id=1 AND administrator_flag;") == "1",
                "The first administrator could not be initialized")
        write_private(self.root / "admission/ADMISSION", "OPEN\n")
        self.start_services()

    def check_open(self):
        gate = self.root / "admission/ADMISSION"
        require(gate.is_file() and not gate.is_symlink() and gate.stat().st_size<=32 and
                gate.read_text(encoding="utf-8").strip()=="OPEN", "Maintenance isolation in effect")

    def start_services(self):
        self.check_open()
        settings = policy(self.root / "policy.json")
        self.run("cache", ["--mount", mount(self.root / "cache.conf", "/run/cache.conf")],
                 ["redis-server", "/run/cache.conf"])
        variables = {"OPENATS_BIND": "0.0.0.0", "OPENATS_WEB_ORIGIN": self.origin,
                     "OPENATS_DB_HOST": "db", "OPENATS_DB_USER": "openats_app", "OPENATS_DB_NAME": "openats",
                     "OPENATS_REDIS_HOST": "cache", "OPENATS_STORAGE": "/data/uploads/", "OPENATS_LOG_DIR": "/data/logs",
                     "OPENATS_TRANSFER_DIRECTORY": "/run/transfers",
                     "OPENATS_ADMISSION_FILE": "/run/openats/ADMISSION", "SPRING_PROFILES_ACTIVE": "prod",
                     "SPRING_CONFIG_ADDITIONAL_LOCATION": "file:/run/app.properties", "SPRING_APPLICATION_JSON": settings}
        options = [flag for key, value in variables.items() for flag in ("-e", key + "=" + value)]
        for path, target, writable in [(HERE / "server.jar", "/opt/openats.jar", False),
                                      (self.root / "app.properties", "/run/app.properties", False),
                                      (self.root / "admission", "/run/openats", False),
                                      (self.root / "transfers", "/run/transfers", False),
                                      (self.root / "uploads", "/data/uploads", True),
                                      (self.root / "logs", "/data/logs", True)]:
            options.extend(["--mount", mount(path, target, writable)])
        self.run("app", ["--user", str(os.getuid()) if os.name!="nt" else "65534:65534", "--read-only", "--tmpfs", "/tmp:size=256m", "--cap-drop", "ALL", *options],
                 ["java", "-XX:ActiveProcessorCount=2", "-Xmx384m", "-Djava.awt.headless=true", "-jar", "/opt/openats.jar"])
        self.run("web", ["-p", "127.0.0.1:" + str(self.port) + ":8080", "--read-only",
                         "--tmpfs", "/tmp:size=64m", "--user", "101:101", "--cap-drop", "ALL",
                         "--mount", mount(HERE / "web", "/usr/share/nginx/html"),
                         "--mount", mount(HERE / "nginx.conf", "/etc/nginx/nginx.conf")],
                 ["nginx", "-g", "daemon off;"])
        opener = urllib.request.build_opener(urllib.request.ProxyHandler({}))
        for _ in range(240):
            try:
                with opener.open(self.origin + "/api/login/getTwoFactorLoginFlag", timeout=2) as reply:
                    if json.load(reply).get("code") == 0:
                        print("Ready", self.origin, self.instance)
                        return
            except (OSError, ValueError):
                pass
            if docker("inspect", "--format", "{{.State.Running}}", self.name("app")) != "true":
                break
            time.sleep(1)
        raise RuntimeError("Readiness check failed. Check local logs for " + self.instance)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("command", choices=["verify", "init", "start", "restart", "stop", "status", "seal", "maintenance"])
    parser.add_argument("--root", type=Path)
    parser.add_argument("--sha256")
    parser.add_argument("--maintenance-port", type=int, default=18437)
    parser.add_argument("--port", type=int, default=18436)
    args = parser.parse_args()
    if args.command=="verify":
        verify(HERE, args.sha256)
        print("Verified")
        return
    local_engine()
    require(args.root and not args.root.is_symlink(), "Use a dedicated --root directory")
    root = args.root.resolve()
    if args.command=="init":
        images = verify(HERE, args.sha256)
        require(sys.stdin.isatty(), "Initialize the administrator in a local interactive terminal")
        password = getpass.getpass("Initial administrator password: ")
        require(password == getpass.getpass("Confirm password: "), "Passwords do not match")
        app = Installation(root, images, "oats-" + secrets.token_hex(8), args.port)
        app.initialize(password, args.sha256)
        return
    state = json.loads((root / "instance.json").read_text(encoding="utf-8"))
    app = Installation(root, {}, state["instance"], state["port"])
    if args.command=="maintenance":
        app.images = verify(HERE, state["manifest"])
        app.start_db(args.maintenance_port)
        print("Maintenance database ready on 127.0.0.1", args.maintenance_port)
        return
    if args.command=="status":
        print(docker("ps", "-a", "--filter", "label=" + app.label, "--format", "{{.Names}} {{.Status}}"))
        return
    if args.command=="seal":
        staging = root / "admission" / ("seal-" + secrets.token_hex(8))
        write_private(staging, "ISOLATED\n")
        staging.replace(root / "admission/ADMISSION")
    if args.command in ("stop","seal","restart"):
        app.stop()
    if args.command in ("start","restart"):
        app.images = verify(HERE, state["manifest"])
        app.check_open()
        policy(root / "policy.json")
        app.start_db()
        app.start_services()


if __name__ == "__main__":
    try:
        main()
    except (ValueError, RuntimeError, OSError, subprocess.TimeoutExpired) as error:
        sys.exit(str(error))
