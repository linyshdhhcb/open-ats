# v0.8 招聘官网技术设计

[需求](requirements.md) · [任务](tasks.md) · [决策](review.md) · [验收](acceptance.md)

基线 9003b49，应用 0.7.0，PostgreSQL 057。沿用现有模块化单体、Vue 双入口和单企业部署。目标版本 0.8.0、结构 058，已另行核准隔离验证。

## 1. 从现有调用链出发

| 当前事实和定位 | v0.8 增量 |
|---|---|
| [careers.vue](../../../web/src/views/opening/careers.vue) 已有品牌、搜索、分类、语言、详情及申请入口，主按钮进入账号流程 | 增加平行的免注册入口。公开详情只用 publicationId，返回列表恢复筛选条件和焦点。分开处理无结果、发布失效和服务失败 |
| [PublicationDTO](../../../server/src/main/java/org/openats/modules/opening/dto/PublicationDTO.java) 已有中英文标题和说明、单一地点、三类岗位、正文或 PDF 选填、金额及周期 | D01 把企业或岗位政策与编辑人选择分开。D02 决定是否加入小时工。复用当前币种和周期，不自动换汇 |
| [PublicationService](../../../server/src/main/java/org/openats/modules/opening/service/PublicationService.java) 和 [发布映射](../../../server/src/main/resources/mapper/opening/PublicationMapper.xml) 已有职位版本检查、撤下、发布窗口和分类表单绑定 | 在撤旧前校验新内容与政策。列表、详情、直接申请、上传和提交共用有效性判定，写入时锁内重查 |
| [候选人入口](../../../web/src/views/application/candidate-portal.vue)、[PortalService](../../../server/src/main/java/org/openats/modules/application/service/PortalService.java) 已有单条访问码、邮件核验和会话 | 当前访问码配合邮箱证明。新增 D03 限本稿的核验方式，不能把旧访问码直接升级为完整身份凭据 |
| [AccountService](../../../server/src/main/java/org/openats/modules/application/service/AccountService.java) 已有登录、草稿绑定与本人打开能力 | 保留账号路径。未验证邮箱不触发既有关联，手机号、邮箱、姓名均不能代替绑定证明 |
| [PortalIntake](../../../web/src/views/application/portal-intake.vue) 已有分步核对、保存、换版确认和材料校验 | 增加有序自动保存、冲突处理、附件失效后的局部恢复、状态播报及独立回执入口 |
| [IntakeService](../../../server/src/main/java/org/openats/modules/application/service/IntakeService.java) 已有请求摘要、草稿版本、已提交重放、原答案留存及分流 | 固定所有官网写入的请求标识。区分重放和首次提交，统一访客与账号路径，不复制受理实现 |

## 2. 责任和接口

opening 决定对外发布内容、时间、岗位资格及适用表单。application 负责草稿、核验范围、版本比较、告知、提交与分流。candidate 管理受控原件和真实材料。员工权限、隐私、通知沿用现行入口；跨域仅通过 api。前端不自行解释内部名额、预算或核准规则。

| 入口 | 核心契约与授权 |
|---|---|
| POST /opening/publish 与 /opening/withdrawPublication/{id}/{version} | 现有 opening:reviseJD、opening:stopIntake 及同一分工内的对应对象权限。提交职位、预期版本、有效窗口与发布内容，服务端应用披露策略。成功返回发布编号或下架结果 |
| GET /careers/jobs | 保留现有调用。公开字段白名单，不直接序列化内部职位实体。列表和单条查询同源，失效时不给出内部原因 |
| POST /portal/draft | 已有访问码路径继续工作。独立申请使用单独创建操作，避免改变旧接口的返回语义 |
| 新增 POST /portal/guest/start、/resume、/receipt | 另有 /exit 和 /discard，均在 /portal/guest 下。start 接受发布编号、联系邮箱、浏览器生成的独立续填码和请求号；resume 核验一份草稿的持有证明；receipt 只查同次提交的最小结果。具体方式见 D03，续填刷新编辑会话，退出使会话失效，放弃撤销整份授权 |
| POST /portal/intake、/upload、/save、/submit | 服务器从受限上下文确定 accessId 和公司。按操作核权，上传再验资产所有权。保存和提交携带 publicationId、revision、requestId、answers、适用的 formRevisionId、noticeVersion、formAnswers、confirmVersion 及 intentConfirmed |
| POST /application/intakeQueue/{id}、/application/resolveIntake | 现有 application:register 及本岗权限。按当前资格处理 REVIEW、UNASSIGNED，记录决定及操作者。并发处理只允许一个结果 |

