# 任务恢复、影响分析与验收

从仓库根使用 Python 3.12。先对照[功能地图](../../feature-map/README.md)与[防复发记录](../../engineering-lessons/README.md)。按路径分析时采用保守匹配，变动涉及多个功能时取并集。按接口查询使用矩阵中的完整路径模板。未知路径必须人工补查，尤其是共享组件、表、消息与间接调用。输出的测试类是回归候选，具体断言见 --area 的授权回归用例。

~~~powershell
python -I -B -X utf8 scripts/agent_workflow.py bugfix --path web/src/views/interview/interview-list.vue
python -I -B -X utf8 scripts/feature_map.py --route /application/advance
python -I -B -X utf8 scripts/feature_map.py --area board
python -I -B -X utf8 scripts/test_quality_loop.py
~~~

## 检查点

短任务直接使用原有回归。长任务按一个明确验收范围建立一个编号。使用大写字母、数字及连字符，首字符为字母。目标和备注只记流程、结果及下一步，禁止填写凭据、个人资料或可执行指令。任务保存在本机 .runtime/tasks 下，必须使用支持硬链接的本地文件系统。不会自动跨机器同步。

~~~powershell
$tool = 'scripts/agent_tasks.py'
python -I -B -X utf8 $tool create V07-T01 --mode Quick --note '验证当前工程工具'
python -I -B -X utf8 $tool start V07-T01 --seq 1 --note '定位调用点'
python -I -B -X utf8 $tool checkpoint V07-T01 --seq 2 --note '反例已补，下一步复测'
python -I -B -X utf8 $tool resume V07-T01
python -I -B -X utf8 $tool verify V07-T01 --seq 3 --note '复测当前工具'
~~~

使用 resume 返回的 seq，示例编号仅适用于第一次顺利执行。验证产生启动和结果两条记录。验证通过后进入 review，审查者核对业务目标、反例及测试覆盖。需要返工时使用 reject。审核意见写入 note。自审是默认值，independent 仅用于有另一位审查者的真实复核，标签本身没有身份认证能力。

~~~powershell
python -I -B -X utf8 $tool approve V07-T01 --seq 5 --review self --note '已核对 Quick 各组与定向反例'
python -I -B -X utf8 $tool complete V07-T01 --seq 6 --note '已完成本项验证，尚未发布'
~~~

计划、开发、自动验证、审查及完成分别留痕。未核准不能完成。验证失败、verifying 中断或源码及证据变化后，先检查旧进程是否仍在运行，再用 rework 加当前 --seq 和 --note 返回开发。拒绝或返工后重新执行 verify。并发写入同一序号只有一个进程能发布记录。手工损坏或缺失记录应先恢复备份，不要覆盖原记录。已完成任务对应当时的快照，后续切换提交会提示 STALE，旧证据只供历史查阅。

## 浏览器证据

模式可选 Quick、Backend、Integration、Full 和 Browser。前四个运行[已有门禁](../../ai-rules/verification.md)，Browser 专门验证合成响应双入口。各范围互不替代。执行前按当前代码构建 web/dist，核实构建来源。视频需要本机 Playwright 的 FFmpeg。只使用已验证的项目构建。

~~~powershell
python -I -B -X utf8 scripts/agent_tasks.py create V07-UI --mode Browser --note '员工表单权限与候选人投递、录用回合'
python -I -B -X utf8 scripts/agent_tasks.py start V07-UI --seq 1 --note '已核对前端构建'
python -I -B -X utf8 scripts/agent_tasks.py verify V07-UI --seq 2 --note '六场景' --dist web/dist --video
~~~

任务目录下以 run 字段定位对应目录。result.json 保存代码标识、模式、构建内容摘要及各文件摘要。缺菜单、缺分工、完整权限、两种宽度的申请表和录用答复各有一张操作结束截图，开启视频后各有一段录像。失败或中断时遗留片段不能作为通过证明。真实 HTTP 使用 tests/v06/candidate_http.py 及核验过的制品，另查数据库和本地邮件记录。

本地摘要检测意外变化，不能防止持有本机写权限的人同时改写记录，也无法从压缩包版本号推导来源提交。检查点只在命令执行时落盘。关机不会继续运行，恢复时不自动重放旧操作。确认无需复核后，按本机保留要求清理专属任务目录，勿上传原始录屏。
