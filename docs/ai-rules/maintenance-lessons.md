# OpenATS 修复回顾与编码注意事项

从本次要改的行为进入对应小节。接口权限的完整预期仍维护在[授权矩阵](../../server/src/test/resources/security/api-authorization.md)，历史告警、版本和性能数据可在[验收记录](../migration-result.md)查到。

## 改员工、角色或密码时，先区分操作人和目标

| 改动 | 编码约束 | 最有区分度的回归 |
| --- | --- | --- |
| 员工编辑与角色管理 | 普通资料更新省略 `roleIdList` 表示保留，显式传 `[]` 表示请求清空。角色差集在写锁内按操作者的委派范围校验。员工编辑、角色成员和角色菜单三个入口都要防止给自己增加权限。 | 让同一操作者先成功修改获准的目标，再尝试把角色加给自己或给自己持有的角色增加动作。拒绝后读回资料和关系，确认它们没有部分写入。[角色授予回归](../../server/src/test/java/org/openats/modules/permission/role/service/RoleGrantTest.java) |
| 本人改密与管理重置 | 本人改密核对当前身份和旧密码。管理重置核对重置动作、目标是否存在及其管理员标志。普通受权员工不能重置管理员，目标标志不明时拒绝。条件更新成功并提交后，撤销目标员工所有设备的旧会话。 | 用目标的两个旧会话和另一员工的会话验证影响范围。权限拒绝、并发更新落空或回滚时，核对凭据、撤销事件和临时密码返回值。[改密测试](../../server/src/test/java/org/openats/modules/organization/employee/service/EmployeePasswordChangeTest.java) · [撤销测试](../../server/src/test/java/org/openats/modules/auth/login/service/PasswordSessionRevocationTest.java) |
| 私有文件与头像 | 批量取链接先校验整批。云文件通过应用的鉴权路径读取，私有下载响应禁用缓存。头像专用接口只允许绑定和读取本人头像，管理员也遵守这条规则。本地存储同时检查目录和文件的符号链接。 | 混入一个无权文件时，验证存储层签发链接次数为零。允许批次验证顺序和重复项。另测换号后迟到的下载、预览释放及头像读取。[文件授权](../../server/src/test/java/org/openats/modules/file/service/FileAccessTest.java) · [下载响应](../../server/src/test/java/org/openats/modules/file/controller/PrivateFileControllerTest.java) · [本地存储](../../server/src/test/java/org/openats/modules/file/storage/LocalFileStorageTest.java) · [浏览器端文件行为](../../web/tests/private-images.test.mjs) |

改读接口时另外核对字段和调用方。员工分页同时服务于员工管理、选人与消息收件人。未获角色读取权限时，响应省略角色字段，选人仍应工作。在账号或所选对象发生切换后，旧请求及确认框回调只对原会话和原目标有效。各动作与字段约定见[访问控制](access.md)，页面上的查询与保存见[前端规则](web.md)。

改查询或开放文档端点时，另核对两个边界。

- 分页排序只接受当前查询声明的列，列表和总数使用同一授权范围。对同一员工测非法排序、超限页大小和跨页结果，避免为了优化列表而扩大可见范围。[后端查询规则](backend.md) · [分页测试](../../server/src/test/java/org/openats/common/util/PageQueryUtilsTest.java)
- Spring 过滤链、方法授权与 OpenAPI 声明要与同一份独立矩阵相符。公开文档同时核对环境、显式启用开关、路径和 HTTP 方法。新增第三方端点时也要核对实际映射。[矩阵回归](../../server/src/test/java/org/openats/infrastructure/security/ManagementAccessTest.java) · [文档端点测试](../../server/src/test/java/org/openats/infrastructure/web/ApiOperationCustomizerTest.java)

## 改登录页时，把验证码当作一次性状态

- 前端在全局守卫允许进入登录路由后并行预取验证码和二次验证开关，页面复用同一次导航的请求。测首次进入只请求一次、已登录跳转不请求、手动刷新、失败重试、过期和离开后迟到的响应。旧响应不得覆盖新图片，定时器随页面释放。[登录挑战测试](../../web/tests/login-challenges.test.mjs)
- 后端在 Redis 中原子比较并消费正确的验证码。错码在有效期内可重试，过期或已用的验证码失效。两个并发请求提交同一正确答案时，只能有一个通过。登录和改密相关日志仅记录排障需要的标识及结果，检查异常、异步和邮件分支是否带出口令、验证码或完整参数。[验证码并发测试](../../server/src/test/java/org/openats/modules/auth/captcha/service/CaptchaServiceTest.java) · [登录流程测试](../../server/src/test/java/org/openats/modules/auth/login/controller/LoginFlowTest.java)
- 验证码区域显示“网络连接错误”时，先在浏览器 Network 确认实际请求地址、发起时间、HTTP 状态和业务响应。对照本次前端构建的 `VITE_APP_API_URL`、代理和后端端口，再判断是请求没有发出、连接失败，还是业务拒绝。用隔离账号验证登录成功后刷新仍能读取资料，以及错误凭据无法建立会话。[HTTP 客户端](../../web/src/api/http-client.ts)

