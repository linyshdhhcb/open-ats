# v0.6 迁移、迁出与恢复手册

本版结构为 PostgreSQL 16 的 056。仅使用虚构数据演练。新装先读[离线安装](offline.md)，表、文件及外发责任见[数据清单](inventory.md)，业务权限和演练范围见[验收记录](acceptance.md)。

## 专项动作

菜单按钮只开放对应操作。更改名单后重启应用，使用原会话或重新登录复验。

| 入口 | 配置和动作 | 使用方法 |
|---|---|---|
| 招聘分工 / 发布官网品牌 | R02 的 configActions 增加 BRAND_CONFIG，并授予 400 | 上下文只有一家企业时自动定位。多公司测试环境须由部署侧显式设置 openats.brand.company-id。通用参数不再展示或接受 careers_site。旧简英文案可读，繁中使用 nameTw、headlineTw、introTw、aboutTw、footerTw。无译文时回落原文。只允许 /brand/、/careers/ 下的 PNG、JPEG、WebP。站外链接及受信图片须由部署方在 openats.brand.trusted-origins 逐一列出 HTTPS 源，以逗号分隔。离线建议只用本地静态文件 |
| 表单 | R02 的 configActions 增加 FORM_READ、FORM_EDIT、FORM_PUBLISH，按钮 401–403 | 申请按发布绑定，面评按场次固定。换版前核对字段与告知，在本人确认后提交。已发条款保留原快照 |
| 在途迁移 | 现任 R04 同一分工持应聘读取、推进和 APPLICATION_MIGRATE，回退另授 APPLICATION_MIGRATE_REVERT。按钮 404–406 | 同职位先选等价阶段并预览，移除阻断项后重新预览，再核对批号及访问。回退创建补偿访问。若有后续办理则保留现状 |
| 隐私办理 | 410–416 按登记、办理及留存职责拆分 | 通过工作台选择单个核实对象和用途。核准名单、现任分工和具体工单须同时满足。缺专人时登记待分配 |
| 企业迁出 | R03 或 R04，菜单 430，企业 approvals 的 actions 含 TRANSFER_EXPORT，transferEmployeeIds 明确列人，transferRecipient 为核准接收方编号 | 另授限时全公司分工。由经办人在招聘分工页输入接收人编号，确认全量范围含附件，获得包号。受权经办人负责向核准方交接密文，密钥由独立渠道交接。普通报表与管理员身份均不能代办 |

## 本机工具和操作边界

从源码的 database 目录或制品的 maintenance 目录运行。Python 3.12，运维机需从受信离线介质安装 requirements-continuity.txt 的依赖及其传递依赖。不要将业务库、文件、配置、运维口令和密钥放进源码或镜像。运行前核对程序、镜像与运维脚本清单的独立摘要。命令只连接指定的本机端口，不读取日常开发环境文件。数据库凭据交互输入，必要时由本机凭据服务注入 OPENATS_MAINTENANCE_PASSWORD。操作方必须是受控维护角色。不要给应用账号建库或超级用户权限。

以下 PowerShell 示例从运维目录运行，替换外部介质路径、端口、来源实例及实际包号。安装器先 seal，确认进程退出，随后通过 maintenance 仅发布数据库回环端口。另行确认旧端网络封闭、没有其他数据库连接、共享存储停止变更、邮件和后台任务已停。故障源端无法证明最后提交位置时，目标继续隔离。准备独立磁盘、私有传输目录、专用受限工作目录、足够的数据库临时空间和密钥保管区。演练与生产口令不可复用。

~~~powershell
$source = @('--port','18437','--database','openats','--user','postgres')
$target = @('--port','18438','--database','openats_stage','--user','postgres')
$root = 'D:/private/openats-data'
$media = 'E:/backup'
$vault = 'F:/keys'
$proof = 'G:/witness'
python -B continuity.py key --output "$vault/dr.key"
python -B continuity.py key --output "$vault/move.key"
python -B continuity.py key --output "$proof/witness.key"
~~~

