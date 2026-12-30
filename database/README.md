# OpenATS 本机 PostgreSQL

以 PostgreSQL 16 为例，从 OpenATS 根目录运行 PowerShell。`baseline.sql` 只用于**全新的独立 UTF-8 开发库**，仅执行一次。不要在已有库执行或叠加旧脚本。应用启动时不会自动建表，也不会读取或迁移已有 MySQL 数据。

只做 T11 一次性本机演示时使用[预览启动器](../docs/guides/preview-deployment.md)，不必手动建库。旧隔离库新增表和序列后需要重新执行下方授权，已存在的对象授权不会自动覆盖新对象。

## 建库与授权

确认当前端口指向自己的开发实例。示例使用数据库管理员 `postgres` 建库，用普通账号 `openats_app` 运行应用。请将 PostgreSQL 的 `bin` 目录加入 PATH。`createuser` 会要求输入新账号的密码，后续连接提示输入的是管理员密码。

```powershell
& {
    $env:PGCLIENTENCODING = 'UTF8'
    $conn = @('-h', '127.0.0.1', '-p', '5432', '-U', 'postgres')
    createuser @conn --pwprompt --no-superuser --no-createdb --no-createrole openats_app
    if ($LASTEXITCODE -ne 0) { throw '账号创建失败，停止初始化' }
    createdb @conn --encoding=UTF8 --template=template0 openats
    if ($LASTEXITCODE -ne 0) { throw '建库失败，停止初始化' }
    psql @conn -X -v ON_ERROR_STOP=1 -d openats -f database/baseline.sql
    if ($LASTEXITCODE -ne 0) { throw '基线导入失败，停止授权' }
    $grants = @'
GRANT USAGE ON SCHEMA public TO openats_app;
GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA public TO openats_app;
GRANT USAGE ON ALL SEQUENCES IN SCHEMA public TO openats_app;
'@
    psql @conn -X -v ON_ERROR_STOP=1 -d openats -c $grants
    if ($LASTEXITCODE -ne 0) { throw '授权失败，检查开发库权限' }
}
```

