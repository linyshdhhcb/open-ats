# v0.6.2 本地验收记录

基准 be121d2。见[使用说明](usage.md)及[设计自审](review.md)。未安装外部插件，未修改个人配置。

| 检查 | 实测 |
|---|---|
| 文件与发现 | skill-creator 的 quick_validate.py 校验 10/10。python -I -B -X utf8 scripts/check_codex_skills.py 通过本机 Codex app-server 查询技能，在 open-ats、server、web 分别核对 10 个名称、启用状态和实际来源路径 |
| 分流回归 | python -I -B -X utf8 scripts/test_agent_workflow.py 通过 7 个测试。覆盖只读设计与评审、文档混入源码、跨端需求、单端修复、未知路径、失效引用、临时 Git 仓库删除及中文文件、缺项和跳过 |
| 仓库差异 | review --base 6c39d43 识别跨端及数据库变更，只选择审查。verify --changed 对本轮工具与文档选择 Quick |
| 实际报告 | 上次 Windows Backend 的 Maven 跳过报告保留退出码 2。完整 Quick 报告为 0。四种模式以构造报告检查缺项、失败、跳过及非零退出码 |
| 快速检查 | pwsh -NoProfile -File scripts/check-regression.ps1 -Mode Quick -Base be121d2 的 10 组通过。工具 19、管理员 5、安装器 5、Node 168，类型和契约通过。汇总复核无缺项 |

本次未改应用、数据库和界面。未重跑 Backend、Integration 或 Full，也未触发远程 CI。技能发现检查依赖本机 Codex CLI，独立于 CI。未用模型批量执行自然语言任务，尚无长期误选率、返工率或耗时收益结论。自审未调用其他模型。