三个密钥只在初始化时分别生成一次，独立保管。企业包和灾备使用不同密钥，见证密钥不能交给包接收人。工具拒绝覆盖已有制品。本版每个封装限 256 MiB，最多 10000 个条目，无压缩、无可执行载荷。库内 bytea 使用 PostgreSQL COPY 文本编码，计算容量时要考虑十六进制膨胀和内存中的明文及密文。超限、云端仅存 URL、来源不匹配、未知表或缺件均须先处理，不能按部分成功交付。

## 从 048 升级

1. 记录旧程序及其独立摘要、部署配置、外部文件、水位和权限。停写后用原版本的受控备份流程保留 048 逻辑快照和配套文件，全套加密封存。确认已在空库复原并核对，再继续。056 的运维工具不把 048 误作 056 快照。
2. 运行 check。检查旧外键、孤立菜单授权、重复品牌键、旧 JSON 和资源格式、剩余容量及清单。外链需按核准来源重复传入 --trusted-origin。冲突保留原值待核准。新库只导入当前 baseline.sql 一次。
3. apply 将 049–056 放在同一事务中并复核结构，运行账号必须预先存在。若中断，先确认仍处于 048 或完整 056，排除原因后重跑。旧库若有人手工执行了部分脚本，保持封闭并按真实迁移记录核对，不猜测中间版本。

~~~powershell
$options = $source + @('--files',"$root/uploads",'--web','../web','--admission',"$root/admission/ADMISSION",'--app-role','openats_app')
python -B upgrade.py check @options
$oldSet = @('--snapshot',"$proof/048.json",'--legacy-image',"$media/048-encrypted.bundle",'--witness',"$proof/witness.key")
python -B upgrade.py seal @options @oldSet
python -B upgrade.py apply @options @oldSet
python -B upgrade.py plan @options @oldSet --never-opened
~~~

seal 绑定操作系统准入标记、原件、结构、权限和旧版加密制品的独立摘要。单独保管 048.json 及升级得到的 048.json.056。用原版本工具将旧制品复原到隔离空库后，换成该库和文件目录的参数，再执行 check @options @oldSet。只有开放写入前且有独立记录证明未开放，plan 才可追加 --never-opened。仅 RESTORE_SEALED_SET 允许评估整套回退。确认旧端能解释全部现存限制、权限、访问和回执后，恢复配套旧程序、配置、文件与旧快照到隔离空环境。已接受写入、出现跨版本访问或未决事实、无法证明完整性时保持 FORWARD_ONLY，保留当前版本，核对增量后前向修复。不要降级表结构或让旧程序连接新库。

## 灾备与独立事实

停写窗口使用 backup 固定 B。--config 指向已单独核准的部署配置归档，包括应用版号、制品摘要、业务配置、时区和恢复所需部署材料，严禁包含本次加密与见证密钥。程序制品和其可信校验材料另存。每次关键变更后由独立保管人执行 journal 并将签名记录保留在另一故障域。位置零为事务头，业务写回滚时不会占用位置。跨包核查以来源和连续位置为准。

~~~powershell
python -B continuity.py backup @source --files "$root/uploads" --config "$root/deployment.bundle" --key "$vault/dr.key" --output "$media/B.oats" --source-stopped
python -B continuity.py journal @source --witness "$proof/witness.key" --output "$proof/run-001.json"
~~~

核对最后位置 H 前先彻底停止源端。若 B 后有变更，另取 H 时点的完整业务镜像作为增量依据。限制日志只含最小标识，不足以补建一笔到岗。无变化时 --image 可复用 B。seal 重新读取数据库和独立文件，将 H、业务镜像摘要和限制事件共同签名。最后一份周期 journal 不能代替关停后的截止证明。

~~~powershell
python -B continuity.py backup @source --files "$root/uploads" --config "$root/deployment.bundle" --key "$vault/dr.key" --output "$media/H.oats" --source-stopped
python -B continuity.py seal @source --image "$media/H.oats" --files "$root/uploads" --config "$root/deployment.bundle" --key "$vault/dr.key" --witness "$proof/witness.key" --output "$proof/cutoff.json" --source-stopped
~~~

## 企业包

迁出只处理同企业单一来源。申请后于维护窗口生成，目录对应 openats.transfer.directory 的私有挂载。生成和领取再次查经办分工、接收方、期限和限制位置。若期间权限或资料有变动，作废旧包，重新申请。包不含员工密码、门户挑战、会话、邮件模板或运行配置。人员映射使用稳定编号，不按人名、邮箱合并。原件和关系由清单逐项核验。导出目标文件名由包号确定。