账号或库名冲突时先核实目标，保留已有实例及数据。成功后按[快速启动](../README.md#本机快速启动)第 2 步设置 `OPENATS_DB_USER` 和 `OPENATS_DB_PASSWORD`，使用刚创建的应用账号。首次初始化只能在本机交互式终端运行，`OPENATS_DB_HOST` 须为 `127.0.0.1`。管理员的登录密码单独设置。

## 升级已有的 OpenATS 库

本次增加 270–275 六个管理端读取按钮，不改表结构。已有 OpenATS PostgreSQL 库只应用[增量脚本](migrations/001_management_read_permissions.sql)。全新库导入当前基线即可。

```powershell
$env:PGCLIENTENCODING = 'UTF8'
psql -X -v ON_ERROR_STOP=1 -h 127.0.0.1 -p 5432 -U openats_app -d openats -f database/migrations/001_management_read_permissions.sql
```

脚本在同一事务中校验父菜单、编号及权限编码。重复执行会跳过一致的按钮，遇到编号冲突或残留授权会回滚，请先核对本地自定义项。不会授予任何角色新权限，也不清理旧成员。切换前先核对自定义通配权限，在角色管理页按[操作分工](../docs/architecture/spring-security.md#菜单角色与成员读取)配置需要的读取按钮。仅有员工建档、消息选人权限时不需要查看全局角色目录。同步发布前后端并刷新登录资料。

## 隔离回归

需要 Python 3.12 及同一版本的 `initdb`、`pg_ctl`、`psql`。以普通用户运行。验证脚本新建仅监听回环地址的临时实例，使用随机端口和临时账户，结束后停止并清理，不使用 `OPENATS_DB_*` 指定的库。

```powershell
python -m venv .runtime/venv
.runtime/venv/Scripts/python.exe -m pip install -r database/requirements.txt
.runtime/venv/Scripts/python.exe -I -B -m unittest discover -s database -v
.runtime/venv/Scripts/python.exe -B database/verify_postgres.py
```

## 数据兼容范围

- 时间列为 `timestamp(0) without time zone`，按本地业务时间读写。保持 JVM 和数据库会话时区一致，当前接口使用东八区。按日期查询包含结束日全天。
- 文本查询与唯一索引对相关字段使用 `lower`。若日后导入历史数据，需额外核对重音字符、大小写、尾随空格、时区、布尔值及主键序列起点。保留备份，先在独立副本演练并核对行数、唯一约束和关联关系。
- 开发实例使用独立的 Redis，避免复用旧会话和缓存。回退时停止新服务并恢复原应用及其原有连接配置，禁止清空任一已有库。

## T02 招聘分工（开发分支限定）

仅在隔离测试库验证。新建库的 baseline.sql 已含五张招聘表及菜单 310–313。升级 T01 隔离库前先停写并保留快照，使用表所有者和 psql 的 ON_ERROR_STOP=1 执行 migrations/002_recruiting.sql。遇到编号、权限路径、残留角色授权冲突时停止，核对差异。事务失败自动回滚，提交后需要回退时恢复升级前快照和对应应用版本。运行 python -B -X utf8 database/verify_postgres.py 可在临时实例验证两条路径。

服务端外置配置示例仅使用虚构编号。未配置名单不开放初始化和招聘分工。员工和部门需预先存在，受任人须在成员中。批准引用必须唯一，同一引用不可重复初始化。名单收窄或调岗会影响有效权限，新增名单成员不会自动写入已初始化的成员表。

```yaml
openats:
  recruiting:
    approvals:
      - approval-ref: demo-east
        company-name: 示例公司
        department-ids: [42001, 42002]
        admin-employee-id: 41002
        member-employee-ids: [41002, 41003]
        actions: [OPENING_CREATE, OPENING_READ, APPLICATION_READ]
        fields: [CONTACT, SALARY]
```

由另一位 R01 执行初始化并保留回执。菜单不自动分配给任何既有角色。使用现有角色管理为 R02 配置父菜单 50、页面 310、查询 311、授予 312 和撤销 313。R04 仅查看自身上下文时只需页面和父菜单。菜单不授予公司数据权限。R01 按回执撤销 R02 后不能再次初始化同一核准引用，请勿将其用作常规换人操作。撤销 R02 不自动撤销已授予的 R04。

## T03 职位与逐席名额（开发分支限定）

新建隔离库只执行当前 baseline.sql。旧 T02 隔离库停写、留快照后，由表所有者使用 psql 且 ON_ERROR_STOP=1 执行 migrations/003_opening.sql，T01 需先升级到 T02。升级增加四张表、R03 角色取值及分工复合唯一约束。菜单 320–323 不绑定任何既有角色。冲突自动回滚，提交后回退时恢复同一快照及配套应用，避免丢失交接记录。

在上述示例的核准对象中，将获准担当招聘负责人的虚构员工编号同时列入 member-employee-ids 和 manager-employee-ids，actions 按需加入 OPENING_REASSIGN。初始化时必须已是本公司成员。未配置 manager-employee-ids 时禁止授予 R03。R02 在招聘分工页面选择角色，R03 的改派和读取权限须属于同一条有效分工。原 T02 授权请求不传 roleCode 时仍按 R04 处理。

使用现有角色管理按需配置父菜单 50、页面 320、查询与详情 321、创建 322、改派 323。名额仅支持 OPEN，默认类型 STANDARD。R04 仅查看当前有效分工直接负责的职位，重新授权不会自动接管已撤分工的旧职位。R03 在获准范围内查看并交接。切勿将通用角色或菜单直接视为公司业务权限。

## T04 候选人档案与手录应聘（开发分支限定）

全新隔离库直接执行当前 baseline.sql。已有 T03 隔离库先停写、留快照，使用表所有者和 psql 的 ON_ERROR_STOP=1 执行 migrations/004_application.sql。升级前若存在 330–332 旧菜单或残留授权，需先人工核对。失败事务自动回滚，已提交的版本回退应恢复升级前快照和配套应用。请勿把实验数据写入共享环境。

新建档案、按次简历、来源字典、应聘、阶段访问和请求回执六张表。来源初始值为员工推荐、线下活动和未知。全局来源仅作枚举，当次应聘独立保存来源名称。电话和邮箱不唯一。手录不会创建通知或发送邮件。

- 通用角色按需授予父菜单 50、候选人档案 330、按岗查询 331 和手录 332。职位选择器还需 opening:query（321）。升级不会自动修改任何角色。
- 在 T02 核准名单的 actions 中按需加入 APPLICATION_REGISTER、APPLICATION_READ、RESUME_READ、RESUME_REUSE，fields 中按需允许 CONTACT。R02 给 R04 配置同一条有效分工，须同时包含 OPENING_READ 和所需的业务动作，随后由该分工担当职位负责人。
- 代录需要 APPLICATION_REGISTER。列表和详情需要 APPLICATION_READ、RESUME_READ。详情仅在拥有 CONTACT 时返回联系方式和自由文本。复用还要求 RESUME_REUSE，在本岗原应聘行发起，重新确认意向并录入本次材料。
- 向同一员工新增分工不会替换旧职位的负责人分工。应按实际授权建岗或执行合法交接。不可用多个分工拼接权限，不按手机号或邮箱自动合并。

## T05 招聘看板与阶段推进（开发分支限定）

全新隔离库执行当前 baseline.sql。已有 T04 隔离库先停写并保留快照，使用表所有者和 psql 的 ON_ERROR_STOP=1 执行 migrations/005_board.sql。脚本给原初筛访问补充流程版本 1，沿用进入时刻作为原记录时间，不重置停留时长。菜单或残留授权冲突时事务回滚。提交后回退应恢复升级前快照和配套应用。只按顺序执行缺失的版本。

- 在角色管理按需配置父菜单 50、看板 340、查询 341、推进 342。负责人选岗另需职位查询 321，查看详情另需按岗查询 331。升级不自动向已有角色授予权限。
- 看板按当前 R04 负责人分工的 OPENING_READ 与 APPLICATION_READ 核权。推进还需在核准名单允许 APPLICATION_ADVANCE 并将该动作授予同一分工。详情要求 RESUME_READ，联系方式、正文和推进原因仍受 CONTACT 控制。新增分工不会自动接管已有职位。
- 单条只读协助仅在隔离样本中配置。t_application_reader 的 company_id、application_id、assignment_id、owner_assignment_id 分别绑定公司、应聘、协助者分工与当前负责人分工。协助者须在有效范围内有看板读取动作，负责人分工也必须仍然有效。只显示获准记录，不开放联系人、正文、原因、推进或整岗查询。通过只读协助入口输入获准的职位编号，本轮不提供分配协助权的管理接口。
- 仅允许初筛到面试。推进成功关闭原访问并以同一时刻开启新访问，写入版本和独立回执。办结、淘汰、恢复与面试排期不在本轮开放。

### T06 线下面试

仅在开发分支的隔离测试库执行。新库使用 baseline.sql。已有 T05 库先快照，再以库所有者执行 psql -v ON_ERROR_STOP=1 -f database/migrations/006_interview.sql。失败时检查事务回滚，需要撤销已提交升级时恢复至隔离快照并配套回退应用。
菜单 350–353 按职责单独授权，安排页还需要 321、341。迁移不会自动给旧角色授权。配置 openats.recruiting.approvals[].interviewer-employee-ids 时只指定授权成员，actions 按职责开放 INTERVIEW_SCHEDULE、INTERVIEW_ATTENDANCE、INTERVIEW_RESULT。由 R02 分配授权，安排人须匹配职位当前 ownerAssignmentId 对应的 R04，兼任面试官需独立的 R09 授权且不授予档案字段。

### T07 录用草稿

仅在开发分支和隔离测试库执行。新库使用 baseline.sql。T06 隔离库先做快照，以库所有者执行 psql -v ON_ERROR_STOP=1 -f database/migrations/007_offer.sql。脚本在一个事务中扩展分工动作长度、补充同岗约束、新增录用单及内容版本、注册菜单 360–363。冲突时检查回滚。需要撤销已提交升级时恢复隔离快照并回退配套应用。

菜单 360 下分别配置列表 361、详情 362、创建 363，不自动向现有角色授权。创建页面还需职位 321 和应聘 341。招聘名单 actions 允许 OFFER_READ、OFFER_CREATE、SALARY_WRITE 后由 R02 显式授权本岗 R04，拟稿还需同一分工的 OPENING_READ 和 APPLICATION_READ。fields 中的 SALARY 单独控制金额读取，回执不返回报价。

测试配置维护人通过 openats.offer.rules 列表配置 company-id、department-id、version。默认空列表。仅在公司和部门唯一匹配、版本非空、名额空闲且条款未变时显示命中。此为预览，不提供发放接口。测试规则不得作为正式免审依据。

### T08 发放与并发

仅在开发分支和隔离测试库执行。新库用 baseline.sql，已有 T07 隔离库先快照，再以库所有者执行 psql -v ON_ERROR_STOP=1 -f database/migrations/008_issue.sql。迁移增加占用历史、发放凭据及菜单 364，扩展名额和单据状态。升级失败先确认事务回滚，撤销已提交变更时恢复配套快照及应用版本，避免单独删除发放事实。

在测试环境配置 openats.offer.rules 的 company-id、department-id、version、issue-enabled 和 approval-mode。默认关闭发放。只允许一条公司与部门匹配的规则，版本最长 64 字符。修改适用条件时使用新版本并重启，旧预览不能直接提交。该配置仅用于本轮隔离验证，未配置真实企业规则。

发放需独立菜单权限 364（offer:issue），页面同时需要 360、361、362。核准名单 actions 及当前职位负责人 R04 同一分工须有 OFFER_READ 和 OFFER_ISSUE。无 SALARY 字段也可按授权发放，响应不包含金额。原有角色和分工不会自动增权。

### T09 线下答复、释放与到岗

仅在开发分支的隔离测试库执行。新库用 baseline.sql，已有 T08 隔离库先快照，再由库所有者执行 psql -v ON_ERROR_STOP=1 -f database/migrations/009_response.sql。迁移注册菜单 365–368，新增答复、待入职和操作回执，扩展录用及名额状态。冲突失败检查事务回滚。撤销已提交升级时恢复完整快照和旧应用，不能单独删除答复或重置名额。

仅向需要办理的账号分配列表、详情和操作菜单。核准名单 actions 和实际分工同时生效。职位当前 R04 的 OFFER_READ 配合 OFFER_RESPOND 可代录本人决定，配合 OFFER_ARRIVAL 可确认到岗。OFFER_RELEASE 仅能由当前释放事项经办人配合 OFFER_READ 使用。R03 仅凭 OFFER_REASSIGN 可在授权部门内查看待释放事项并改派给同范围内具有读取和释放权限的 R04。接手不扩大职位或薪资授权。菜单和动作均不自动补授。

登记本人答复须有独立核验依据。实际到岗按北京时间的业务日填写，核实时间由服务器另记。拒绝后的撤销核实必须匹配原答复和占用轮次，填补后不得释放。核验说明仅填写必要的凭据编号，禁止写入联系方式、薪资或原件。

## T12 私有简历材料

仅在开发分支和隔离库。新库直接导入现行基线，旧 T09–T11 库停写并备份后执行 migrations/010_resume_assets.sql，再按上文补授应用账号新表权限。角色不自动获权。通过菜单 333、334 分开授权文本预览和原件下载，仍要求有效简历查询和 CONTACT 权限。上传使用手录和查询权限。仅允许虚构资料。

未绑定文件在 24 小时后不可绑定，每分钟最多清理 100 份。已绑定的文件随版本留存。备份含 PDF 和正文，须按敏感资料处理。回退用新空库恢复升级前备份并切换旧制品。已有新增写入时先停写并核对增量，禁止直接恢复旧非空约束或覆盖现库。

## V02-T02 分工授权容量

仅限开发分支的隔离测试库。先备份 010 后的结构、数据和核准配置，停写，按库所有者执行 migrations/011_assignment_actions.sql。actions 从 varchar(320) 放宽至非空 text，仍由服务端白名单和数量上限约束。不改旧授权、不分配新按钮。新装直接用 baseline.sql。verify_postgres.py 验证重复升级、旧数据与角色不变及异常回滚。若已产生新动作，回退时停写并隔离保留新增记录，恢复升级前快照、配置和对应应用，核对分工后再开放。禁止直接截短或让旧应用读取新版授权。

## V02-T03 职位开放轮次

仅适用于开发分支与隔离库。先停写，备份 011 后的库与授权配置，按公司记录职位、名额、交接链、无可用名额职位清单，核对 T01 旧版基线。执行 migrations/012_opening_period.sql。交接链断裂、席位数量或归属不符、菜单 369～372 冲突及残留角色引用均需停止并核实。新装使用 baseline.sql。按项目现有最小权限脚本给运行角色补新表及序列权限，菜单不自动授权。

每岗一个首轮，保留首次开放时间、初始负责人和创建人，缺失的历史创建分工留空。旧岗默认普通，零可用默认停收。确认后通过恢复收件操作显式开放。职位置保密、停收或恢复均不增加轮次。核对首轮数、停收清单、分工与角色，再运行 verify_postgres.py 的独立虚构样本验证。回退前停写并封存增量，在独立空库还原升级前快照，配套旧应用复核后切换。旧版无法执行保密限制，存在新增保密记录时不得直接降级应用。

## V02-T04 部门模板和职位说明

仅限开发分支隔离库。备份 012 后结构、数据及授权，停写后执行 migrations/013_opening_jd.sql，新库直接用 baseline.sql。模板稳定号使用独立序列，按既有最小权限步骤补表和序列权限。菜单 373～375 不自动授权。核对旧职位当前 JD 为空，模板与历史表均为空，旧回执、角色与职位数不变。已有 JD 的重复执行不清除历史。回退须先停写，留存增量后在独立空库恢复升级前快照并使用配套应用。不得直接丢弃已发布的快照。

## V02-T05 公司流程和职位绑定

开发分支隔离库在 013 后停写，保存全库、核准配置和角色菜单快照，确认所有旧应聘和访问均为版本 1。执行 migrations/014_flow_revision.sql。新装使用 baseline.sql。每公司自动建立不可停用的兼容版 1，旧岗初始绑定该版。系统初始版没有人工发布者，不补写虚构员工。旧推进回执归入 APPLICATION、ADVANCE、摘要版 1，流程配置类单独按 FLOW 目标校验，不补写虚构应聘。新表和序列仍需按现有最小权限流程授权，菜单 376～380 不指派角色。初始化公司需由应用角色正常调用兼容版初始化函数和插入流程表。

逐公司比较旧岗数、受理数、访问数和推进回执数。版本 1 与旧流程一致，跨公司引用、混合目标和不明确旧版本须拒绝。版本 2 及以上在 T08 完成前仅用于受控测试，不开放新版真实受理。不能让旧应用继续办理新版绑定的职位。回退前停写并保留增量，恢复到独立空库，对照升级前快照复核公司、职位、应聘、回执和权限后切回配套旧应用。

## V02-T06 动态看板及访问记录

仅开发分支隔离库。停写，备份 014 后的数据与配置，核对推进回执摘要版均为 1（流程类独立为 2），执行 migrations/015_board_visits.sql。补授运行角色 v_flow_node 的 SELECT。该视图在 PostgreSQL 16 下按调用者权限读取已发布和停用版本，不复制节点数据。按受权范围和阶段、能力筛选后再分页。

历史退出分工、退出动作和登记时刻未知时保留空值，旧推进回执不补造访问号。新推进同事务绑定来源及结果访问。按公司核对推进回执、应聘版本与未结束访问数。版本 2 以上代录在 T08 前仅由服务端独立测试夹具启用。降级需停写、归档增量并在空库恢复升级前快照，禁止让旧版客户端或服务替代动态阶段解释。

## V02-T07 面试、录用与阶段访问

开发分支隔离库。先停写、备份 015 后数据及授权，用 T01 基线核对各公司访问与目标。必须在新流程受理、退回和重入前执行 migrations/016_interview_offer_visit.sql。每条旧面试和 Offer 要能唯一定位同公司、职位、应聘在兼容版的面试访问。遇到缺失或多义匹配时整批回滚，不取最近一条。新装直接使用基线。

旧预约回执保留摘要版 1。每次访问只允许一场面试，可有多个草稿。核对预约、面评、草稿所属访问和原始条款号，保留占用、答复和到岗事实。出现同一应聘不同访问多场面试后，不允许原地恢复旧唯一约束。回退前停写、封存新增事实，恢复升级前快照到独立空库，核对无遗漏后再使用配套旧版。

## V02-T08 退回、淘汰和激活

仅开发分支和隔离测试库。停写并备份 016 后的结构、数据和核准配置。按顺序执行 migrations/017_return_stage.sql、migrations/018_eliminate_reactivate.sql、migrations/019_withdraw.sql。新装只执行 baseline.sql。按钮 381～384 无自动角色授权。退回必须有显式路径及原因，并关联前后不同访问。淘汰只关联来源访问，重新激活须关联原淘汰访问，历史事实不覆盖。旧到岗、拒绝记录缺失的终结时刻不补造。

升级后逐公司复核历史访问、录用与面试归属、来源访问关联及角色权限。出现重入后不得在原库降级到仅支持一场面试或固定阶段的旧版本，回退须停写并单独留存增量，在独立空库恢复备份并复核业务差异。T08 已开放新版受理。激活和撤回保留核实时间及依据短号。有在途承诺的撤回不释放名额。

## V02-T09 暂停和恢复

隔离库先停写并备份 019 状态，再执行 migrations/020_stage_pause.sql，按现有部署方式复核运行角色表和序列授权。新建库直接执行 baseline.sql。新增 385 和 386 不自动授予角色。每条应聘至多一个未结束暂停，恢复和截断关联同一访问。核对复核日、未结束段、当前分工和回执。产生暂停事实后禁止直接降级，保留增量并在独立空库恢复验证。

## V02-T10 席位容量

仅开发分支及隔离库。先停写备份 020 版本，增量执行 migrations/021_seat_capacity.sql。核对运行角色对新表及序列权限、逐席版本初始值与原状态、原轮次到岗事实和占用。新库使用 baseline.sql。387～389 不自动授权，389 与后续关岗共用，谨慎限定范围。冻结不释放承诺或清除到岗，解除时须匹配本次冻结。出现冻结事实后禁止旧版写入，回退时保留增量并在独立空库恢复核对。

## V02-T11 与 T12 跨岗事项和错录更正

开发分支隔离库停写备份后依次执行 migrations/022_application_case.sql、migrations/023_correction.sql，新建库直接使用 baseline.sql。复核新增两张表、序列和触发器的运行权限。390～394 不自动授予任何角色。原始应聘和事件不得因更正而删除。回退时在独立空库恢复，保留增量，禁止旧程序直接改写已产生跨岗事项的库。

## V02-T13 关闭处置

开发分支及隔离测试库在 023 后停写备份并执行 migrations/024_opening_disposition.sql。新装直接使用 baseline.sql。核对运行角色对新表与序列权限，现有 389 关岗权复用，395～397 不默认授权。按原轮次核对责任人、未结事项与实际业务事实。重开只增加轮次。恢复须使用独立空库，禁止旧版在已关闭、续办或重开后的数据库继续写入。

## v0.3 T01 招聘官网发布

开发分支隔离测试库完成 024 后执行 [025](migrations/025_opening_publication.sql)。空库直接导入 baseline.sql。运行角色需对 t_opening_publication 有查询、插入和更新权，对其自增序列有 USAGE 权。升级后原职位均未发布，核对发布表初始为空。回退前先下架并保留发布历史，旧版写入期间停止官网服务。

## v0.3 T02 本人访问与授权

开发分支隔离库按 025 → [026](migrations/026_portal_access.sql) 执行。新库使用 baseline.sql。运行角色需能读写 t_portal_access、清理到期草稿并向 t_portal_event 追加事件和读取历史，核对两条自增序列的 USAGE 权限。升级无隐式授权和外发。回退前关闭门户，保留授权、撤销及联系变更记录；恢复服务前核对最新撤权状态并作废在途凭据。

## v0.3 T03 官网正式应聘

仅开发分支隔离库。新库直接用 baseline.sql，已到 026 的库停写、备份后用表所有者按 ON_ERROR_STOP=1 执行 [027](migrations/027_portal_intake.sql)。核对运行角色对 t_portal_intake 的读写权限。原 HR 记录的员工约束保留，官网首版材料可仅有表单。候选人凭据转为正式应聘后与受理行相互引用，不得单独删除。回退前停收、保存新增申请和待核实记录，按同一快照恢复应用与数据库。

## v0.3 T04 候选人办理

开发分支的既有隔离库按 027 → [028](migrations/028_application_supplement.sql) → [029](migrations/029_interview_option.sql) → [030](migrations/030_portal_withdrawal.sql) → [031](migrations/031_online_offer.sql) 顺序升级。新装直接用 baseline.sql。补件保留最初投递的简历引用，后续版本按应聘关联。时段选项、本人撤回凭据和线上答复需要与应聘数据同时备份。升级前停写并保留快照，回退时配套恢复数据库和服务。

## v0.3 T05 简历筛选

仅限开发分支隔离测试库。空库执行当前 baseline.sql。已完成 031 的隔离库先保留快照，再以表所有者执行 `psql -v ON_ERROR_STOP=1 -f database/migrations/032_screening.sql`，显式指定隔离库连接。新增筛选轮次与评估任务，不为历史应聘补造结论。升级与重放已验证。需要整体回退时将快照恢复到独立隔离库并切回配套应用。

## v0.3 T06 人才库

开发分支隔离测试库从 032 升级前保留快照，显式连接目标隔离库执行 [033_talent.sql](migrations/033_talent.sql)，启用 ON_ERROR_STOP。新库使用 baseline.sql。新增成员、访问关系、邀约三表，历史应聘不自动入库。整体回退使用升级前快照和配套应用。

## v0.3 T08 员工内推

仅开发分支、独立验证库。全新库执行 baseline.sql。已有 033 的隔离库先备份，再显式指定目标连接并以 ON_ERROR_STOP=1 执行 [034_referral.sql](migrations/034_referral.sql)。T07 暂缓，无渠道迁移依赖。脚本新增推荐、裁定、奖励三表及菜单 304–308，不向现有角色自动授权。若存在编号冲突或残留授权，先核实原因，禁止覆盖已有菜单。整体回退使用升级前快照与配套应用。

给可推荐员工授权父菜单、304 和 305。职位负责人另需 306 和原应聘查询、登记、材料及联系方式权限。独立 HR 和财务分别增授 307 或 308，且要有对应部门的有效招聘分工、应聘读取及 CONTACT。推荐人与核实人不得处理本次归属和奖励。

## v0.3 T09 招聘统计

开发分支、隔离测试库限定。新库使用 baseline.sql，已有 034 的隔离库先备份，再显式指定目标连接，以 ON_ERROR_STOP=1 执行 [035_report.sql](migrations/035_report.sql)。新增一张本人报表快照表和 314–317 菜单，不自动授权角色。发现已有菜单或残留授权冲突时停止升级，核对原记录。回退使用升级前快照与配套应用。

招聘统计入口 314 及上级菜单，查询 315，下钻 316，保存快照 317。下钻和保存均依赖查询。配置职位或部门招聘分工并授予 OPENING_READ，下钻另需所选职位负责人具备 APPLICATION_READ 和看板查询 341。授权后按实际负责范围验证，避免直接给所有人开启明细。

## 招聘官网与候选人账号（036）

已有 035 的库停写并备份，先在隔离恢复库执行 [036](migrations/036_careers_account.sql)，再按授权范围升级。空库使用 baseline.sql。核对运行角色对 t_portal_account 的常规读写和序列 USAGE 权限。旧申请 account_id 为空，不能用邮箱批量回填。已有 careers_site 配置不会被覆盖。回退用升级前快照和对应制品，有新投递时保留增量并向前修复。

## 多轮面试与参面关系（037）

从 036 升级时先停写、备份，再在隔离恢复库执行 [037](migrations/037_interview_round.sql)。原场次、参与记录、时段、评价和回执沿用原主键。迁移将候选人出席移至场次，旧场次归第一轮，原面试官归评分人；存在缺少参与人的旧场次时整笔回滚。已有多轮写入后，优先前向修复；须回退时核对新增业务差额并恢复升级前备份和配套应用。验收入口见 [v0.4 用例](../docs/versions/v0.4/acceptance.md)。

## 单轮面试安排与邀请有效期（038）

开发分支的隔离库在 037 之后执行 [038](migrations/038_interview_arrangement.sql)。旧场次从安排版本 1 开始，原时段 ID 和已选状态保留。员工改期让原邀请失效，保留旧时段与确认记录，生成新时段供本人确认。取消记录在场次上，轮次序号不复用。回退使用迁移前快照与配套应用，避免旧代码读到已失效的时段。

## 独立面评与缺评豁免（039–040）

在开发分支的隔离库，从 038 依次执行 [039](migrations/039_interview_evaluation.sql) 和 [040](migrations/040_interview_waiver.sql)。前者为原面评增加可空的整数评分和作者私注，旧评价保留原文与署名。后者以参与记录为主键，将豁免人、原因、时间和参与版本关联到原阶段推进回执。新装使用当前 baseline。回退使用迁移前快照及配套应用，先核对快照之后的评价、豁免和推进记录。

## 内部期限与站内提醒（041）

开发分支的隔离库在 040 之后执行 [041](migrations/041_work_reminders.sql)。以阶段访问关联可选期限，站内消息增加提醒去重键和发送人。旧消息保留，既有角色不自动获得设置期限与催办的权限。仅向有团队管理职责的人员授予菜单 318。还原旧快照前停止调度，核对新增期限及已提醒事项。

## 批量邀约（042）

开发分支的隔离库在 041 之后执行 [042](migrations/042_interview_invitations.sql)。新增批次与发送项两张表，沿用本人访问和授权事件。旧应聘没有自动同意面试联系。仅向获准发邀约的经办人授予菜单 319，保留已有的查询、排期及联系字段限制。

备份数据库时同步保留应用版本、招聘核准名单和 Offer 发放规则，配置不随 SQL 备份恢复。恢复时先停止发送实例，恢复库首次启动设置 `OPENATS_INVITATION_DISPATCH_ENABLED=false`。保留升级前快照以及切换后的批次、尝试号、收件器受理记录与差额清单。已调用但结果不明的尝试保持未知，先核对再开放分发。已有多轮或新增评价时禁止旧应用直接接管新结构。

## 录用条款（043）

开发分支临时隔离库在 042 之后执行 [043](migrations/043_offer_terms.sql)。新库直接用 baseline.sql。新增一张主体级配置修订表，沿用录用内容主键存储版本，旧条款的新增字段保持空值。未授予任何账号新菜单。R02 沿用模板查询及维护权限（373、374）；拟稿、历史查看沿用 363、362，并按实际分工核权。

先停写再迁移。断言旧报价、原答复、占用与到岗数据不变。旧应用只读首版，已有多版条款时禁止直接切回旧应用；回退需停写并恢复配套备份。

## 录用审批资格与送审（044）

只在开发分支的临时隔离库验证。先将拟使用的 openats.offer.rules 数组单独保存为 JSON，使用下列命令只读核对。不要传入完整环境文件。输出只含主体、部门和状态。空清单、冲突、未映射和无效版本返回非零。未列出的部门默认阻断。

```powershell
Get-Content -Raw -Encoding utf8 ./offer-rules.json | python -I -B -X utf8 scripts/preview_offer_rules.py
```

- 每个主体和部门匹配唯一规则，修改时同步更换 version。issue-enabled 是总开关。approval-mode 选 EXEMPT 明确免审或 SINGLE 单级审批。不得批量将旧规则默认设为免审。SINGLE 目前可送审及改派，决议及批准后发放留 T04。
- 旧库在 043 之后以单个事务执行 [044](migrations/044_offer_review.sql)，先核对菜单 359 未被自定义功能占用。新库使用 baseline.sql。保留旧业务记录。没有默认增加员工授权。
- 在 openats.recruiting.approvals 对应主体的 member-employee-ids 和 approver-employee-ids 同时列入审批员工，actions 包含 OFFER_APPROVE，fields 包含 SALARY。员工角色分配录用菜单 360 及本人审批 359，再由 R02 在招聘分工中单独授予 R11、审批录用条款和薪资字段。无需授予全岗录用查询或发放。
- 经办人在录用详情查看适用模式，使用原有发放权限 364 送审、改派。变更规则导致旧任务失效时先重新拟稿。旧程序不认识待审批约束，禁止直接回切带待审数据的库。

下例为虚构的规则数组，供预检。将数组放在 openats.offer.rules 下，其他主体和部门沿用各自核对后的配置。预检只检查配置，不代替运行时人员与分工校验。

```json
[
  {"companyId": 1, "departmentId": 10, "version": "hr-v2", "issueEnabled": true, "approvalMode": "EXEMPT"},
  {"companyId": 1, "departmentId": 20, "version": "tech-v2", "issueEnabled": true, "approvalMode": "SINGLE"}
]
```

## v0.5 发放、入职与交接（045–048）

适用开发分支的临时隔离库。空库只执行一次 baseline.sql。已有 042 库先停止写入和调度，备份库及同版配置，依次执行 043、044，再依次执行下列脚本。每个脚本使用单独事务，失败即停。恢复时用匹配的应用和库快照，不可将旧应用直接连到已重发的库。

| 顺序 | 变化 | 复核项 |
| --- | --- | --- |
| [045](migrations/045_offer_decision.sql) | 决议、审批轮次及发放依据 | 历史审批信息留空，禁止补造批准 |
| [046](migrations/046_offer_dispatch.sql) | 发放轮次、处置记录和答复关联 | 每份旧发放有且只有一个序号 1，截止为空，旧答复仍关联原版 |
| [047](migrations/047_onboarding.sql) | 延期、日期确认、资料修订与核验 | 计划日、实际到岗及核实人保留。入职 PDF 随库备份，不从简历表读取 |
| [048](migrations/048_onboarding_handoff.sql) | 人工和文件交接凭据 | 历史不生成交接回执。新库和升级库均需向运行角色授予新增表及序列所需权限 |

- 更正沿用菜单 364，另需 363 和同一经办分工的薪资读写权。核实失效释放沿用 367。计划办理和交接使用 368。资料原件与核验另查 334。交接文件导出需 R04 分工显式授予 ONBOARD_EXPORT，并在该主体核准清单启用。旧角色无自动增权。
- 预览文件固定为 UTF-8 CSV，表头为 `offerId,version,plannedDate,actualDate`。使用 ISO 日期，一批不超过 100 行、20 KB。文件无需姓名、薪资或附件。预览凭据在当前进程保留 10 分钟，重启后重新预览，HR 逐行确认。未确认的行不会到岗。
- 从仓库根目录执行 `python database/verify_postgres.py` 验证临时库迁移与恢复。该命令自行创建回环集群，不读取日常实例连接。服务端隔离测试需要 PostgreSQL 的 initdb、pg_ctl、pg_dump 和 pg_restore 位于 PATH。

## v0.6 单企业部署与数据管理（049–056）

[安装说明](../docs/versions/v0.6/offline.md) · [备份、升级与迁出手册](../docs/versions/v0.6/operations.md) · [验收记录](../docs/versions/v0.6/acceptance.md)

新库使用 baseline.sql。048 库停写并保留独立旧版成套备份后使用 [upgrade.py](upgrade.py)，逐项检查企业设置、旧约束、动作冲突、文件和权限。先 seal 再 apply，保管独立见证材料。未通过核对时不开放。旧程序不能连接升级后的库。

| 顺序 | 变更 | 授权 |
|---|---|---|
| [049](migrations/049_brand.sql) | 品牌唯一键及专用发布 | 400 |
| [050](migrations/050_form_revision.sql) | 版本化表单、发布和场次绑定 | 401–403 |
| [051](migrations/051_flow_migration.sql) | 历史访问外键及补偿 | 404–406 |
| [052](migrations/052_privacy_request.sql) | 隐私工单、办理事件和受限状态 | 410–416 |
| [053](migrations/053_purpose_events.sql) | 门户及人工用途事件 | 随工单和本人的核验范围 |
| [054](migrations/054_privacy_retention.sql) | 留存策略与逐件结果 | 按用途和结果配置 |
| [055](migrations/055_recovery.sql) | 恢复事实与事务位置 | 运维见证独立留存 |
| [056](migrations/056_transfer.sql) | 限时企业迁出、签收及隔离回导 | 430 |

新增敏感菜单不赋给默认角色。维护命令仅连本机明确指定的库，和日常开发环境分离。表清单见 [inventory.csv](inventory.csv)，旧版对照见 [inventory-048.csv](inventory-048.csv)。只有经过清单复核的对象才能进入加密制品。
