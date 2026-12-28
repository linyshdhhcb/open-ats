# 商业 ATS 公开接口与 OpenATS 首版设计建议

2026-12-27 研读记录　｜　[可筛选的接口索引](商业ATS接口索引.xlsx)　｜　[OpenATS 产品定义 V2.2](../../docs/product-definition.md)　｜　[迭代路线图](../../docs/development-plan.md)

**建议先写三组验收用例，再定第一批接口。** 同一人投两岗应互不影响，过时的看板操作不能覆盖新进度，最后一个名额只能发出一份有效 Offer。产品定义已有相应业务目标。下文将它们转成接口前置条件和可观察的结果，保留 v0.1 单人 HR 离线完成招聘的范围。

## 1. 从哪里读起

| 设计问题 | 厂商官方资料 | 读完应能回答 |
|---|---|---|
| 人与应聘怎样关联 | 飞书招聘的[关系图与流程](https://open.feishu.cn/document/ukTMukTMukTM/uMzM1YjLzMTN24yMzUjN/hire-v1/recruitment-development-guide)和[投递详情](https://open.feishu.cn/document/ukTMukTMukTM/uMzM1YjLzMTN24yMzUjN/hire-v1/application/get_detail) | 哪些信息属于人才档案，哪些跟随单次投递，查看薪酬还需什么权限？ |
| 如何处理一岗多渠道 | 北森的[按渠道查广告](https://open.italent.cn/#/open-document?menu=document-center&id=076a9ec4-8323-4d1c-9b03-1cde4a3106ae)和[单独启停广告](https://open.italent.cn/#/open-document?menu=document-center&id=65572d10-3b5f-49ef-ad9c-8f4f37a85a14)，Greenhouse 的[招聘站 API](https://docs.greenhouse.io/job-board) | 某个渠道下架影响哪条发布？投递提交给哪个编号？ |
| 一次流程推进要检查什么 | Moka 的[可选阶段](https://www.mokahr.com/docs/api/#-233)及[移动申请](https://www.mokahr.com/docs/api/#-135)，Greenhouse 的[应聘流转](https://harvestdocs.greenhouse.io/reference/post_v3-applications-id-move) | 职位配置了哪些阶段？当前应聘允许的操作有哪些？页面过期会怎样？ |
| 怎样核算录用名额 | Greenhouse 的[名额](https://harvestdocs.greenhouse.io/reference/get_v3-openings)与[创建 Offer](https://harvestdocs.greenhouse.io/reference/post_v3-offers)，Moka 的[需求核销](https://www.mokahr.com/docs/api/#-115)和[登记入职](https://www.mokahr.com/docs/api/#-298) | 录用单指向哪个名额？在途 Offer、候选人接受和实际到岗各记在哪一步？ |
| 怎样还原历史 | [Personio 阶段记录](https://developer.personio.de/reference/get_v2-recruiting-applications-id-stage-transitions)、[Ashby 应聘历史](https://developers.ashbyhq.com/reference/applicationlisthistory)、[Greenhouse 阶段停留记录](https://harvestdocs.greenhouse.io/reference/get_v3-application-stages) | 复试、回退和跳过的阶段在统计里各计几次？ |

### 先统一术语

- **招聘职位**在 OpenATS 使用 `opening`，对应 Greenhouse 的 [Job](https://harvestdocs.greenhouse.io/reference/get_v3-jobs)。Greenhouse 的 `Opening` 对应本地的一个招聘名额。项目约定的 `position` 保留给内部职务。
- **发布信息**在 Greenhouse Job Board 中有独立的 `id`，与 `internal_job_id` 分开。SmartRecruiters [Jobs API](https://developers.smartrecruiters.com/reference/job-api) 还区分职位、名额、广告和发布。Recruitee 招聘站路径中的 [offer_slug](https://docs.recruitee.com/reference/offersoffer_idcandidates) 标识职位广告，容易与录用单混淆。
- **人和机会**在 Lever [Data API](https://hire.lever.co/developer/documentation) 中分别用 Contact 和 Opportunity 表达。OpenATS 另有“先登记线索，确认投递意向后才形成正式应聘”的规则。导入时应先确认记录的业务含义，避免把所有机会计入投递漏斗。

## 2. 可以下载的官方 OpenAPI 规范

下表按实际取得的内容记录。OAS 是 OpenAPI Specification 的版本，API 自身版本见工作簿。表中的“操作”按每个相对路径下的 HTTP 方法计数。

| 厂商与下载地址 | OAS | 路径 | 操作 | 使用范围 |
|---|---:|---:|---:|---|
| Greenhouse [Harvest v3 JSON](https://harvestdocs.greenhouse.io/openapi/harvest-api.json) | 3.1.0 | 142 | 200 | 首选业务模型样本。新设计看 [v3 说明](https://harvestdocs.greenhouse.io/docs/overview-and-philosophy)，旧版已由[官方标为停用](https://developers.greenhouse.io/) |
| Greenhouse [授权 JSON](https://harvestdocs.greenhouse.io/openapi/auth-api.json) | 3.1.0 | 2 | 2 | 令牌签发与检查。对照[客户自建和合作方授权](https://harvestdocs.greenhouse.io/docs/authentication) |
| Ashby [主规范 JSON](https://developers.ashbyhq.com/openapi/ashby-api.json) | 3.1.0 | 246 | 246 | 含 4 个由[测评合作方实现](https://developers.ashbyhq.com/docs/creating-an-assessments-integration)的操作。另有 32 个 Webhook 事件，单独列出 |
| SmartRecruiters [Jobs API 原文件](https://api.smartrecruiters.com/jobs/api-docs) | 3.0.2 | 16 | 32 | 仅职位模块。其他模块在[各自概览](https://developers.smartrecruiters.com/docs/api-reference)提供规范入口 |
| Personio [Recruiting v2 原文件](https://developer.personio.de/openapi/recruiting-service-v2.yaml) | 3.0.3 | 10 | 11 | 扩展名为 YAML，本次响应可按 JSON 解析。可从[目录](https://developer.personio.de/openapi)核对文件 |
| Workable [创建候选人 Markdown](https://workable.readme.io/reference/job-candidates-create.md) | 3.1.0 | 1 | 1 | 单个操作，定义嵌在正文中 |
| Recruitee [官网投递 Markdown](https://docs.recruitee.com/reference/offersoffer_idcandidates.md) | 3.1.0 | 1 | 1 | 单个操作，定义嵌在正文中 |

**如何使用**　前五份可另存到本地，用支持相应 OAS 版本的工具打开。后两份先复制 `OpenAPI definition` 下的 JSON 对象。工作簿的“接口明细”可以按中文模块筛选，点击“接口说明”查看参数、响应和限制。请求字段只列举部分查询参数和请求体字段，可能来自不同请求分支，不代表必填清单。

7 份定义共 418 条路径、493 个 HTTP 操作，包含弃用项、版本别名和合作方操作。统计只反映抽样文件的覆盖范围。飞书招聘、北森和 Moka 可读官方页面，本次未确认公开的整套 OAS 文件。工作簿“中文文档”收录了 20 个定位到具体场景的链接。

## 3. 把首版规则变成接口验收

以下字段名和实现方式均为讨论建议。业务依据见[产品定义](../../docs/product-definition.md)中“招聘对象与数量关系”、名额状态及第 4.1 节。场景使用虚构编号。

### 一人多岗和过期操作

设候选人 C1 同时参加 A、B 两个职位的招聘。应聘 A1 用简历 R1，应聘 B1 用简历 R2。两位获授权 HR 都看到 A1 处于初筛。

1. HR 甲将 A1 移入面试。请求带应聘编号、来源阶段、目标阶段和读到的版本。服务端按当前授权、流程版本及实际阶段校验，写入流转记录。
2. HR 乙从旧页面提交淘汰。建议返回冲突并提示刷新，只保留甲的成功流转，不新增淘汰记录或淘汰通知。若 A1 已经进入面试又退回初筛，仅比对阶段名称会漏掉这次变化，版本号可识别旧操作。
3. 甲的请求超时后带同一请求编号重试。建议返回原处理结果，不生成第二条待办。若同一编号换了目标阶段，应提示请求冲突。先核对访问权再回放结果。
4. B1 的进度、简历和面评始终不变。只负责 B 的 HR 不得读取或变更 A1，搜索结果和附件名也应受限。

[Greenhouse](https://harvestdocs.greenhouse.io/reference/post_v3-applications-id-move) 校验 `from_stage_id`。[Ashby](https://developers.ashbyhq.com/reference/applicationchangestage) 对目标阶段已是当前阶段的请求有专门处理，归档原因仍可能更新。建议分别定义旧请求冲突、原请求重试和更正原因三种行为。

### 最后一个名额和 Offer 改稿

| 场景 | 建议验收结果 |
|---|---|
| 两名 HR 同时为不同应聘发放指向名额 S1 的 Offer | 同一业务事务校验名额和当前版本并记录占用。只能有一份有效发放，失败方不产生发送任务 |
| 原稿已批准或免审，随后改稿 | 保留历史版本。新版按当前规则重新审批或记录免审依据。旧回执、旧链接不得作用于新版 |
| 候选人接受，尚未到岗 | 保留占用，登记待入职。实际到岗后才计为填补。拒绝或撤销后须核实相关结果再释放 |
| 名额已冻结，原占用释放 | 保留冻结限制，不能立即再发。按产品规则决定在途事项的去向 |

[Greenhouse 创建 Offer](https://harvestdocs.greenhouse.io/reference/post_v3-offers) 在指定名额时检查是否存在未解决的竞争 Offer，部分字段变化会生成新版本。**OpenATS 仍按当前规则在发放时锁定名额。** 不宜因参考厂商的创建接口而把锁定时点提前到草稿。

### 简历录入与面试反馈

- [Workable](https://workable.readme.io/reference/job-candidates-create) 通过 `sourced` 区分上传和本人申请，后者会发感谢邮件。[Recruitee](https://docs.recruitee.com/reference/intro-to-careers-site-api) 的官网入口也会触发投递自动化。建议显式区分历史导入、HR 核验代录和本人投递。导入预览显示将产生的外发和待办，重复提交不重复通知。**是否默认发送确认邮件仍待产品决定。**
- [Greenhouse 评分卡](https://harvestdocs.greenhouse.io/reference/get_v3-scorecards) 提醒开发者，评价草稿不能直接代表欠交反馈。建议分别追踪评分任务和面评内容。获派面试官可以提交自己的任务，提交前看不到其他人的评分，未获派人员不能通过已知场次编号提交。取消面试不自动撤回应聘。

## 4. 后续阶段再开放哪些能力

| 交付阶段 | 参考资料与建议 | 边界用例 |
|---|---|---|
| P0 标准模式的官网与自助 | [SmartRecruiters](https://developers.smartrecruiters.com/docs/application-api) 将获取配置、提交申请、查询状态分开。建议关联发布编号、表单版本和告知版本 | 过期发布不再受理新投递。重复提交返回原回执。核验本人后才可查看个人进度 |
| P1 多渠道和外部写入 | 北森的[提交简历](https://open.italent.cn/#/open-document?menu=document-center&id=11b13e7d-7e0b-45e1-b8ff-ae0b110777e5)返回同步编号，再[查询结果](https://open.italent.cn/#/open-document?menu=document-center&id=28d21825-a081-4e55-b17a-e3496cfed26a)。建议区分受理编号、最终应聘编号和防重复请求编号 | 超时先查处理状态。已受理但处理失败的任务不计为正式应聘。下架一个渠道不关闭整份职位 |
| P1 应用授权 | 对照[飞书的投递字段权限](https://open.feishu.cn/document/ukTMukTMukTM/uMzM1YjLzMTN24yMzUjN/hire-v1/application/get_detail)和 [Oracle 的职责授权](https://docs.oracle.com/en/cloud/saas/human-resources/farws/Recruiting__Recruiting_Job_Requisitions.html)。R20 按连接、主体、资源、动作、字段及有效期约束 | 只能读取投递的应用，即使请求展开关联信息也不能得到薪资、其他主体记录或无权下载的简历。撤权后停止发送 |
| P1 同步与补偿 | [Ashby](https://developers.ashbyhq.com/docs/pagination-and-incremental-sync) 用 `nextCursor` 读本轮下一页，末页提供 `syncToken`。建议本轮写入成功后再提交同步进度 | 空页且仍有下一页时继续。落库中断时从上个成功位置恢复。重放不得漏单或重复生成待入职 |
| P1 Webhook | [Ashby 事件标识](https://developers.ashbyhq.com/docs/common-payload-data)在[重试](https://developers.ashbyhq.com/docs/retries)时保持一致。建议验明来源后按连接和事件标识去重，再校验业务对象及版本 | 同一事件投递两次只处理一次。旧事件不能恢复已撤销的录用。验签失败时不写业务数据 |

**核验范围**　匿名取得并解析 5 份独立文件和 2 个单页定义。工作簿链接按官方目录匹配并抽查正文，未逐条联网测试全部链接。未登录商业租户、调用客户业务接口、验证实际权限或导入特定第三方客户端。上述用例是设计建议，未执行应用回归。