~~~powershell
$package = '<核准包号>'
python -B continuity.py export @source --files "$root/uploads" --config "$root/policy.json" --key "$vault/move.key" --package $package --output "$root/transfers" --source-stopped
# 企业经办人领取并按接收方摘要签收，再封闭源端和后台任务。仅在未发生其他变更时核签。
python -B continuity.py seal @source --files "$root/uploads" --config "$root/policy.json" --image "$root/transfers/$package.oats" --key "$vault/move.key" --witness "$proof/witness.key" --output "$proof/move-cutoff.json" --source-stopped
~~~

向核准接收方交接加密制品。页面领取只允许原经办按核准编号操作。领取后进入待核对签收，接收方独立计算密文 SHA-256 并交回，经办人核对录入后才算交付。断线或结果未知请先人工核实，禁止假设已送达。未签收或期间已失权不得核签截止。正式切换前必须再次关闭旧端并重新取证，在此期间有新事实时重新生成。执行 clean @source --files "$root/transfers" 清理已交付、过期或失效制品。销毁工作副本前确认接收方回执，保留最小记录。

## 隔离回导与准入

目标 PostgreSQL 使用单独的空数据库、预建的最小应用角色及私有空目录的父目录。不得先启动普通应用。指定外部台账中的来源 UUID，不能只信包内自报来源。企业迁入时把下例换成企业业务包、迁出密钥和对应截止证明。历史包通过 --base 指定，完整的截止镜像通过 --image 指定。无独立证明则不开放。

~~~powershell
$id = '<来源实例 UUID>'
$stage = 'D:/private/reconciled'
python -B continuity.py inspect --source $id --key "$vault/dr.key" --image "$media/H.oats"
python -B continuity.py preflight @target --source $id --key "$vault/dr.key" --image "$media/H.oats" --app-role openats_app
python -B continuity.py restore @target --source $id --base "$media/B.oats" --image "$media/H.oats" --key "$vault/dr.key" --witness "$proof/witness.key" --cutoff "$proof/cutoff.json" --output $stage --app-role openats_app
python -B continuity.py verify @target --stage $stage --cutoff "$proof/cutoff.json" --witness "$proof/witness.key"
~~~

restore 将 H 镜像在空库单事务内重建，保留原始编号。互引外键延迟到装载后逐项验证，约束与索引复核后才提交。文件核验后才切换私有目录。失败不开放任何入口。相同回执可重放，异包和非空目标拒绝。中断时清点暂存目录及数据库，若不能核实原批次完整性，使用另一空目标从头重跑。

企业包默认停用所有员工，清空菜单和角色关系，未映射身份保留历史署名。按企业核对的员工编号、原 UID、部门和新登录名逐位在隔离环境绑定。需保留的每个分工单独追加 --assignment 编号，省略即到期，旧临时共享不继承。原停用和删除账号不能重启。只有来源本身是有效本地管理员、目标无管理员且企业重新批准时，才可加 --local-admin。其他人重新授予本地菜单后仍需满足目标端的核准名单、分工范围和有效期。缺少独立审批人时不能发放必审录用单。

~~~powershell
python -B continuity.py bind @target --cutoff "$proof/move-cutoff.json" --witness "$proof/witness.key" --source $id --package $package --stage $stage --employee 3 --uid '<核准 UID>' --department 1 --login '<本地登录名>'
~~~

verify 成功仍处于 ISOLATED。运维须逐项核对原端停止的证明、企业授权上限、席位、实际到岗、审批回避、消息与外部回执。使用新的空 Redis，旧缓存和会话一律不迁移。SENDING 转 UNKNOWN，排队和已领取未发送项失效，禁用自动补发。未知结果转人工核实。逐项签收后再把目标配置指向已核对的库和文件目录，按[安装说明](offline.md)在唯一目标实例授权 OPEN。失败保持封闭，记录差异、B 和 H、耗时及负责人。旧备份继续受限封存至轮换，不能宣称外部副本已全部擦除。
