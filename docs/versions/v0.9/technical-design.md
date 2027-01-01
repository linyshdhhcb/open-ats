# v0.9 技术设计

[需求](requirements.md) · [决策](review.md) · [任务](tasks.md) · [验收](acceptance.md)

基准 17f376b。记录 058 现状与六项已批准的变更目标。

## 1. 现有入口与差距

| 路径 | 当前实现 | 本版工作 |
|---|---|---|
| 免注册提交 | [访客服务](../../../server/src/main/java/org/openats/modules/application/service/GuestService.java)和 t_guest_access 约束一稿。受理后最小回执 | 回执旁提供协助说明，不能用访客会话换取本人资料。重新签发本人入口不应延长访客有效期 |
| 单份访问 | [候选人页面](../../../web/src/views/application/candidate-portal.vue) → [请求封装](../../../web/src/api/application/portal-api.ts) → [控制器](../../../server/src/main/java/org/openats/modules/application/controller/PortalController.java) → [服务](../../../server/src/main/java/org/openats/modules/application/service/PortalService.java) → [SQL](../../../server/src/main/resources/mapper/application/PortalMapper.xml) → t_portal_access、t_portal_event | 保留访问码加邮件核验。补一次性链接、重发及撤权、人工协助结果和跨设备提示 |
| 个人中心 | [账号服务](../../../server/src/main/java/org/openats/modules/application/service/AccountService.java)与 [AccountMapper](../../../server/src/main/java/org/openats/modules/application/mapper/AccountMapper.java)操作 t_portal_account 及已绑定访问行 | 明确登入账号与打开一份应聘的区别。改绑后旧账号失去该条，禁止按新邮箱自动重挂 |
| 授权和消息 | 本人服务同步投递核验码，失败清理挑战。面试邀请使用 t_interview_invite_item 记录尝试、排队和发送结果 | 两条通道分别处理。对失败、迟到退信、人工复核和重试增加可复核记录，禁止把验证码正文放进通用待发队列 |
| 业务办理 | profile 聚合对外进度、预约、撤回、补件、录用和入职。申请服务负责材料版本 | 从服务端返回可办动作和公开说明。写入再校验，前端按钮状态不能代替授权 |

沿用模块化单体和现有 Vue 双入口。把邮件核验、联系方式复核、对外资料组装分别放在 application 内的独立职责类。避免继续把复核状态机塞入 PortalService。面试、录用、入职沿既有 api 协作，独立网关和第二套候选人档案不在本版引入。

## 2. 契约及失败语义

以下省略统一 /api 前缀。既有接口以[授权矩阵](../../../server/src/test/resources/security/api-authorization.md)和实际 DTO 为准。表内为既有调用方和本次差异，新增路径见第 5 节。

| 已有入口 | 输入和允许结果 | 冲突与空值 |
|---|---|---|
| /application/portal/{id} | 在职且分工具备本岗登记、读取和联系方式范围的招聘员签发单份访问码 | 受限应聘、无有效邮箱或改派后原负责人拒绝。不可从历史简历覆盖已核验的新联系地址 |
| /portal/request、/verify、/review | reference 发起，reference 与 proof 核验。核验成功返回单份会话。协助请求公共响应一致 | 超时、已用、错用途或错记录不返回任何本人数据。review 成功不代表已复核 |
| /portal/account/send、login、mine、open、bind、logout | 原登录使用邮箱证明。现增加独立个人凭据，双重核验后才列出显式绑定项。open 校验账号与访问行。bind 复核有效单份证明和邮箱匹配 | 空列表不提示同邮箱其他记录。禁止从未绑定编号打开，退出后重查关联会话 |
| /portal/profile、/supplement、/withdraw/{version} | profile 仅返回当前本人公开字段。补件使用原请求号，撤回携带应聘版本 | 无待办返回空集合，无当前录用或入职计划返回空值。请求未知先重读。禁止把未知当作失败重办 |
| /portal/change、/confirm、/consent | 新地址与 oldProof、newProof 配对。用途按 purpose、noticeVersion、expectedEvent、granted 提交 | 相同地址、交换证明、旧告知或旧事件拒绝，不追加授权 |
| /portal/book | optionId，改期另带 previous 和 arrangementVersion。成功重读预约 | 余量不足或原安排已变更时不释放原预约。取消须单独办理，不能用空选项或撤回应聘代替 |
| /portal/respond | 采用 [OnlineOffer.Reply](../../../server/src/main/java/org/openats/modules/application/api/OnlineOffer.java) 的 offerId、version、contentVersion、occupationId、issueSeq 和 decision | 任一标识不匹配、已撤回或过期均不写入。不得自动代入最新版本 |
| /portal/joining | 采用 [Joining.Command](../../../server/src/main/java/org/openats/modules/application/api/Joining.java)，按操作限定计划版本、日期、材料版本及说明 | 本人仅可确认、申请延期、放弃、上传。共用 DTO 中的员工操作值不授予本人 |

