<p align="center"><img src="web/public/brand/openats.svg" width="72" alt="OpenATS"></p>

# OpenATS

[简体中文](README.md) · 繁體中文 · [English](README.en.md)

OpenATS 是供單一企業自行部署的招募管理系統。應徵者可透過徵才網站投遞履歷，人資也能手動登錄應徵資料或受理員工推薦。招募人員、用人主管、面試官和簽核人員可共同處理同一筆應徵紀錄。

**目前原始碼為 0.6.1 開發版，資料庫結構為 056。** 本次工程調整尚未合併至 main 或對外發佈，日常 5308 環境尚未切換。請僅使用隔離環境和虛構資料。[工程計畫](docs/versions/v0.6.1/tasks.md) · [驗收與限制](docs/versions/v0.6.1/acceptance.md) · [專案現況](docs/STATUS.md)

已發佈的開源預覽版仍為 `v0.3.0-preview.1`。[該版驗收紀錄](docs/versions/v0.3/acceptance.md)只適用於當時的版本。目前原始碼已停止支援舊版用戶端、舊版伺服器，以及從早期資料庫結構就地升級或降級。

## 選擇執行方式

| 目的 | 操作 |
|---|---|
| 暫時體驗 | 依[預覽啟動指南](docs/guides/preview-deployment.md)建置，使用 `--demo-data` 載入三個職缺、四筆應徵和一場待評分面試。結束時清除本次資料 |
| 示範新版功能 | 在 `--demo-data` 後加 `--governance-demo`，依[示範步驟](docs/guides/preview-demo.md)檢查三語品牌、表單修訂、進行中應徵流程轉移和隱私申請審核。加 `--single-approval` 可另設獨立錄用簽核人 |
| 保留本機開發資料 | 依[本機開發指南](docs/guides/local-development.md)設定專用資料庫、快取、管理員及招募分工 |
| 隔離安裝與還原 | 新安裝請參閱[離線手冊](docs/versions/v0.6.1/offline.md)。現有 056 請先[核對資料庫及同版選單](docs/versions/v0.6.1/database.md)，不要重新匯入基線 |

## 招募流程

企業可刊登職缺、按應徵紀錄保留履歷原件與補件、安排匿名初篩及多輪面試、收集評分。錄用規則須明確指定免簽核或單層簽核。應徵者可線上答覆，人資也可登錄線下答覆、核實交接與報到。外部求職平台的自動刊登、應徵資料匯入及通路統計仍暫緩。

介面支援簡體中文、繁體中文和 English，可從徵才網站、員工登入頁或登入後的設定切換。企業文案與應徵者填寫的資料保留原文。

## 本機快速啟動

1. 準備 PowerShell 7、Git、JDK 21、Maven 3.9、Node.js 24、Python 3.12、PostgreSQL 16 及 Redis，依[建置步驟](docs/guides/preview-deployment.md#从源码启动预览)準備相依套件。
2. 體驗時執行臨時啟動器。若要保留開發資料，依[連線說明](docs/guides/local-development.md#连接开发实例)設定 `OPENATS_DB_USER` 和 `OPENATS_DB_PASSWORD`。
3. 開啟終端顯示的員工端網址，同一主機的 `/careers.html` 是徵才網站。信箱驗證請使用本機測試收件匣。

在已備妥相依套件的原始碼根目錄執行 `pwsh -File scripts/check-regression.ps1 -Mode Quick` 檢查改動，交付前使用 `-Mode Full`。兩種模式預設離線。[驗證說明](docs/guides/local-development.md#分层验证)

## 開發與貢獻

[產品定義](docs/product/definition.md) · [架構與相依套件](docs/architecture/foundation-normalization.md) · [文件導覽](docs/README.md) · [貢獻指南](CONTRIBUTING.md)

## 授權

OpenATS 採用 [MIT 授權條款](LICENSE)，以 SmartAdmin 為基礎開發。再散布時請保留[上游版權聲明](THIRD-PARTY-NOTICES.txt)。
