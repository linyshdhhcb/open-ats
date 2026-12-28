# Personio 本地文档

[总目录](../README.md)　[核验范围](checks.md)　[逐文件来源](../official/Personio/sources.json)

## 规范文件

按文件内路径和 HTTP 方法计数。别名、合作方接口和重复路径未跨文件去重。分组仅为阅读建议。

| 本地定义 | 分组 | OAS | 路径 | 操作 | 官方入口 | 备注 |
|---|---|---|---|---|---|---|
| [credentials-service-api-v2.yaml](../official/Personio/credentials-service-api-v2.yaml) | 招聘及平台 | 3.0.3 | 2 | 2 | [来源](https://developer.personio.de/openapi) | 官方独立规范 |
| [absence-period-api-v2.yaml](../official/Personio/hr/absence-period-api-v2.yaml) | 人事扩展 | 3.0.3 | 5 | 8 | [来源](https://developer.personio.de/openapi) | 官方独立规范 |
| [attendance-period-service-v2.yaml](../official/Personio/hr/attendance-period-service-v2.yaml) | 人事扩展 | 3.0.0 | 5 | 13 | [来源](https://developer.personio.de/openapi) | 官方独立规范 |
| [cost-centers-v2.yaml](../official/Personio/hr/cost-centers-v2.yaml) | 人事扩展 | 3.0.3 | 1 | 1 | [来源](https://developer.personio.de/openapi) | 官方独立规范 |
| [documents-contract-v2.yaml](../official/Personio/hr/documents-contract-v2.yaml) | 人事扩展 | 3.0.0 | 3 | 4 | [来源](https://developer.personio.de/openapi) | 官方独立规范 |
| [employment-contract-v2.yaml](../official/Personio/hr/employment-contract-v2.yaml) | 人事扩展 | 3.0.0 | 2 | 2 | [来源](https://developer.personio.de/openapi) | 官方独立规范 |
| [employment-write-api-v2.yaml](../official/Personio/hr/employment-write-api-v2.yaml) | 人事扩展 | 3.0.3 | 1 | 1 | [来源](https://developer.personio.de/openapi) | 官方独立规范 |
| [holiday-calendar-service-v2.yaml](../official/Personio/hr/holiday-calendar-service-v2.yaml) | 人事扩展 | 3.0.3 | 1 | 1 | [来源](https://developer.personio.de/openapi) | 官方独立规范 |
| [jobs-v2.yaml](../official/Personio/hr/jobs-v2.yaml) | 人事扩展 | 3.0.3 | 4 | 4 | [来源](https://developer.personio.de/openapi) | 官方独立规范 |
| [org-management-service-v2.yaml](../official/Personio/hr/org-management-service-v2.yaml) | 人事扩展 | 3.0.3 | 2 | 2 | [来源](https://developer.personio.de/openapi) | 官方独立规范 |
| [org-units-v2.yaml](../official/Personio/hr/org-units-v2.yaml) | 人事扩展 | 3.0.3 | 2 | 2 | [来源](https://developer.personio.de/openapi) | 官方独立规范 |
| [payroll-compensation-service-v2.yaml](../official/Personio/hr/payroll-compensation-service-v2.yaml) | 人事扩展 | 3.0.3 | 2 | 4 | [来源](https://developer.personio.de/openapi) | 官方独立规范 |
| [person-write-api-v2.yaml](../official/Personio/hr/person-write-api-v2.yaml) | 人事扩展 | 3.0.3 | 2 | 3 | [来源](https://developer.personio.de/openapi) | 官方独立规范 |
| [persons-service-api-v2.yaml](../official/Personio/hr/persons-service-api-v2.yaml) | 人事扩展 | 3.0.0 | 2 | 2 | [来源](https://developer.personio.de/openapi) | 官方独立规范 |
| [reports-v2.yaml](../official/Personio/hr/reports-v2.yaml) | 人事扩展 | 3.0.3 | 3 | 3 | [来源](https://developer.personio.de/openapi) | 官方独立规范 |
| [workplaces-v2.yaml](../official/Personio/hr/workplaces-v2.yaml) | 人事扩展 | 3.0.3 | 1 | 1 | [来源](https://developer.personio.de/openapi) | 官方独立规范 |
| [recruiting-service-v2.yaml](../official/Personio/recruiting-service-v2.yaml) | 招聘及平台 | 3.0.3 | 10 | 11 | [来源](https://developer.personio.de/openapi) | 官方独立规范 |
| [webhooks-configuration-service-v2.yaml](../official/Personio/webhooks-configuration-service-v2.yaml) | 招聘及平台 | 3.0.3 | 8 | 11 | [来源](https://developer.personio.de/openapi) | 官方独立规范 |

## 参考文档和导航

| 本地文件 | 内容 | 官方入口 |
|---|---|---|
| [llms.txt](../official/Personio/llms.txt) | 官方文档目录 | [原页面](https://developer.personio.de/llms.txt) |

## 逐项查找

可在当前文件搜索相对路径。请求所需的服务器地址和权限见对应规范。合作方操作需结合双方的调用方向阅读。

### 招聘及平台

| 方法 | 相对路径 | 本地文件 | 标注 |
|---|---|---|---|
| POST | `/v2/auth/token` | [credentials-service-api-v2.yaml](../official/Personio/credentials-service-api-v2.yaml) |  |
| POST | `/v2/auth/revoke` | [credentials-service-api-v2.yaml](../official/Personio/credentials-service-api-v2.yaml) |  |
| GET | `/v2/recruiting/applications` | [recruiting-service-v2.yaml](../official/Personio/recruiting-service-v2.yaml) |  |
| POST | `/v2/recruiting/applications` | [recruiting-service-v2.yaml](../official/Personio/recruiting-service-v2.yaml) |  |
| GET | `/v2/recruiting/applications/{id}` | [recruiting-service-v2.yaml](../official/Personio/recruiting-service-v2.yaml) |  |
| GET | `/v2/recruiting/applications/{id}/stage-transitions` | [recruiting-service-v2.yaml](../official/Personio/recruiting-service-v2.yaml) |  |
| GET | `/v2/recruiting/candidates` | [recruiting-service-v2.yaml](../official/Personio/recruiting-service-v2.yaml) |  |
| GET | `/v2/recruiting/candidates/{id}` | [recruiting-service-v2.yaml](../official/Personio/recruiting-service-v2.yaml) |  |
| GET | `/v2/recruiting/jobs` | [recruiting-service-v2.yaml](../official/Personio/recruiting-service-v2.yaml) |  |
| GET | `/v2/recruiting/jobs/{id}` | [recruiting-service-v2.yaml](../official/Personio/recruiting-service-v2.yaml) |  |
| GET | `/v2/recruiting/categories` | [recruiting-service-v2.yaml](../official/Personio/recruiting-service-v2.yaml) |  |
| GET | `/v2/recruiting/categories/{id}` | [recruiting-service-v2.yaml](../official/Personio/recruiting-service-v2.yaml) |  |
| POST | `/v2/recruiting/applications/documents` | [recruiting-service-v2.yaml](../official/Personio/recruiting-service-v2.yaml) |  |
| GET | `/v2/webhooks` | [webhooks-configuration-service-v2.yaml](../official/Personio/webhooks-configuration-service-v2.yaml) |  |
| POST | `/v2/webhooks` | [webhooks-configuration-service-v2.yaml](../official/Personio/webhooks-configuration-service-v2.yaml) |  |
| GET | `/v2/webhooks/{id}` | [webhooks-configuration-service-v2.yaml](../official/Personio/webhooks-configuration-service-v2.yaml) |  |
| PATCH | `/v2/webhooks/{id}` | [webhooks-configuration-service-v2.yaml](../official/Personio/webhooks-configuration-service-v2.yaml) |  |
| DELETE | `/v2/webhooks/{id}` | [webhooks-configuration-service-v2.yaml](../official/Personio/webhooks-configuration-service-v2.yaml) |  |
| POST | `/v2/webhooks/{id}/signing-secret` | [webhooks-configuration-service-v2.yaml](../official/Personio/webhooks-configuration-service-v2.yaml) |  |
| GET | `/v2/webhooks/{id}/activity` | [webhooks-configuration-service-v2.yaml](../official/Personio/webhooks-configuration-service-v2.yaml) |  |
| GET | `/v2/webhooks/{id}/events` | [webhooks-configuration-service-v2.yaml](../official/Personio/webhooks-configuration-service-v2.yaml) |  |
| POST | `/v2/webhooks/{id}/redelivery` | [webhooks-configuration-service-v2.yaml](../official/Personio/webhooks-configuration-service-v2.yaml) |  |
| POST | `/v2/webhooks/{id}/ping` | [webhooks-configuration-service-v2.yaml](../official/Personio/webhooks-configuration-service-v2.yaml) |  |
| POST | `/v2/webhooks/{id}/test-event` | [webhooks-configuration-service-v2.yaml](../official/Personio/webhooks-configuration-service-v2.yaml) |  |

### 人事扩展

| 方法 | 相对路径 | 本地文件 | 标注 |
|---|---|---|---|
| GET | `/v2/absence-periods/{id}` | [absence-period-api-v2.yaml](../official/Personio/hr/absence-period-api-v2.yaml) |  |
| DELETE | `/v2/absence-periods/{id}` | [absence-period-api-v2.yaml](../official/Personio/hr/absence-period-api-v2.yaml) |  |
| PATCH | `/v2/absence-periods/{id}` | [absence-period-api-v2.yaml](../official/Personio/hr/absence-period-api-v2.yaml) |  |
| GET | `/v2/absence-periods/{id}/breakdowns` | [absence-period-api-v2.yaml](../official/Personio/hr/absence-period-api-v2.yaml) |  |
| GET | `/v2/absence-periods` | [absence-period-api-v2.yaml](../official/Personio/hr/absence-period-api-v2.yaml) |  |
| POST | `/v2/absence-periods` | [absence-period-api-v2.yaml](../official/Personio/hr/absence-period-api-v2.yaml) |  |
| GET | `/v2/absence-types/{id}` | [absence-period-api-v2.yaml](../official/Personio/hr/absence-period-api-v2.yaml) |  |
| GET | `/v2/absence-types` | [absence-period-api-v2.yaml](../official/Personio/hr/absence-period-api-v2.yaml) |  |
| GET | `/v2/attendance-periods/{id}` | [attendance-period-service-v2.yaml](../official/Personio/hr/attendance-period-service-v2.yaml) |  |
| DELETE | `/v2/attendance-periods/{id}` | [attendance-period-service-v2.yaml](../official/Personio/hr/attendance-period-service-v2.yaml) |  |
| PATCH | `/v2/attendance-periods/{id}` | [attendance-period-service-v2.yaml](../official/Personio/hr/attendance-period-service-v2.yaml) |  |
| GET | `/v2/attendance-periods` | [attendance-period-service-v2.yaml](../official/Personio/hr/attendance-period-service-v2.yaml) |  |
| POST | `/v2/attendance-periods` | [attendance-period-service-v2.yaml](../official/Personio/hr/attendance-period-service-v2.yaml) |  |
| GET | `/v2/projects` | [attendance-period-service-v2.yaml](../official/Personio/hr/attendance-period-service-v2.yaml) |  |
| POST | `/v2/projects` | [attendance-period-service-v2.yaml](../official/Personio/hr/attendance-period-service-v2.yaml) |  |
| GET | `/v2/projects/{id}` | [attendance-period-service-v2.yaml](../official/Personio/hr/attendance-period-service-v2.yaml) |  |
| PATCH | `/v2/projects/{id}` | [attendance-period-service-v2.yaml](../official/Personio/hr/attendance-period-service-v2.yaml) |  |
| DELETE | `/v2/projects/{id}` | [attendance-period-service-v2.yaml](../official/Personio/hr/attendance-period-service-v2.yaml) |  |
| GET | `/v2/projects/{id}/members` | [attendance-period-service-v2.yaml](../official/Personio/hr/attendance-period-service-v2.yaml) |  |
| POST | `/v2/projects/{id}/members` | [attendance-period-service-v2.yaml](../official/Personio/hr/attendance-period-service-v2.yaml) |  |
| DELETE | `/v2/projects/{id}/members` | [attendance-period-service-v2.yaml](../official/Personio/hr/attendance-period-service-v2.yaml) |  |
| GET | `/v2/cost-centers` | [cost-centers-v2.yaml](../official/Personio/hr/cost-centers-v2.yaml) |  |
| GET | `/v2/document-management/documents` | [documents-contract-v2.yaml](../official/Personio/hr/documents-contract-v2.yaml) |  |
| PATCH | `/v2/document-management/documents/{document_id}` | [documents-contract-v2.yaml](../official/Personio/hr/documents-contract-v2.yaml) |  |
| DELETE | `/v2/document-management/documents/{document_id}` | [documents-contract-v2.yaml](../official/Personio/hr/documents-contract-v2.yaml) |  |
| GET | `/v2/document-management/documents/{document_id}/download` | [documents-contract-v2.yaml](../official/Personio/hr/documents-contract-v2.yaml) |  |
| GET | `/v2/persons/{person_id}/employments` | [employment-contract-v2.yaml](../official/Personio/hr/employment-contract-v2.yaml) |  |
| GET | `/v2/persons/{person_id}/employments/{id}` | [employment-contract-v2.yaml](../official/Personio/hr/employment-contract-v2.yaml) |  |
| PATCH | `/v2/persons/{person_id}/employments/{employment_id}` | [employment-write-api-v2.yaml](../official/Personio/hr/employment-write-api-v2.yaml) |  |
| GET | `/v2/holidays` | [holiday-calendar-service-v2.yaml](../official/Personio/hr/holiday-calendar-service-v2.yaml) |  |
| GET | `/v2/jobs` | [jobs-v2.yaml](../official/Personio/hr/jobs-v2.yaml) |  |
| GET | `/v2/jobs/{id}` | [jobs-v2.yaml](../official/Personio/hr/jobs-v2.yaml) |  |
| GET | `/v2/salary-bands` | [jobs-v2.yaml](../official/Personio/hr/jobs-v2.yaml) |  |
| GET | `/v2/salary-bands/{id}` | [jobs-v2.yaml](../official/Personio/hr/jobs-v2.yaml) |  |
| GET | `/v2/legal-entities` | [org-management-service-v2.yaml](../official/Personio/hr/org-management-service-v2.yaml) |  |
| GET | `/v2/legal-entities/{id}` | [org-management-service-v2.yaml](../official/Personio/hr/org-management-service-v2.yaml) |  |
| GET | `/v2/org-units` | [org-units-v2.yaml](../official/Personio/hr/org-units-v2.yaml) |  |
| GET | `/v2/org-units/{id}` | [org-units-v2.yaml](../official/Personio/hr/org-units-v2.yaml) |  |
| GET | `/v2/compensations` | [payroll-compensation-service-v2.yaml](../official/Personio/hr/payroll-compensation-service-v2.yaml) |  |
| POST | `/v2/compensations` | [payroll-compensation-service-v2.yaml](../official/Personio/hr/payroll-compensation-service-v2.yaml) |  |
| GET | `/v2/compensations/types` | [payroll-compensation-service-v2.yaml](../official/Personio/hr/payroll-compensation-service-v2.yaml) |  |
| POST | `/v2/compensations/types` | [payroll-compensation-service-v2.yaml](../official/Personio/hr/payroll-compensation-service-v2.yaml) |  |
| POST | `/v2/persons` | [person-write-api-v2.yaml](../official/Personio/hr/person-write-api-v2.yaml) |  |
| PATCH | `/v2/persons/{person_id}` | [person-write-api-v2.yaml](../official/Personio/hr/person-write-api-v2.yaml) |  |
| DELETE | `/v2/persons/{person_id}` | [person-write-api-v2.yaml](../official/Personio/hr/person-write-api-v2.yaml) |  |
| GET | `/v2/persons` | [persons-service-api-v2.yaml](../official/Personio/hr/persons-service-api-v2.yaml) |  |
| GET | `/v2/persons/{id}` | [persons-service-api-v2.yaml](../official/Personio/hr/persons-service-api-v2.yaml) |  |
| GET | `/v2/reports/attributes` | [reports-v2.yaml](../official/Personio/hr/reports-v2.yaml) |  |
| GET | `/v2/reports` | [reports-v2.yaml](../official/Personio/hr/reports-v2.yaml) |  |
| GET | `/v2/reports/{id}` | [reports-v2.yaml](../official/Personio/hr/reports-v2.yaml) |  |
| GET | `/v2/workplaces` | [workplaces-v2.yaml](../official/Personio/hr/workplaces-v2.yaml) |  |

