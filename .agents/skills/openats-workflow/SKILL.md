---
name: openats-workflow
description: 处理 OpenATS 多步骤开发、缺陷、重构或验收任务，按影响选择最少的专项技能。普通问答无需启动。
---

# OpenATS 任务分流

以下项目路径相对 Git 根目录。按[工程专题索引](../../../docs/ai-rules/README.md)选择与改动相关的规则。

先确认 Git 根目录、分支、未提交改动及用户已授范围。区分解释、设计、实施、只读审查和交付。先读 [开发入口](../../../AGENTS.md)，无需一次加载全部规则。

从仓库根运行 python -I -B -X utf8 scripts/agent_workflow.py feature --path server/src --path web/src。把 feature 换成实际意图，用预计文件替换样例。已有变更时用 --changed，跨提交追加 --base 和已核实的基准。结合用户明确指定的技能补齐遗漏。

按输出顺序读取 .agents/skills/openats-名称/SKILL.md，在当前任务内执行相关部分。先定位真实调用链，处理权限、数据与 UI 的交叉影响。纯文档只核链接和命令，单点小修走定向验证。只读任务到报告为止。

收尾时核对实际 diff、未跟踪文件与计划，补跑新增范围。中断后先检查进程、已落盘结果和当前提交，防止重复写入。

对跨会话或长时间任务，按[检查点手册](../../../docs/versions/v0.6.3/usage.md)保存目标、已完成步骤与下一步。恢复先用 resume 读取状态，核对当前提交和运行进程。分流输出 impact 指出可能涉及的功能和关联测试，manualReview 未识别项需追踪真实调用者。
