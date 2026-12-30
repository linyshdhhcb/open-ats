---
name: openats-database
description: 处理 OpenATS 结构设计、同版校准、模拟数据及备份恢复验证。
---

# OpenATS 数据库验证

以下项目路径相对 Git 根目录。涉及 SQL 和事务先核对[后端约定](../../../docs/ai-rules/backend.md)，涉及数据范围再读[访问控制](../../../docs/ai-rules/access.md)。

先区分空库、当前结构已有库、隔离恢复目标和日常实例。读 [数据库说明](../../../database/README.md) 和 [维护手册](../../../docs/versions/v0.6.1/database.md)。核对 release.json 的 schema 与适用版本。只读评审限于文件和既有证据。

空库才使用 baseline.sql。已有库按手册核实备份、停写、准入与角色，先预览差异。结构、业务规则、生产及破坏性变更遵守已授范围，未授权时只做隔离验证。禁止为通过检查重写指纹或覆盖自定义菜单。

运行 python -B -X utf8 database/verify_postgres.py 和 python -I -B -X utf8 -m unittest discover -s tests/v06。核对错误结构、缺权限、重复执行、并发及失败回滚。恢复须核实来源、原件、截止事实和隔离状态。记录目标类型和结果，省略连接凭据。
