---
name: openats-browser-test
description: 验证 OpenATS 员工端、候选人官网、三语布局及真实业务流转。
---

# OpenATS 浏览器验收

以下项目路径相对 Git 根目录。按[前端约定](../../../docs/ai-rules/web.md)核对界面行为，按[访问控制](../../../docs/ai-rules/access.md)设计拒绝场景。

先读 [演示说明](../../../docs/guides/preview-demo.md)。默认用 Integration 的独立资源。正式构建后可运行 python -I -B -X utf8 web/tests/browser-entrypoints.py web/dist --channel chrome，检查两端路由、动态控件和缺菜单、缺分工。

选择一条实际变动路径。员工端按角色从菜单进入，创建业务对象、确认操作、刷新再读，改派后换人复查。招聘链用 OfflineRecruitmentIT 对照免审和单人审批。候选人端用 tests/v06/candidate_http.py 加已核验制品目录，检查本机邮件、草稿换版、投递、退出及独立 SQL。

区分模拟 HTTP、MVC 桥接和真实 HTTP。关键页面核对桌面、手机及三语；图标改动核对明暗背景。记录第一个失败步骤、脱敏现象及数据影响，保留原断言复跑。不得向真实人员发信。

需要可复核的截图或录屏时按[浏览器取证步骤](../../../docs/versions/v0.6.3/usage.md)运行 Browser 任务。只允许本地虚构样本，浏览器证据与真实 HTTP 验证分别报告。
