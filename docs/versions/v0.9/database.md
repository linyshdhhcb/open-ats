# 059 初始化、同版校准与恢复

空库执行 [baseline.sql](../../../database/baseline.sql)。已有 058 仅使用 [059 增量](../../../database/migrations/059_self_service.sql)。当前结构 059，备份只接收同版。安装说明见[本地数据库](../../../database/README.md)。

## 从 058 升级

在维护窗口封闭入口、停写、停止发件与任务，使用原版本 check 核对结构和菜单，保存 058 完整备份、外部文件、密钥和凭证，先在隔离副本演练。确认目标后由受控所有者在 database 或 maintenance 目录执行下列命令，端口和库名为示例。

~~~powershell
psql -X -v ON_ERROR_STOP=1 -h 127.0.0.1 -p 18437 -U postgres -d openats_stage -f migrations/059_self_service.sql
~~~

脚本单事务运行，非预期结构或已升级时停止。核对个人码、独立复核和退信字段。升级清空原账号关联、会话和验证挑战，保留申请归属及访问历史。历史申请须按份重新核验，未持有独立访问码的申请需由原经办人核实并重新签发。使用新版 check 并核对清单、备份恢复、授权和历史事实后才开放。异常时保持隔离。切勿在已接受新写入后直接切回旧库。需恢复 058 时先用对应版本的工具及完整备份，并核实恢复截止和新增限制。

## 维护窗口

先留存已核准的完整备份和独立凭据，关闭业务入口、发件、后台写入和其他客户端。确认准入文件为无 BOM 的 `ISOLATED`，并确认本地数据库维护端口与静态目录。以下示例从源码的 `database` 或制品的 `maintenance` 运行。使用 Python 3.12。将示例路径和角色换成当前隔离目标。维护口令在终端输入，避免写在命令行、日志或脚本中。

~~~powershell
$options = @('--port','18437','--database','openats','--user','postgres',
  '--app-role','openats_app','--files','D:/private/openats/uploads',
  '--web','D:/release/web','--admission','D:/private/openats/admission/ADMISSION')
python -B current.py check @options
python -B current.py menu-preview @options
~~~

`check` 只读检查字段、主键、约束、索引、触发器、业务函数、恢复头、按钮、角色权限、独立文件和品牌资源。经核准的外部品牌来源可重复指定 `--trusted-origin https://企业域名`。当前候选人资料和业务事实不会用于推导结构预期。若只报告需校准内置菜单，运行预览并逐项比对。出现结构错误、未知组件、重复目标、菜单移位或冲突时禁止继续写入，不自行删除配置、重置已有库、替换预期指纹或禁用数据库约束。

## 同版菜单组件校准

预览显示变更编号、URL、原组件、目标和摘要。可校准编号限 26、76、81、109、110、143、206、214、250。仅当页面类型、父级、URL 和原组件均与已知种子一致时更新 `component`。保留名称、排序、图标、可见性、授权和角色关联。系统更新时间与恢复事实仍按触发器正常记录。

复核预览并取得本次配置变更授权后，将本次预览的摘要代入。无待处理项时无需写入。提交在锁内重算，摘要不匹配须重新预览。重复提交已完成的校准不会产生额外写入。

~~~powershell
python -B current.py menu-apply @options --preview-digest '<预览中的 digest>'
python -B current.py check @options
~~~

## 同结构备份与迁出

使用 `OpenATS-059-v1`。操作方在来源停写后，使用 `continuity.py backup` 或已获限时授权的 `export` 固定业务镜像。独立保管密钥和见证材料。用途撤回、永久清除、分工失效或交付结果变化后需保留连续记录和最终业务镜像。结合 `journal`、`seal` 核对截止，使用空目标 `preflight`、`restore` 和 `verify`。企业包只允许单企业、完整范围、受控接收人和经确认的交付，回导后依据核准清单逐个 `bind`。业务副本、灾备和企业包不能互换。具体参数参照[同结构备份与回导](operations.md)和[离线安装](offline.md)。

