<p align="center"><img src="web/public/brand/openats.svg" width="72" alt="OpenATS"></p>

# OpenATS

[简体中文](README.md) · 繁體中文 · [English](README.en.md)

**v0.3 開源預覽版** · [功能現況](docs/STATUS.md) · [驗收紀錄](docs/versions/v0.3/acceptance.md)

OpenATS 是供單一企業自行部署的招募管理系統，適合主要透過**企業徵才網站、人資手動登錄及員工推薦**收取履歷的中小企業。招募人員、用人主管與面試官可共同處理同一筆應徵紀錄。

## 試用前先看兩項限制

- **外部求職平台串接暫緩。** 目前無法自動同步職缺、接收平台上的應徵資料或統計各平台的招募成效。人資可手動登錄來自外部平台的應徵資料。
- **錄用通知的單層簽核尚未實作。** 符合免簽核規則的錄用通知可以直接發出。若企業規定每份錄用通知都必須先由主管在系統內核准，目前版本尚無法滿足這項要求。

## 已驗證的招募流程

在本機瀏覽器驗收中，應徵者從徵才網站投遞 PDF 履歷並補件，招募團隊完成篩選、面試並發出錄用通知，應徵者在線上接受，最後由人資確認報到。全程沿用同一筆應徵紀錄。[查看驗收紀錄](docs/versions/v0.3/acceptance.md)

| 階段 | 應徵者與招募團隊可以做什麼 |
| --- | --- |
| 刊登與應徵 | 企業設定徵才網站品牌並刊登職缺；應徵者投遞履歷、查詢進度並補交文字資料或 PDF |
| 篩選與面試 | 招募人員指派匿名評估、複核並推進流程；應徵者預約或更改面試時段，面試官提交評語 |
| 錄用與報到 | 招募人員擬定並發出錄用通知；應徵者可在線上接受或婉拒，人資也可登錄線下答覆並確認實際報到日 |
| 招募管理 | 管理人才庫與員工推薦，依角色限制資料存取，查看招募統計與操作紀錄 |

**介面語言**：簡體中文、繁體中文、English。可從招募網站或員工登入頁切換語言，也可在登入後透過後台設定切換。職缺說明與應徵者填寫的資料保留原文。

## 在本機試用

1. 準備 Git、JDK 21、Maven 3.9、Node.js 22、Python 3.12、PostgreSQL 16 和 Redis。
2. 按[預覽啟動指南](docs/guides/preview-deployment.md)建置並啟動。使用 `--demo-data` 可載入三個職位、四位候選人和一場待評價面試。預覽使用臨時資料庫，退出後清理。
3. 開啟終端給出的地址進入員工後臺，同一地址的 `/careers.html` 是招募官網。候選人郵箱核驗見[演示資料與測試收件箱](docs/guides/preview-demo.md)。

## 開發與貢獻

[持久化本地開發](docs/guides/local-development.md) · [產品藍圖](docs/product/definition.md) · [架構與依賴](docs/architecture/foundation-normalization.md) · [文件導航](docs/README.md) · [貢獻指南](CONTRIBUTING.md)

## 許可

OpenATS 使用 [MIT 許可證](LICENSE)，基於 SmartAdmin 開發。再分發時請保留[上游版權宣告](THIRD-PARTY-NOTICES.txt)。
