"""Refresh the inventory from the reviewed authorization matrix."""
import csv
import re
from pathlib import Path

HERE = Path(__file__).resolve().parent
MATRIX = HERE.parents[2]/"server/src/test/resources/security/api-authorization.md"
FIRST_WAVE = {
    "/careers/jobs", "/offer/issue", "/portal/respond", "/offer/confirmArrival",
    "/portal/upload", "/portal/save", "/portal/submit", "/portal/supplement",
    "/portal/account/mine", "/portal/profile", "/application/queryPage", "/application/detail/{id}",
    "/application/advance", "/interview/schedule", "/portal/book", "/application/preview/{id}",
    "/application/download/{id}", "/application/report/query",
}
PLANS = {"/careers/jobs":"careers-jobs.jmx", "/offer/issue":"offer-last-seat.jmx",
         "/portal/account/mine":"candidate-reads.jmx", "/portal/profile":"candidate-reads.jmx"}

def export():
    routes = {}
    for line in MATRIX.read_text(encoding="utf8").splitlines():
        if not re.match(r"^\| (GET|POST|PUT|PATCH|DELETE) ",line):
            continue
        method,path,access,menu,handler,scope,_,evidence = [x.strip() for x in line.strip("|").split("|")]
        if (method,path) in routes:
            raise ValueError(f"Duplicate endpoint {method} {path}")
        plan = PLANS.get(path,"")
        status = "已编排" if plan else "首轮待编排" if path in FIRST_WAVE else "已登记"
        routes[method,path] = [method,path,access,menu,handler,scope,status,plan,evidence]
    if FIRST_WAVE - {path for _,path in routes}:
        raise ValueError("Planned endpoint missing from authorization matrix")
    with (HERE/"endpoints.csv").open("w",encoding="utf-8-sig",newline="") as f:
        writer=csv.writer(f,lineterminator="\n")
        writer.writerow(["方法","路径","入口权限","菜单编号","处理方法","对象范围","压测状态","JMeter计划","授权回归用例"])
        writer.writerows(routes[k] for k in sorted(routes,key=lambda k:(k[1],k[0])))
    print(len(routes),"endpoints")

if __name__=="__main__":
    export()
