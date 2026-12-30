---
name: openats-feature
description: 实施 OpenATS 已确认的新功能或版本任务，贯通业务入口、后端、页面和数据。
---

# OpenATS 功能开发

以下项目路径相对 Git 根目录。按改动范围读[后端约定](../../../docs/ai-rules/backend.md)和[招聘域规则](../../../docs/ai-rules/recruiting.md)。涉及身份及数据时加读[访问控制](../../../docs/ai-rules/access.md)。

读 [产品定义](../../../docs/product/definition.md)、目标版本任务和验收文档。把每条需求对应到角色、前置状态、操作、结果及禁止产生的副作用。找出最小可独立验收的业务路径，逐条完成。

先补允许及拒绝用例，再改领域实现与调用方。涉及分工时从 [分工目录](../../../contracts/recruiting.json) 修改并运行 scripts/generate_recruiting.py，独立更新授权矩阵。核对配置核准、实际分工与菜单三者交集。服务端仍需验证对象。

页面变更先检查现有图标、样式和 [Web 规则](../../../docs/ai-rules/web.md)。核对三语、加载失败、重复提交、撤权及刷新。同步脚本、模拟数据与文档。每条任务关联实际用例和结果，不用按钮存在推断业务成功。

行为变化时同步[用户行为地图](../../../docs/feature-map/README.md)。实施完成后记录交接范围和未测项，请验证环节从用户目标重新核对。
