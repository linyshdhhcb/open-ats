# 北森招聘管理系统接口导航

打开[北森开放平台应用接口](https://open.italent.cn/#/open-document?menu=document-center)，在“新版接口”中展开“招聘管理系统”。如果直链未自动定位，可以按下表中的目录和标题进入。

以下为本地整理的导航。2026 年 12 月 27 日已在未登录状态下逐页查阅官方网页。站点依赖 JavaScript，阅读详情需联网。本目录未收录 API 规范文件或接口响应。

| 目录 | 官方文档 | 可参考的设计 |
| --- | --- | --- |
| 职位广告 | [创建广告](https://open.italent.cn/#/open-document?menu=document-center&id=5c9b048b-d39a-45cd-b691-643a734d5c45) | 职位审批决定能否发广告，广告本身还可以有独立审批。 |
| 职位广告 | [分渠道获取广告列表](https://open.italent.cn/#/open-document?menu=document-center&id=076a9ec4-8323-4d1c-9b03-1cde4a3106ae) | 按 channelId 和状态查询，支持按修改时间缩小同步范围。 |
| 职位广告 | [启用停用职位广告](https://open.italent.cn/#/open-document?menu=document-center&id=65572d10-3b5f-49ef-ad9c-8f4f37a85a14) | 按 jobAdId 单独启停一条发布记录。 |
| 申请 | [应聘者投递简历](https://open.italent.cn/#/open-document?menu=document-center&id=11b13e7d-7e0b-45e1-b8ff-ae0b110777e5) | 提交导入后先取得 syncId，后续还需确认处理结果。 |
| 申请 | [根据同步 ID 获取应聘者投递简历结果](https://open.italent.cn/#/open-document?menu=document-center&id=28d21825-a081-4e55-b17a-e3496cfed26a) | 先检查 ImportStatus，导入成功后再读取申请 ID。 |
| 申请 | [获取应聘者申请对象信息](https://open.italent.cn/#/open-document?menu=document-center&id=bf16d919-8228-4d3a-b40b-08db62f72c14) | 按应聘者批量查询申请，可指定职位和返回字段。 |

## 对照 OpenATS 产品定义 V2.2

- F04 与 F07 已区分职位和发布信息。可增加一条验收用例，同一职位发布到两个渠道后，停用其中一个，另一个仍可投递，职位总名额保持不变。
- F13、F15 与 F35 可分别跟踪导入任务、候选人与应聘记录。验收时模拟重复查询和导入失败，确认只有成功生成的正式应聘进入招聘漏斗，重复查询不增加应聘数。
- 北森投递接口描述了手机号或邮箱相同就查重更新的行为。OpenATS 应保留现有疑似重复复核与拆分能力，尤其是在联系方式共用或重新分配时。
