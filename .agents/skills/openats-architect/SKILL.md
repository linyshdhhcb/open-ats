---
name: openats-architect
description: 评估 OpenATS 跨模块需求、接口或数据模型变化，输出设计决策和可执行验收条件。
---

# OpenATS 架构设计

以下项目路径相对 Git 根目录。

从 [模块约定](../../../docs/ai-rules/backend.md) 和 [业务规则](../../../docs/ai-rules/recruiting.md) 定位责任模块。沿一个真实入口追到控制器、服务、Mapper、表、事件及 Web 调用，列出已有实现和可复用契约。

先写输入、返回、错误码、空值和版本冲突语义。区分同企业、职责范围和本人入口。跨模块只经 api，记录事务边界、锁顺序、失败回滚和重试。用应聘改派后原负责人重试作为反例。

对比最小修改和拆分的影响，说明采用方案及未决的产品决策。版本需求写进相应 technical-design.md，列出允许、拒绝和无副作用的验收方法。纯设计到此结束。实施后用 ArchitectureTest 和相关数据库用例复核。