沿用 ApiResponse。成功为 0，参数及当前公开入口的无效凭据沿用 30001，员工越权沿用 30005。版本冲突走业务错误通道并提供刷新提示，不把内部异常、邮箱命中情况或其他应聘编号放入提示。前端不得靠匹配中文消息决定是否重试。

## 3. 业务实现

### 本人入口与链接

- 邮件链接只打开核验页。建议在独立页面用 URL 片段交付短时一次性证明，立即清除地址栏原值，不加载第三方资源，不写日志、存储或跳转参数。GET、邮件预览和自动预取不消费证明。输入独立访问码并主动确认后才通过 POST 核验。账号登录和单份核验不互换。
- 服务端绑定公司、访问行、用途、目标版本、联系方式版本和期限。核验挑战建议沿用单份 10 分钟、会话 30 分钟。重发以最新挑战为准，重签访问码才轮换长期引用并终止旧会话。发送失败清除新挑战，旧证明不恢复。过期以服务端时钟为准。
- 已经核验不等于同意具体业务。面试、Offer 等动作必须进入本人核对页再次确认。旧轮次链接即使重新登录，也不能直接对新轮次执行原操作。

### 共用邮箱与历史账号

- 058 的账号以邮箱唯一。仅在账号层加一道“同邮箱即本人”判断不能区分两名使用者。建议首版保留一地址一个账号，不推出同地址多账号。单独验证邮箱只确认收件能力，不下发历史清单、计数、预填、文件或能打开旧记录的会话。
- 新账号经单份证明后建立独立个人凭据，建议一次展示随机恢复码，只持久化摘要及凭据版本。账号已存在时不允许另一个持有单份证明的人覆盖、重置或获得其余关联。不能加入该账号时继续使用独立访问码，禁止自动合并。
- 老账号升级后不按首次邮箱登录认领。已关联项先保持不可见，每条通过其独立证明或人工复核后再开放。仅有旧账号会话、历史 verified_at 或新邮箱均不足以签发个人凭据。丢失或轮换时撤销旧账号会话，逐条重新核对，不能将原关联整体交给新控制人。候选人不愿建立账号仍能单份办理。
- 实施前评估凭据摘要、版本、每条关联核验状态的存储及撤销。与 D03 一并提交结构评审。多账号方案会牵涉邮箱唯一约束、登录定位与恢复歧义，暂不采用。

### 联系方式与人工复核

1. 保留双码改绑。原渠道不可用时，员工端新增受理、复核、驳回及失效操作。公共协助请求只登记意向，不允许提交新地址即接管。复核人仅看最少依据摘要，禁止在自由文本内保存证件或凭据。
2. 建议复核任务记录公司、目标访问行、申请时联系方式版本、发起及复核分工、结果、有效期、原因码和请求号。复核通过后还须完成新渠道核验。人员离岗、改派或目标变化必须重查权限及任务归属。
3. 改绑提交时锁定关联对象，复核版本和证明，原子更新该条联系地址、轮换旧引用、清除挑战与会话、解除原账号关联、终止该条访客授权、撤销旧面试联系授权并使旧待发项失效。只保留可审计的事实，不回写历史简历。失败全部回滚。重新交付入口必须使用当前已核验地址。
4. 本人取消沿用 /portal/book，cancel=true 与 previous 互斥。以本应聘、已选 optionId 和 arrangementVersion 唯一标识取消目标。重复操作返回已变化提示并重读，不能重复取消；用户界面独立确认。退信去重使用公司、批次、投递项和尝试号，重复登记须与首次原因一致，不能覆盖原原因。

### 投递结果与并发

