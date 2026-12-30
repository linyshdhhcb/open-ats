---
name: openats-verification
description: 为 OpenATS 改动选择回归套件，核对测试报告、跳过项及实际制品。
---

# OpenATS 回归验证

以下项目路径相对 Git 根目录。

按 [验证指南](../../../docs/ai-rules/verification.md) 从仓库根运行 pwsh -NoProfile -File scripts/check-regression.ps1 -Mode Quick。按风险选择 Backend、Integration 或 Full，单点迭代可以先跑定向测试。完整版本覆盖前后端和真实入口。

先记录 git rev-parse HEAD 及工作树差异。保留本次输出的临时目录、退出码和 summary.json。检查 tests.tap、Surefire 的失败及跳过、入口个数与矩阵引用方法。退出码 1 是失败，2 是证据不完整，缺报告或未运行都不能记通过。

用分流脚本的 --summary 和 --exit-code 核对对应模式。修复后重跑相同用例和受影响范围。补测分别列平台、提交、数量与未测部分，避免累计重复用例。

长任务按[验证与交接](../../../docs/versions/v0.6.3/usage.md)使用 verify 启动所选模式。核对 [行为地图](../../../docs/feature-map/README.md) 的成功、拒绝及关联场景，确认汇总范围。
