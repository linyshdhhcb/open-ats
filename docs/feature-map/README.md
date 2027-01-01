# 用户行为地图

每行代表一组办理路径。菜单编号对应 baseline.sql，横线表示独立入口。路径按最长完整前缀匹配。运行 python -I -B -X utf8 scripts/feature_map.py --area board 查看接口、权限、对象范围与独立用例，追加 --path 或 --route 可以合并影响范围。关联列为至少需要检查的一跳场景。权限最终按矩阵、企业核准、当前分工及对象范围判断。

| 领域 | 菜单 | 路径前缀 | 角色和操作 | 成功核对 | 拒绝及副作用 | 关联 |
|---|---|---|---|---|---|---|
| auth | 143 214 250 | login support/captcha support/protect support/loginLog | 员工登录后刷新和退出，管理员查看策略及锁定记录 | 有效身份与会话一致，退出后需重登 | 失效会话不可读取资料 | permission organization |
| organization | 46 219 | employee department position | 管理员建部门、添加员工再改派，员工更新本人头像 | 新部门成员和本人头像正确 | 非本人文件不能绑定，停用员工无法继续办理 | permission file auth |
| permission | 26 76 | role menu dataScope | 授权管理员选角色，配置菜单、成员和数据范围 | 重新读取角色后仅显示已授范围 | 拒绝自授和未知组件，原成员不变 | auth recruiting |
| audit | 81 | support/operateLog | 审计人员按员工筛选并查看操作记录 | 结果与操作人相符 | 无权限不返回记录 | auth |
| system | 109 110 206 | support/config support/dict support/heartBeat support/tableColumn | 运维人员修改参数或字典再刷新，核对心跳及列偏好 | 变更可读回，个人偏好隔离 | 不得通过通用参数修改官网品牌 | brand auth |
| file | 193 | support/file | 文件所有者上传后通过下载入口取回 | 原件一致，下载响应头正确 | 他人文件及旧地址不返回内容 | organization candidate |
| notification | 300 | message support/message | 收件人进入消息中心查看并标记已读 | 本人未读计数更新 | 不得改变其他员工消息 | workbench |
| workbench | - | workbench | 招聘员进入工作台筛选个人任务及日历 | 改派后接替人看到对应事项 | 原经办人失权后不得继续办理 | board interview |
| recruiting | 310 | recruiting | 公司管理员初始化企业、授予及撤销分工 | 可选动作受核准范围限制，撤销后入口更新 | 禁止拼接不同分工扩大权限 | opening board privacy |
| transfer | 310 | recruiting/transfer | 限时核准的经办人指定接收方，申请并签收企业包 | 批次与接收方一致并保留领取结果 | 授权过期不允许领取 | privacy recruiting |
| team | 310 320 340 | opening/team | 员工从工作台打开招聘协作，授权成员、评论、关注、派单及委托，R03 预览并交接 | 只见有效任期内的协作和提醒，汇总人员只见部门数字 | 原人失权、过期代理、旧任期和异岗访问拒绝 | recruiting opening board screen workbench |
| opening | 320 | opening | 招聘员创建职位、绑定流程、发布并调整名额 | 官网页面与有效发布一致，核对空缺及占用 | 保密岗不可见，冻结名额不可发放 | careers board offer |
| brand | 310 | application/brand portal/account/site | 公司管理员发布三语品牌，官网切换语言 | 展示当前品牌及缺译回落 | 无品牌授权不能发布 | careers recruiting |
| guest | - | portal/guest | 从职位详情免注册建稿、保存本人续填码、跨设备核验、退出、弃稿及核对回执 | 仅限当前稿，受理只发生一次 | 共用邮箱不共享答案、附件或应聘后权限 | careers forms candidate privacy |
| careers | - | careers portal | 候选人从官网选岗、验证邮件、保存草稿并投递 | 换版后重新确认，提交只生成一次应聘 | 不提交隐藏答案，退出后不能继续取本人资料 | candidate forms board privacy |
| candidate | 330 | application/resumes application/upload application/download application/preview application/register application/portal application/contact application/intakeQueue application/resolveIntake | 招聘员登记简历、查看原件并处理待受理申请 | 简历与应聘归属一致 | 无权查看时不泄露原件或联系方式 | board file privacy |
| talent | 330 | application/talent | 人才库经办人分类、分享、发出邀请并转投 | 转投有独立应聘记录 | 撤回分享后无法再下载 | candidate privacy |
| referral | 304 | application/referral | 员工提交内推，招聘员核验、处理与核对奖励 | 来源与处理结论对应 | 非本人或未授权员工不可查看详情 | candidate offer |
| forms | 340 | application/forms | 表单管理员保存并发布申请表或面评表 | 新发布引用当前版，已锁定场次保留原表 | 缺分工不写入，过期版本不覆盖 | careers interview |
| flow | 340 | application/flow application/migration | 管理员发布流程，负责人预览迁移、执行和回退 | 访问与回执匹配，迁移不计实际推进 | 改派或状态变化后拒绝旧预览 | board report |
| board | 340 | application | 招聘员从看板按阶段筛选、推进、暂停、恢复、退回或办理更正 | 旧访问结束，新访问和回执一致 | 错访问、撤权重放不新增访问 | flow screen interview offer |
| screen | 340 | application/screen | 经办人派发筛选，评分人提交后复核 | 复核结论决定可推进路径 | 未通过不得推进 | board |
| interview | 350 | interview portal/book portal/change portal/confirm | 招聘员约面并邀请，候选人确认，面试官登记出席和评分 | 场次绑定访问，评分与参与人对应 | 预约冲突不覆盖，私注只给本人 | board forms workbench |
| offer | 360 | offer portal/respond | 招聘员保存草稿、提交审批并发放，候选人答复 | 发放占用一个名额，重复答复不重复办理 | 审批回避，过期轮次不可答复 | opening joining |
| joining | 360 | offer/joining offer/handoff offer/confirmArrival portal/joining | 经办人交接入职计划、候选人确认后核实到岗 | 核对实际到岗与名额状态 | 未接受录用不能确认到岗 | offer report |
| privacy | 330 | privacy portal/consent | 指定经办人登记、分派和审核，按独立授权执行 | 请求状态及用途限制可核验 | 登记权不含清除或下载权 | candidate transfer |
| report | 314 | application/report | 有权人员筛选招聘统计、查看明细 | 核对实际推进、人数及日期范围 | 无明细权不得从汇总下钻 | flow board |
