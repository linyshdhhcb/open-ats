# 下载与核验说明

[资料总览](../README.md)　[逐文件来源及校验值](sources.json)　[逐操作清单](operations.json)　[校验明细](validation.json)

## 收录范围

2026-12-27 对上次筛选的 11 家产品做匿名获取。边界是厂商公开文档目录、模块概览明确给出的下载链接，以及官方 Markdown 提供的 JSON 定义。未访问客户租户、未尝试业务请求。目录随时间变化，本地结果不代表厂商全部内部接口。

| 来源 | 本地内容 | 统计口径 |
|---|---|---|
| [Greenhouse](https://harvestdocs.greenhouse.io/openapi) | Harvest 和鉴权 2 份原始 JSON，10 篇指南、招聘站文档和文档目录 | 202 个操作，鉴权 2 个包含在内 |
| [Ashby](https://developers.ashbyhq.com/openapi) | 2 份原始 JSON、13 篇指南、文档目录 | 246 个操作，含 4 个合作方实现项。另有 32 个顶层事件。另列的测评分册没有路径 |
| [SmartRecruiters](https://developers.smartrecruiters.com/docs/api-reference) | 30 份公开分册，27 份 JSON、3 份 YAML | 327 个操作，含两份已弃用分册的 15 个操作。在非弃用分册中也可能有单项弃用 |
| [Personio](https://developer.personio.de/openapi) | v2 目录 18 份。文件保留官方 .yaml 扩展名 | 75 个操作。其中招聘分册 11 个，凭据与 Webhook 13 个，其余 51 个人事扩展操作 |
| [Workable](https://workable.readme.io/llms.txt) | 110 份 Markdown，提取 104 份页面内的 OpenAPI JSON | 63 个招聘及平台操作，41 个人事扩展操作 |
| [Recruitee](https://docs.recruitee.com/llms.txt) | 18 份 Markdown，提取 10 份页面内的 OpenAPI JSON | 10 个操作 |
| [飞书招聘](https://open.feishu.cn/document/ukTMukTMukTM/uMzM1YjLzMTN24yMzUjN/hire-v1/recruitment-development-guide)和 [Moka](https://www.mokahr.com/docs/api/) | 飞书招聘重点 22 页和 2 张图，Moka 一体式 HTML 文档与本地资源 | 可阅读资料，未计入 OAS |
| [北森](https://open.italent.cn/#/open-document?menu=document-center)、[Lever](https://hire.lever.co/developer/documentation)、[Oracle](https://docs.oracle.com/en/cloud/saas/human-resources/farws/Access_Metadata.html) | 北森为 6 条已核实深链接。Lever 为 Data API、Postings API。Oracle 为申请、相关操作和职责等 12 页 | 北森详情需联网。Oracle 针对租户的 describe 需要相应环境。本次未确认三家可匿名获取的整套招聘 OAS |

Workable 和 Recruitee 的通用规范目录请求均返回 404，改从文档目录列出的页面取得嵌入定义。所有拆出的 JSON 均与对应原文中的对象逐份比较。保留每份文件自己的服务器、版本和引用上下文，不把它们直接拼成一个 API。

## 校验结果和使用限制

1. **解析和计数。** 166 份定义，165 份有路径。52 份来自独立下载，114 份来自单页嵌入。按每份文件的 paths 累加得到 780 条路径、964 个顶层 HTTP 操作。跨文件同名路径、别名、合作方及弃用操作均保留。事件和回调不加入这个数。
2. **结构。** 在本地用 jsonschema 4.26.0 对照 OpenAPI Initiative 的 [3.0 结构规则](https://spec.openapis.org/oas/3.0/schema/2024-10-18)与 [3.1 结构规则](https://spec.openapis.org/oas/3.1/schema/2026-11-05)检查。YAML 的数字响应码键在内存中按 JSON 属性名读取，原文件不变。166 份通过该层结构检查。规则副本 [3.0](oas-3.0-schema.json) 和 [3.1](oas-3.1-schema.json) 单列，不计入 ATS 文件。未做所有格式、示例和嵌套数据模型的语义验证。
3. **引用与路径。** 另查 4,837 处 `$ref` 的目标和路径空白。结构检查不能代替引用检查。下表保留三项需人工注意的情况。
4. **阅读副本。** Lever、Oracle、Greenhouse 招聘站提供无在线脚本的 HTML 阅读版及原始 HTML 文本。Moka 保留本地导航和样式，停用在线客服脚本，同时存档原始 HTML 文本。各自目录的 `original/*.html.txt` 为原文件。Markdown 仍可能含在线链接或图片，部分厂商站内跳转需要联网。
5. **完整性。** [来源清单](sources.json)包含相对路径、来源地址、页面和 SHA-256。阅读版和原始 HTML 分记校验值。北森为本地整理导航。全包校验值见根目录的 `SHA256SUMS.txt`，不包含清单自身。未在特定客户端导入或发起调用。

| 本地文件 | 发现 | 使用建议 |
|---|---|---|
| [Ashby 测评分册](../official/Ashby/ashby-api-assessments-partner-implemented-endpoints.json) | 顶层 paths 为空 | 查看[主规范](../official/Ashby/ashby-api.json)的 assessment.list、assessment.start、assessment.cancel 和 customFields.fetch。由合作方实现 |
| [SmartRecruiters 面试模板](../official/SmartRecruiters/interview-templates-api.json) | 一个引用指向未定义的 `#/components/schemas/ObjectId` | 可阅读其他定义。对涉及该字段的模型先查[官方概览](https://developers.smartrecruiters.com/reference/overview)与版本，别猜测数据类型 |
| [Workable 审批页定义](../official/Workable/oas/offersidapprove-copy.json) | 路径出现 `/offers/{id}/approve (COPY)`，与[页面正文](../official/Workable/pages/offersidapprove-copy.md)不一致 | 保留冲突供研究。不要据此自动生成可调用地址 |

## 如何复核版本

定义和计划为工作区 `docs` 下的现有文件。为方便带出资料包，没有把项目正文和源码合并到厂商目录。评审使用的版本指纹如下。

| 文件 | SHA-256 |
|---|---|
| product-definition.md | `7CFEFC10663C598F985B2A577EE8B9F1C070A5F70DDEE956A4D176D590FDC453` |
| development-plan.md | `B1D9C7F787C45E2F57E16E4E71845A256316A3F58F2CE27566A6C7ACDE6C031D` |

厂商原文按各自条款使用。本次只保存在本地用于研究，未向外发布。