## 升级依赖时，分别核对锁文件、发布产物和数据格式

1. **确认装了什么。** 后端看 Maven 解析出的运行时依赖树和打包 JAR，前端看 npm 锁文件及运行时依赖树。按公告记下组件、解析版本、引入方、影响区间和本地公告库日期。联动升级 Vue、渲染器或国际化库时，同时核对框架配套版本、Node 引擎约束与构建配置。[后端 POM](../../server/pom.xml) · [前端清单](../../web/package.json) · [锁文件](../../web/package-lock.json)
2. **确认发出了什么、怎样被调用。** 对 Spring 数据绑定或 Java 反序列化类告警，顺着当前配置下的外部入口、第三方端点、参数绑定方式和传递调用核实。对浏览器包，用生产构建的模块图检查实际入口与分块。lodash 按方法引入。升级 SM4 实现时复核 Vite 的源码别名是否仍指向可按需打包的入口。分别记录“修复版本复扫已消除”“锁文件仍命中、目标产物未包含”“调用条件尚未证实”，并注明证据范围。[Vite 配置](../../web/vite.config.ts) · [历史逐项复核](../migration-result.md)
3. **替换 SM4 时保留既有数据格式。** 沿用输入序列化和空值处理。文本按 UTF-8 编码，采用 SM4-ECB 和 PKCS#7 填充加密。先将密文字节转成小写十六进制文本，再对这段文本做标准 Base64。用旧客户端固定样本核对新旧双向互读，包含中文、emoji、整块长度和畸形输入。再与 Java 实现双向验证，最后用同一个隔离后端测正确密码、错误密码和登录后刷新。[前端实现](../../web/src/utils/encryption-utils.ts) · [兼容样本](../../web/tests/encryption-utils.test.mjs) · [Java 实现](../../server/src/main/java/org/openats/infrastructure/security/encryption/service/SmApiEncryptService.java)
4. **对交付版本复扫。** 用相同本地公告库复扫修复前后对应的锁文件、运行时清单或打包产物，记录源码或产物标识、扫描范围及剩余命中。并行开发期间如果依赖或构建输入又有变化，重新核对受影响部分。运行时零命中的结论只适用于该产物、范围和公告库日期。

配置、日志或测试夹具发生变化时，另做本地密钥泄露检查，覆盖新文件与待提交差异。使用虚构样本，记录脱敏后的文件位置和处理结果。依赖公告和密钥泄露分别记录检查范围及未测项。

## 改首屏与菜单时，用同一条用户路径复测

| 场景 | 复测方式 |
| --- | --- |
| 登录页冷启动 | 旧版和新版使用相同生产构建模式、隔离后端、浏览器版本、视口、CPU 和网络条件。每轮按同一方式清缓存，交错测多轮。分别报告每个浏览器的轮数、LCP 中位数和波动范围、验证码请求起点、首屏压缩 JS 字节数、最长主线程任务。少量单次 LCP 差值不足以判断回退。[历史对照](../migration-result.md#登录页冷加载验收2026-12-27) |
| 首页与菜单切换 | 用同一员工、权限、菜单和数据，重放登录后首页、首次进入菜单、再次切换、深链刷新，分别记录从操作开始到页面内容可用的耗时。冷、热样本分别记录。Network 查新增请求和分块，Performance 查长任务及强制布局，同时核对菜单文字、图标、表单和权限按钮能正常使用。[组件注册回归](../../web/tests/ant-components.test.mjs) |
| 新增组件或图标 | 登录页只加载立即使用的组件，工作区组件在受保护页面渲染前注册。常用图标沿用现有图标族，完整图集延迟到需要时加载。改注册或分块后检查生产入口实际下载的 JS，确认优化没有把整套组件或图集拉回首屏。[组件注册](../../web/src/plugins/ant-components-plugin.ts) · [图标注册](../../web/src/plugins/ant-icon-common-plugin.ts) |

交付时用[验证清单](verification.md)选择命令。记录测试对应的提交或快照、允许与拒绝结果、失败与跳过原因。浏览器模拟、隔离后端联调、离线扫描和性能测量各自回答不同问题，分别写明实际执行了哪一项。
