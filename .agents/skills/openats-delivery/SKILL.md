---
name: openats-delivery
description: 核对 OpenATS 版本验收、提交、合并、推送或部署请求的范围与结果。
---

# OpenATS 交付核对

以下项目路径相对 Git 根目录。从[验证指南](../../../docs/ai-rules/verification.md)核实交付证据与未测范围。

对照 [交付约定](../../../CONTRIBUTING.md) 和用户原始授权，分别确认提交、合并、推送、发布及数据库操作的范围。仅请求合并时核实目标分支与分叉点，保留无关工作，合并后核对 HEAD 和工作树。

运行 git diff --check、git diff --cached --check 和 python -I -B -X utf8 scripts/release.py。核对最终差异、生成物、测试对应提交、跳过项和未跟踪文件。按变化原因分批，禁止提交口令、业务导出或测试制品。

交付包另核对 JAR、Web、清单及结构版本。更新 [项目状态](../../../docs/STATUS.md) 和对应验收记录，区分本地与远程执行。获准推送后核对远端提交号，不能把工作流文件存在记为 CI 通过。
