# 使用 OpenATS 项目技能

从 open-ats 或其子目录启动新会话。直接说“修复面试预约切换时区后日期变化”即可，也可显式使用 `$openats-workflow`。工作流按需读取专项文件。单独请求专项时可直接点名，例如 `$openats-review 只读审查本次改动`。若当前会话从仓库外启动，先打开[仓库入口](../../../AGENTS.md)和[工作流](../../../.agents/skills/openats-workflow/SKILL.md)。

| 意图 | 用法与边界 |
|---|---|
| docs | 只改文档，核对链接、示例和差异。混入程序改动时人工复核范围 |
| design | openats-architect 梳理边界与反例，openats-review 复核设计。保持只读，用户要求的文档可单独交付 |
| feature | openats-feature 对照需求闭环。跨端、共享契约或结构变化先设计 |
| bugfix | openats-bugfix 记录修复前失败和同例复测 |
| refactor | openats-refactor 对照行为、调用者及增量指标 |
| review | openats-review 只输出基于证据的结论 |
| verify | openats-verification 选择验证范围。数据库和页面分别补 openats-database 和 openats-browser-test |
| deliver | openats-delivery 核对提交、版本与制品。按用户授权实施，单纯合并不自动触发发布 |

换开发机或新增技能后，可运行 python -I -B -X utf8 scripts/check_codex_skills.py。该检查需要支持 app-server 的 Codex CLI，读取本地技能清单并检查项目路径和同名冲突，不发起模型对话。

## 计划和复核

在仓库根运行以下示例。分流器接受结构化意图，不解析自然语言。Agent 负责理解用户请求。文件参数使用相对仓库根的路径。预估范围与实际差异可合并，跨提交用 --base 指定基准。Git 工作树可能包含用户的其他任务，先确认归属。工具仅打印建议，不执行写操作。

~~~powershell
python -I -B -X utf8 scripts/agent_workflow.py feature --path server/src --path web/src --path database/baseline.sql
python -I -B -X utf8 scripts/agent_workflow.py bugfix --path web/src/api/http-client.ts
python -I -B -X utf8 scripts/agent_workflow.py review --base main
python -I -B -X utf8 scripts/agent_workflow.py verify --changed
~~~

根据实际风险选择[回归模式](../../ai-rules/verification.md)。发布、跨域、未知范围建议 Full，普通工具改动选 Quick。工作流保留必要的定向回归。若只要求检查或计划，给出建议即可。

~~~powershell
pwsh -NoProfile -File scripts/check-regression.ps1 -Mode Quick
$code = $LASTEXITCODE
python -I -B -X utf8 scripts/agent_workflow.py --mode Quick --summary '<本次输出目录>/summary.json' --exit-code $code
~~~

回归脚本末尾已自动检查汇总，第二条 Python 命令适合独立复查。0 表示该模式证据齐全，1 表示失败，2 表示不完整。对照完整日志、提交和代码差异，汇总文件本身无法证明来源。使用旧报告时按现行必需检查项标记缺项。

## 每次交付保留什么

记录任务范围、基准与最终提交、改动入口、最小反例、验证命令和结果、跳过或待办。跨模块变更追加授权与数据副作用的独立核对。保留真实复现证据，避免写入凭据或人员资料。按版本汇总误选、漏测、返工与耗时，先建立样本再比较收益。

增加技能时同时更新 scripts/agent_workflow.py 的目录与选择条件，在 scripts/test_agent_workflow.py 增加应触发与不应触发的案例。改动回归步骤时同步更新必需项集合。无需把技能复制到用户目录。
