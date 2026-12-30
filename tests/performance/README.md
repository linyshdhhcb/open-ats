# OpenATS 接口压力测试

[接口清单](catalog/endpoints.csv)由授权矩阵生成。每行记录方法、完整路径、入口权限、对象范围、处理方法、用例和压测计划。当前登记数量以生成结果为准。18 项列入第一轮，其中 4 项已有可运行的计划。本地预览专用密码登录用于测试准备，不计入后端吞吐量。

| 计划 | 请求与角色 | 前置条件和操作 | 通过条件 |
| --- | --- | --- | --- |
| [官网职位列表](scenarios/careers-jobs.jmx) | 匿名 GET /careers/jobs，无请求参数 | 30、1,000 个公开职位；每种规模先预热，再以 1、8、24 个闭环用户持续读取 | HTTP 成功、业务码 0、返回对应数量的公开职位。记录 P95、请求/秒、响应字节和失败数 |
| [最后名额](scenarios/offer-last-seat.jmx) | 招聘员 POST /offer/issue，Bearer 员工会话 | 两份应聘均处于面试阶段，分别创建匹配免审规则的草稿，指向同岗唯一名额。两线程在同步点释放，分别发送 offerId、expectedVersion、contentVersion、ruleVersion、requestId。使用三个独立职位重复 | 每对恰好一次发放成功、一次预期条件冲突。数据库有唯一有效占用，成功方进入待答复，失败方保留草稿和面试状态。登录失败、其他业务拒绝及 HTTP 错误均不算预期冲突 |

## 专项复测

- `--repeat-jobs`：一次创建 1,000 个公开职位，预热 5 秒，依次以 1、8、1、8、1、8 个用户测量。每档保留 P95、吞吐、样本量和该档结束时公开快照表的最近自动统计分析时间。
- `--candidate-reads`：8 个独立候选人，每人有 1 份正式申请，每个 JMeter 线程依次访问本人列表和进度。准备阶段在临时库生成核验挑战，使用账号登录、建草稿和提交接口获得真实会话，不外发邮件。每次响应检查实际应聘归属，开始前用每个账号分别尝试打开另一账号的申请，要求服务端拒绝。
- 两个参数分别运行，添加在原命令末尾。两项专项均无需员工验证码。[专项报告与图表](reports/b33f0a6-followup/README.md)

## 运行

**首份实测基线**：[HTML 报告](reports/b33f0a6-baseline/report.html) · [性能图](reports/b33f0a6-baseline/baseline.png) · [六档数据](reports/b33f0a6-baseline/summary.json) · [运行环境](reports/b33f0a6-baseline/environment.json)。三组独立名额争抢均为一次成功、一次预期冲突。官网六档合计 40,638 个正式请求，无业务或 HTTP 错误。24 并发下，从 30 个公开职位增加到 1,000 个后，平均响应从 15,385 增到 498,781 字节，P95 从 28 ms 增到 94 ms。千职位单用户档 P95 为 224 ms，高于随后八用户档的 29 ms；本轮按顺序各测一次，未控制查询计划、JIT、缓存和机器负载的变化，因此暂不判断原因或设定容量门槛。

[18 项场景设计及当前状态](catalog/first-wave.md)列出每项的发起人、前置数据和预期业务结果。

1. 按[预览部署说明](../../docs/guides/preview-deployment.md)准备 PostgreSQL 16、Redis、Java 21、Python 环境及已构建的后端 JAR、前端 dist。安装 Chrome 和 Apache JMeter 5.6.3；在当前 Python 环境执行 `python -m pip install -r tests/performance/requirements.txt`。
2. 在仓库根目录运行以下命令。启动器新建虚构数据库、Redis、应用及随机端口；不接收外部目标或数据库地址。浏览器走正常员工登录，按提示输入本轮临时验证码图片中的数字。
3. 运行完毕查看终端打印目录下的 `report.html` 和 `baseline.png`。测试环境自动清理，原始 JTL（CSV）、JMeter 日志、环境信息和汇总保存在 Git 忽略的 `.runtime/performance/`。会话通过子进程环境传递，不写入 JMX 或 CSV。

~~~powershell
python tests/performance/catalog/export.py
python tests/performance/run.py --jmeter-home C:/tools/apache-jmeter-5.6.3
~~~

复画已完成的报告或对比另一次跑数（实线为当前，虚线为上次）：

~~~powershell
python tests/performance/reports/render.py <本次结果目录> --compare <上次结果目录>
~~~

读场景默认每个档位 15 秒，可通过 `--seconds` 调整。P95 为样本耗时的最近秩分位数；吞吐量按第一个请求开始到最后一个请求结束计时。JMeter 直接访问同机后端，不含前端代理、TLS 或公网延迟。跑两份报告时请保持数据规模、并发、时长、机器、构建和依赖一致。同机短测用于建立基线，不能直接推算企业容量。竞态实验验证数据一致性，不将两次发放请求换算为吞吐量目标。