新增接口的授权规则必须在[授权矩阵](../../../server/src/test/resources/security/api-authorization.md)独立登记。PUBLIC 仅表示无需员工登录，读稿、写稿、上传和回执仍须对应证明。延用 ApiResponse 数字 0 成功约定，失败提供可行动提示。无权、凭据无效及不存在对象不得揭示其他人是否投递。

## 3. 状态与一致性

### 发布和草稿

1. 发布以服务端时间判定 startsAt ≤ 当前时刻 < endsAt，且职位非保密、收件开启、在当前开放期、该发布未撤下。复用既有规则核对流程与表单。职位停收后禁止新收件，保留历史回执的独立读取能力。
2. 同一 publicationId 下换表单执行 Q09；撤旧重发产生新 publicationId，旧草稿不得静默改绑。D04 决定是否提供只读取回。页面静态缓存命中也须在提交前重新核实。
3. 访客持有证明仅关联一条草稿。编辑能力终止后不应继承已受理应聘的访问能力。现行 t_portal_access 在受理时会切换到 application_id，必须在转换时隔离旧的编辑上下文。已提交重试通过受限的回执路径处理，不能降级成按邮箱查询。

### 保存与提交

- 表单状态区分本地未保存、保存中、已确认、版本冲突、已提交。只允许一个在途保存，后续变化合并成下一次。旧响应不能把较新输入标为已保存。切换稿件时取消排队操作，丢弃上一稿迟到响应。
- 正式提交要冻结核对页内容，等未决保存明确后，以最新已确认版本提交。超时按同一份请求和请求号重试。换版、改填或新一轮确认不可沿用已完成请求号。禁止把网络重试当作主动再投。
- 核权后先核对已存在的本次提交。相同请求、相同内容返回原回执；同号异内容拒绝。首次提交对照当前草稿、发布、材料、表单和告知，锁内再次核实。与撤下、表单发布并发时，先提交者保留原事实，先失效者阻止新受理。
- 复用现有公司、职位、访问和材料锁路径，编码前列出现有各入口的实际锁序。两个连接分别反转顺序验证，不能仅靠按钮禁用。提交记录、受理决定、首访、材料关联和回执在同一事务内保持一致。失败不得留下应聘、占用或默认外发任务。
- REVIEW 和 UNASSIGNED 不提前创建正式应聘。重复判断只用于分流，不能把别人的联系方式或历史结论返回前端。正式受理时只创建一次。单纯提交不占录用席位。

### 材料和隐私

[058 基线](../../../database/baseline.sql)中 t_application.resume_id 非空，t_resume 的材料约束允许关联门户访问的报名记录没有正文和资产。优先复用已有真实姓名、来源和表单依据。无简历申请要在列表、详情、初筛、统计与导出中明确表示缺少原件；没有文件时隐藏预览和下载，不能生成空文件或默认评语。不得为此放宽手录或其他来源约束。

[PortalMapper](../../../server/src/main/resources/mapper/application/PortalMapper.xml)和[IntakeMapper](../../../server/src/main/resources/mapper/application/IntakeMapper.xml)已有访问到期、续期和草稿清理逻辑。草稿期限、编辑会话、临时材料及回执可用期分别处理。清理前核对有效引用、处理中请求和留存例外。过期访问立即拒绝，不能等待清理任务。恢复后已撤回、已失效或已清除的权利不得复活。

## 4. 页面与交付约束

- 官网与员工端沿用现有主题和图标。公开列表卡片只含获准展示字段；详情含编号、岗位说明、材料要求、薪资及投递入口。预览与上线共用公开展示组件。
- 求职者在申请、核对、结果三步中始终看见岗位和当前状态。不能把未核验的个人资料放入查询参数、浏览历史、错误报告、分析埋点或跨页面持久缓存。退回浏览器缓存、退出和切换身份均清理前一份可见资料。
- [058 增量](../../../database/migrations/058_guest.sql)增加 t_guest_access，按访问记录隔离请求号、续填码摘要、会话摘要及期限和撤销状态，扩展小时工表单类别。恢复撤销访客授权。不得用 057 既有记录补造核验、授权或告知确认。
- release.json 已指向应用 0.8.0 和结构 058。同步[行为地图](../../feature-map/README.md)、授权矩阵、性能目录、安装说明和回归工具。仅在隔离虚构环境演练。