| 时点 | 保存的事实及后续动作 |
|---|---|
| 排队或已领取 | 投递前重查本人访问、地址版本、场次版本与授权。改绑、撤销或取消先提交时标记 INVALID，禁止发出 |
| 正在发送 | 不承诺撤回已交给邮件系统的内容。记录原尝试的最终结果，超时转 UNKNOWN。不得继续向旧地址补发 |
| 邮件系统受理 | ACCEPTED 不代表 DELIVERED，更不代表候选人确认。退信作为独立事实关联尝试，不篡改此前事件 |
| 退信或返回未知 | 仅允许可归属的证据更新对应尝试。无法关联交经办人复核。新地址、新场次及新授权不继承旧退信。重复登记只产生一条事实 |

写路径先盘点现有账号、访问、应聘、场次和席位锁顺序，再按相同顺序增加锁。账号关联操作先账号后访问，只有访问行的路径不得反向获取账号锁。撤销与确认在同一目标上串行，业务模块内部沿用已有锁顺序。跨模块冲突用独立连接观察真实等待，双方顺序均要覆盖。幂等键按公司、对象、操作和请求号分隔，核对内容摘要。同号同内容返回原结果，同号异内容不改原结果。外部投递不随数据库回滚，单独记录未知结果。

## 4. 数据和交付边界

[当前基线](../../../database/baseline.sql)已有账号、单份访问、访客、申请、授权事件和邀请尝试。优先复用这些事实。新增结构见 [059 迁移](../../../database/migrations/059_self_service.sql)。不得把旧 verified_at 推断成新授权或人工复核，不导出可用凭据。恢复后不得复活已撤权会话、已消费证明、原地址排队消息或失效访客码。

结构 059 已另行获准，仅限隔离验证。新增个人凭据摘要与版本、联系方式及复核版本、调岗时校验的原分工、复核操作历史和退信标记。旧绑定逐条重证，原应聘、简历和授权事实保留。实现时同步[行为地图](../../feature-map/README.md)、授权矩阵、测试目录、配置说明和离线交付。仅用隔离虚构数据和本机接收器。

## 5. 059 实施契约

| 方法与路径 | 可用主体和关键输入 | 成功结果 |
|---|---|---|
| POST /portal/account/login | 本人提供 email、proof、personal 与 enroll。第一次明确选择创建，后续不得以再次创建覆盖原凭据 | 个人中心会话。无个人码、重复证明、未获授权的重新设置均不能读取旧列表 |
| POST /portal/confirm | 单份本人会话、oldProof、newProof，二者须来自同一未过期申请 | 返回一次新访问码，旧引用、绑定、会话和同条访客授权同时失效 |
| POST /application/contact/start | application:register 与读取、联系方式、普通在办应聘的当前所有者，提交 applicationId、email、basis | 返回独立复核码。仅限人工复核开关开启，拒绝同址和并行有效申请 |
| POST /privacy/contact/queue | privacy:review、privacy:query 和部门范围内经理复核分工，输入 companyId | 只返回待复核的应聘编号、版本和依据分类，无邮箱、验证码或访问码 |
| POST /privacy/contact/decide | 独立复核人提供 companyId、applicationId、version、approve | 记录通过或驳回。通过本身不换绑；变更分工、超时、本人自审、重复决定拒绝 |
| POST /portal/recover | 复核码 ticket。省略 proof 时仅向已批准的新地址申请核验邮件，提交 proof 时完成核验 | 发码返回空值。完成返回新的单份访问码，旧身份失效。失效记录不会恢复 |
| POST /interview/invitation/bounce | interview:invite、当前授权及本人发起的批次，companyId、batchId、itemId、attempt、reason | 保留原发送事实，返回 BOUNCED 投影。该次授权不再支持后续邀约，重复同因登记不增加历史。拒绝更改已登记原因 |

个人凭据与手工核验仅保存摘要，复核记录归属单份访问。复核期限最长 24 小时，发码后有效期不超过十分钟及原复核截止时间。过期后立即拒绝，服务启动、受理和读取队列时分批清理。授权撤销或改派后须按当前分工重新核对。

应用开关、独立部署及失败处理见[操作手册](operations.md)。默认不开启人工改绑，默认不增加投递成功邮件。邮件发送结果只反映实际掌握的证据。导出剔除个人凭据、待改地址及复核证明，未完结复核在可迁出副本中失效。恢复时注销原绑定和会话，保留历史申请与事件，不复制原有办理权。
