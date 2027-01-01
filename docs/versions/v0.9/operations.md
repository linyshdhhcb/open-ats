# v0.9.0 业务权限、迁出与恢复手册

本版结构为 PostgreSQL 16 的 059。仅使用虚构数据演练。新装先读[离线安装](offline.md)，表、文件及外发责任见[数据清单](../v0.6/inventory.md)，业务权限和演练范围见[验收记录](acceptance.md)。

## 协作配置与办理

在原企业 actions 中按需核准 DEPARTMENT_TOTALS（R06，仅指定部门）、TEAM_COLLABORATE（R03、R04、R07）及 SCREEN_EVALUATE（R07、R08）。均不自动授予。R06 从工作台招聘协作看汇总。办理协作和评估须有招聘看板及 application:board，R03 交接另需 opening:reassign 与同范围职位读取、改派分工。保密交接需保密资格。指定面试官与审批人沿用原核准名单。

从工作台、招聘职位或看板打开招聘协作，选择公司和职位。先添加职位成员，或只给单条应聘限时协助。评论可选择一名已获权成员；派单后由办理人选择指定任务和起止时间委托。接替人必须已具备同范围协作资格。R03 选择接手人并填写原因，预览阻断项，再确认可交接行。结果未知时先核对我的交接记录。审批、隐私和面试签署须按对应业务入口核实。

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

## 候选人自助

1. 免注册投递后，续填码只可查看回执。招聘员在本人负责的应聘详情核对身份后，签发该份访问码并通过独立渠道交付。登录入口为 /careers.html?portal。本人申请邮件核验，打开带证明的链接后只需填独立访问码。重新发送会让旧证明失效。
2. 个人中心首次使用需生成并单独保管个人码，随后核验邮箱。已有账号登录须同时提供个人码和邮件核验码。不要把个人码、单份访问码与核验邮件放在一起。同一地址只支持一个个人中心，共用邮箱者使用各自单份入口。旧申请逐份关联，不能凭邮箱找回所有申请。
3. 邮箱仍可用时，在本人页面验证新旧邮箱，单独保存新访问码。改绑仅作用于本条。旧账号会失去这条应聘的关联，其他关联不变。重新核验后按需重新同意面试邮件。结果不明时联系招聘员，不按旧地址反复重发。
4. 原邮箱不可用时，用该份访问码申请人工核实。获准启用人工复核后，招聘员在候选人详情核实身份及新地址，选择核实方式并将复核码独立交给本人。有相应部门范围的另一名隐私审核人员在隐私请求中选择人工改绑复核，按应聘编号独立核实或驳回。复核码最长有效 24 小时。本人从单份入口展开“已取得人工复核码”，申请新邮箱证明，十分钟内确认，且不超过原截止时间。复核期间改派或人员失权时联系现负责人重新办理。无独立复核人时线下办理。
5. 在“我的邀约批次”中对照投递尝试，只有收到可归属的退信证据才登记。单纯未回复不是退信。已退信的面试联系授权停止用于新的邀请。先线下核实，再由本人决定是否重新授权。发送结果未知不能直接重发。
6. 本人确认预约、改期及取消分别针对具体场次，撤回应聘另行确认。补资料保留历史版本。答复录用时核对内容版本和发放轮次。确认计划、上传资料及提交延期申请不代表实际到岗，仍由员工核实。

### 部署选项

| Spring 属性 | 默认 | 作用 |
|---|---|---|
| openats.careers.enabled | true | 关闭后公开列表为空，停止新投递，现有单份本人入口仍可单独办理 |
| openats.portal.enabled | true | 关闭本人中心与单份自助，保留退出和独立访客路径。需提前告知线下联系人 |
| openats.portal.mail-enabled | true | 控制候选人核验和面试邀请邮件，不改变员工登录邮件。还需已有 SMTP 配置及业务授权 |
| openats.portal.manual-review | false | 仅在已安排独立隐私审核人员时启用。自助或邮件停用时不能办理 |
| openats.portal.url | 空 | 邮件中的可信本人页面地址，示例 https://careers.example.invalid/careers.html?portal。不得带片段或个人信息。未配置时手输证明 |

按配置重启生效。关闭自助或本人邮件会清理未用核验、未完成复核和待发邀请，发送中转未知。关闭自助还注销账号与单份会话。恢复开关不补发旧消息。复核、恢复和退信只使用隔离虚构记录演练，不得使用真实收件人。

## 招聘官网与免注册投递

在发布预览中核对公开薪酬、地点、截止时间及表单。openats.careers 下的 pay-required 默认关闭，pay-required-openings 可按岗位编号增加要求。embed-origins 默认空，配置精确 HTTPS 来源后才可嵌入 /api/careers/embed 列表。申请在独立页面完成。

小时工表单可免简历。选择免注册申请，填写联系邮箱，单独保管每份申请的续填码。退出后从“续填与回执”恢复。新会话替代旧会话。无法确认提交结果时先查回执。共用邮箱不能找回续填码。收件不表示已通过核实，招聘员仍需按原流程处理待核实和待分配记录。

默认 draft-days 为 7，asset-hours 为 24，session-minutes 为 30。放弃草稿后原码失效。恢复时一并核对访客授权撤销，企业迁出不携带访客凭据。

## 维护既有 059 环境

先执行[结构检查和菜单预览](database.md)。只支持核准的同版校准与 059 备份，空库基线不得在既有环境上执行。隔离还原后按原始备份校验并签章，再单独校准菜单。确认唯一写入端和准入条件前保持停写。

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
