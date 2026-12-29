<p align="center"><img src="web/public/brand/openats.svg" width="72" alt="OpenATS"></p>

# OpenATS

[简体中文](README.md) · 繁體中文 · [English](README.en.md)

OpenATS 是面向單一企業的開源招募管理系統。候選人透過企業招募官網投遞，招募團隊在同一份應聘記錄上完成篩選、面試、Offer 答覆和到崗確認。企業可以自行部署、維護品牌和擴充招募流程。

**當前版本為 v0.3 本地預覽候選版。** [檢視功能完成度](docs/STATUS.md) · [版本驗收與已知限制](docs/versions/v0.3/delivery.md)

## 招募流程

| 環節 | 可以做什麼 |
| --- | --- |
| 釋出與投遞 | 配置官網品牌、釋出職位、接收官網申請和員工推薦 |
| 篩選與面試 | 匿名篩選履歷、推進招募階段、預約或改期、記錄面試評價 |
| Offer 與到崗 | 起草和發放 Offer、記錄線上或線下答覆、釋放名額、確認到崗 |
| 招募作業 | 管理人才庫、按角色分工、追蹤招募統計與操作記錄 |

外部招募渠道及對應統計暫緩，單級審批尚未啟用。

**介面語言**：簡體中文、繁體中文、English。可從招募網站或員工登入頁切換語言，也可在登入後透過後台設定切換。職缺說明與應徵者填寫的資料保留原文。

## 在本機試用

1. 準備 Git、JDK 21、Maven 3.9、Node.js 22、Python 3.12、PostgreSQL 16 和 Redis。
2. 按[預覽啟動指南](docs/guides/preview-deployment.md)建置並啟動。使用 `--demo-data` 可載入三個職位、四位候選人和一場待評價面試。預覽使用臨時資料庫，退出後清理。
3. 開啟終端給出的地址進入員工後臺，同一地址的 `/careers.html` 是招募官網。候選人郵箱核驗見[演示資料與測試收件箱](docs/guides/preview-demo.md)。

## 開發與貢獻

[持久化本地開發](docs/guides/local-development.md) · [產品藍圖](docs/product/definition.md) · [架構與依賴](docs/architecture/foundation-normalization.md) · [文件導航](docs/README.md) · [貢獻指南](CONTRIBUTING.md)

## 許可

OpenATS 使用 [MIT 許可證](LICENSE)，基於 SmartAdmin 開發。再分發時請保留[上游版權宣告](THIRD-PARTY-NOTICES.txt)。
