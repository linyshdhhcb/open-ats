# v0.6.3 验收记录

对照[六项任务](tasks.md)与[使用说明](usage.md)逐项记录本地执行范围。旧运行记录不代表新提交通过。

## 分项实测

| 任务 | 验证及结果 |
|---|---|
| G01 | python -I -B -X utf8 scripts/feature_map.py 读取现行菜单与接口目录，25 个行为组覆盖 21 个菜单页面和 268 条接口。查询按实际矩阵返回入口权限和测试。该覆盖指归属清单，未声称对每条接口录屏 |
| G02 | 本地任务 V063-STOP 在保存验证检查点后让验证进程以 77 退出。另一 Python 进程恢复到序号 3，读回交接信息，拒绝直接完成，并可进入返工。并发写同一序号只接受一次。未实际重启电脑或创建新聊天 |
| G03 | V063-UI 使用本机已有的 0.6.1 构建，Chrome 双入口 6 个合成响应场景通过。复测留下 6 张截图、6 段 WebM 与结果摘要。ffprobe 验证时长均非零。另跑 tests/v06/candidate_http.py，本机隔离 PostgreSQL、Redis 和 SMTP 验证登录、保存草稿、换版确认、官网投递、退出和第二连接 SQL |
| G04 | 对照 6 个历史问题核对真实 Java 测试方法，模拟方法缺失时拒绝。此项为引用校验，Java 断言仍由 Backend 执行 |
| G05 | /application/advance 命中看板及 4 个关联域。面试页面命中面试、看板、表单和工作台。曾因 Python 隔离解释器未加载同目录模块导致分流失败，已补脚本导入和独立进程回归 |
| G06 | Quick 10 组通过。分流、开发交接、自动验证、审查、完成分步保存。实际自审未冒充独立复核。改变源码后旧记录返回 STALE，重新取证后通过。测试覆盖拒绝、摘要变化、跳步和错序 |

## 复测

运行 python -I -B -X utf8 scripts/test_quality_loop.py、python -I -B -X utf8 scripts/check_codex_skills.py 和 pwsh -NoProfile -File scripts/check-regression.ps1 -Mode Quick。浏览器及任务命令见[使用说明](usage.md)。运行材料留在本机忽略目录。开发过程的检查点随提交变化转为历史记录。

本次没有改动业务应用代码、发布版本、数据库结构及日常实例。未跑整套 Backend、Integration、Full 或远程 CI。没有新增常驻任务。文件影响分析使用模块与路径规则，需人工复核动态调用、跨模块事件及共享表。未知项不会自动判断为无影响。
