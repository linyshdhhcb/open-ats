# Recruitee 本地文档

[总目录](../README.md)　[核验范围](checks.md)　[逐文件来源](../official/Recruitee/sources.json)

## 规范文件

按文件内路径和 HTTP 方法计数。别名、合作方接口和重复路径未跨文件去重。分组仅为阅读建议。

| 本地定义 | 分组 | OAS | 路径 | 操作 | 官方入口 | 备注 |
|---|---|---|---|---|---|---|
| [candidates-post.json](../official/Recruitee/oas/candidates-post.json) | 招聘及平台 | 3.1.0 | 1 | 1 | [来源](https://docs.recruitee.com/reference/candidates-post) | [原始 Markdown](../official/Recruitee/pages/candidates-post.md) |
| [custom_fieldscandidatesidfields-post.json](../official/Recruitee/oas/custom_fieldscandidatesidfields-post.json) | 招聘及平台 | 3.1.0 | 1 | 1 | [来源](https://docs.recruitee.com/reference/custom_fieldscandidatesidfields-post) | [原始 Markdown](../official/Recruitee/pages/custom_fieldscandidatesidfields-post.md) |
| [departments-get.json](../official/Recruitee/oas/departments-get.json) | 招聘及平台 | 3.1.0 | 1 | 1 | [来源](https://docs.recruitee.com/reference/departments-get) | [原始 Markdown](../official/Recruitee/pages/departments-get.md) |
| [locations.json](../official/Recruitee/oas/locations.json) | 招聘及平台 | 3.1.0 | 1 | 1 | [来源](https://docs.recruitee.com/reference/locations) | [原始 Markdown](../official/Recruitee/pages/locations.md) |
| [offers-get.json](../official/Recruitee/oas/offers-get.json) | 招聘及平台 | 3.1.0 | 1 | 1 | [来源](https://docs.recruitee.com/reference/offers-get) | [原始 Markdown](../official/Recruitee/pages/offers-get.md) |
| [offers.json](../official/Recruitee/oas/offers.json) | 招聘及平台 | 3.1.0 | 1 | 1 | [来源](https://docs.recruitee.com/reference/offers) | [原始 Markdown](../official/Recruitee/pages/offers.md) |
| [offersid-get.json](../official/Recruitee/oas/offersid-get.json) | 招聘及平台 | 3.1.0 | 1 | 1 | [来源](https://docs.recruitee.com/reference/offersid-get) | [原始 Markdown](../official/Recruitee/pages/offersid-get.md) |
| [offersid-post.json](../official/Recruitee/oas/offersid-post.json) | 招聘及平台 | 3.1.0 | 1 | 1 | [来源](https://docs.recruitee.com/reference/offersid-post) | [原始 Markdown](../official/Recruitee/pages/offersid-post.md) |
| [offersoffer_idcandidates.json](../official/Recruitee/oas/offersoffer_idcandidates.json) | 招聘及平台 | 3.1.0 | 1 | 1 | [来源](https://docs.recruitee.com/reference/offersoffer_idcandidates) | [原始 Markdown](../official/Recruitee/pages/offersoffer_idcandidates.md) |
| [searchnewcandidates.json](../official/Recruitee/oas/searchnewcandidates.json) | 招聘及平台 | 3.1.0 | 1 | 1 | [来源](https://docs.recruitee.com/reference/searchnewcandidates) | [原始 Markdown](../official/Recruitee/pages/searchnewcandidates.md) |

## 参考文档和导航

| 本地文件 | 内容 | 官方入口 |
|---|---|---|
| [llms.txt](../official/Recruitee/llms.txt) | 官方文档目录 | [原页面](https://docs.recruitee.com/llms.txt) |
| [audit-logs.md](../official/Recruitee/pages/audit-logs.md) | Audit logs | [原页面](https://docs.recruitee.com/docs/audit-logs) |
| [authentication-1.md](../official/Recruitee/pages/authentication-1.md) | Authentication | [原页面](https://docs.recruitee.com/reference/authentication-1) |
| [example-xml-feed.md](../official/Recruitee/pages/example-xml-feed.md) | XML feed example | [原页面](https://docs.recruitee.com/docs/example-xml-feed) |
| [feed.md](../official/Recruitee/pages/feed.md) | Feed documentation | [原页面](https://docs.recruitee.com/docs/feed) |
| [getting-started.md](../official/Recruitee/pages/getting-started.md) | Getting Started | [原页面](https://docs.recruitee.com/reference/getting-started) |
| [intro-to-careers-site-api.md](../official/Recruitee/pages/intro-to-careers-site-api.md) | Intro to Careers Site API | [原页面](https://docs.recruitee.com/reference/intro-to-careers-site-api) |
| [quickstart.md](../official/Recruitee/pages/quickstart.md) | Quickstart | [原页面](https://docs.recruitee.com/reference/quickstart) |
| [webhooks.md](../official/Recruitee/pages/webhooks.md) | Webhooks | [原页面](https://docs.recruitee.com/docs/webhooks) |

## 逐项查找

可在当前文件搜索相对路径。请求所需的服务器地址和权限见对应规范。合作方操作需结合双方的调用方向阅读。

### 招聘及平台

| 方法 | 相对路径 | 本地文件 | 标注 |
|---|---|---|---|
| POST | `/c/{company_id}/candidates` | [candidates-post.json](../official/Recruitee/oas/candidates-post.json) |  |
| POST | `/c/{company_id}/custom_fields/candidates/{id}/fields` | [custom_fieldscandidatesidfields-post.json](../official/Recruitee/oas/custom_fieldscandidatesidfields-post.json) |  |
| GET | `/c/{company_id}/departments` | [departments-get.json](../official/Recruitee/oas/departments-get.json) |  |
| GET | `/c/{company_id}/locations` | [locations.json](../official/Recruitee/oas/locations.json) |  |
| GET | `/c/{company_id}/offers` | [offers-get.json](../official/Recruitee/oas/offers-get.json) |  |
| GET | `/offers/` | [offers.json](../official/Recruitee/oas/offers.json) |  |
| GET | `/c/{company_id}/offers/{id}` | [offersid-get.json](../official/Recruitee/oas/offersid-get.json) |  |
| POST | `/c/{company_id}/offers` | [offersid-post.json](../official/Recruitee/oas/offersid-post.json) |  |
| POST | `/offers/{offer_slug}/candidates` | [offersoffer_idcandidates.json](../official/Recruitee/oas/offersoffer_idcandidates.json) |  |
| GET | `/c/{company_id}/search/new/candidates` | [searchnewcandidates.json](../official/Recruitee/oas/searchnewcandidates.json) |  |