灾备必须先完成原表和文件指纹校验以及隔离签章验证。若还原出的菜单需要校准，使用恢复目录内的 `ADMISSION` 和 `files`，追加本次恢复所用的截止文件与见证密钥。企业包保留目标菜单，不导入源端菜单或角色绑定。

~~~powershell
$target = @('--port','18438','--database','openats_stage','--user','postgres',
  '--app-role','openats_app','--files','D:/private/isolated/files',
  '--web','D:/release/web','--admission','D:/private/isolated/ADMISSION')
$receipt = @('--stage','D:/private/isolated','--cutoff','E:/verified/cutoff.json',
  '--witness','F:/private/witness.key')
python -B continuity.py verify --port 18438 --database openats_stage --user postgres @receipt
python -B current.py menu-preview @target
python -B current.py menu-apply @target @receipt --preview-digest '<目标预览摘要>'
python -B current.py check @target
python -B continuity.py verify --port 18438 --database openats_stage --user postgres @receipt
~~~

仅在待校准时执行上述写入命令。工具先复核原签章与恢复事实，再在事务内校准并为目标状态重新签章。保留原始备份及截止凭证。中断、目标内容变化或回执无法验证时继续隔离，在独立空环境用原备份重新还原。不要手工改写签章。复核未知外发结果、员工映射、撤权、名额、报告与外部文件后，按企业审批确认唯一写端，使用全新 Redis，最后才开放后台任务。

## 升级演练

在仓库根目录执行 python -I -B -X utf8 tests/v06/upgrade_059.py <本机经复核的058空库SQL路径>。输入必须是 17f376b 的空库基线，仅接受核对过的文件摘要。脚本自建临时 PostgreSQL，写入 A–D 虚构数据，对比升级前后应聘事实、结构指纹、运行账号、旧账号关联解除和重复升级阻断。不接受业务库连接。

## 验证范围

当前数据库独立预期涵盖 97 张表、1 个流程视图、1173 个信息架构列、64 个 identity、697 个约束、262 个索引、56 个非内部触发器。初始菜单 148 条，包含 123 个动作。菜单序列下一值为 431，恢复头初始位置为 1。日常业务写入后不应将计数器复位到这些初始值。

校准回归覆盖错误结构、缺失授权、失效触发器、菜单冲突、过时预览、重复执行和保留自定义信息。还原回归检查本版虚构业务数据、原件、授权和截止事实，并验证恢复后签章不匹配会阻断校准。此类测试不使用日常数据。


## 临时治理演示

演示工具只使用本次启动时创建的临时 PostgreSQL 和 Redis。完整构建前后端后，在仓库根目录执行以下命令。普通 `--demo-data` 保留原有权限与固定字段。额外的 `--governance-demo` 只能和 `--demo-data` 同时使用。

~~~powershell
python -I -B -X utf8 scripts/preview.py --demo-data --governance-demo
~~~

示例有 3 个岗位、4 份应聘和 1 场待评价面试。“数据分析师”发布绑定含告知和联动题的申请表，已安排场次绑定独立面评表，两份表单均有简体中文、繁体中文和英文。终端列出本次随机账号。停机后随临时库清理。

| 编号 | 角色 | 本次追加权限 |
|---|---|---|
| 2 | R02 公司管理员 | 官网品牌、表单读取、保存与发布 |
| 3 | R04 招聘员 | 招聘协作、迁移预览与执行、迁移回退、隐私登记 |
| 4 | R03 负责人 | 招聘协作、隐私登记、分派与审核 |
| 5 | R04 接替人 | 招聘协作、推进应聘 |

需要独立录用审批人时再加 `--single-approval`。展示数据不会开启隐私执行、个人副本领取、留存规则管理或企业迁出。未自动批准个人授权。用于日常开发的持久实例不执行这组演示种子。

### 升级演练范围

058→059 为本版直接升级入口。另用 056、057 已核对的空库基线串行执行中间增量，验证原应聘事实、账号关系解除、结构指纹、运行角色和重复迁移阻断。旧版演练脚本在拒绝重放后直接核对结果，不再重复执行 059。该演练不意味着允许在任意旧业务库上跳过中间版本。
