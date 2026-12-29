# relay-demo-client-app

![CI](https://github.com/cybernhl/relay-demo-client-app/actions/workflows/ci.yml/badge.svg)
Version: v0.4.0-poc

Demo client application built on the client SDK — example caller
that sends requests through a matched session.

示意 client 應用：只用 client SDK 公開介面，送請求並印出
加工後回應，含 dry-run 模式。

## 用途
證明整合者只需呼叫 SDK 的請求介面。Session 建立、媒合與
傳輸都在 SDK 內部處理，應用層無感。

## 結構（對照 core / shared / app 分層）

本 repo 是 **app 層（示意應用）**：只用 client SDK 公開介面，不碰 core 內部。

```
relay-demo-client-app/
├── app/
│   ├── main.py         Python 示意呼叫端（送請求、印加工後回應、dry-run）
│   ├── demo_ui.py      明碼送出 demo web UI（逐步顯示）
│   ├── flow.py         key-envelope 流程編排
│   └── envelope.py     demo 密文 envelope 解包
├── android/            Kotlin/Compose demo UI（session 狀態、怪異測試、
│                       init 等待媒合、自動 ack/交握/回報；Actions KVM 驗證）
├── config.example.json 設定範例（真值與密鑰不入 repo）
├── run.sh              啟動腳本（--dry-run 不真送）
├── docs/               使用說明、Android demo、變更歷史
└── tests/              smoke test
```

| 模組 | 職責 |
|---|---|
| `app/main.py` | 最小整合範例：呼叫 SDK 請求介面 |
| `app/demo_ui.py` / `flow.py` | 明碼→加密→POST 密文→解密顯示的 demo 流程（client 不持有 key） |
| `android/` | 手機 demo：角色/身分選擇、媒合等待、怪異 request/response 測試 |
| `run.sh` | 一鍵啟動；正式送出需 client SDK 在 PYTHONPATH |

## 快速開始：明碼送出 demo UI（Sit 流程）
先啟 server demo 並在其 UI 設定 key（relay-demo-server-app
`./run.sh --ui`，8791），再：
```bash
./run.sh --ui             # http://127.0.0.1:8792/（--host/--port 可改）
```
本頁填明碼 request、server demo URL、post URL（預設 server demo 內建
mock API server；Sit 實測時改成內部可用網址，該 API 需支援
`app/envelope.py` envelope 格式並持有同一把 key），按送出後自動：
明碼→server 用 key 加密→密文回本頁→自動 POST 密文到 post URL→
API server 回加密 respond→拋給 server 解密→本頁顯示明碼 respond。
每步驟在頁面逐卡顯示；任一步失敗停在該步顯示錯誤（不吞錯）。
本頁不持有 key。`?autorun=1` 可載入即自動送出（截圖/演示用）。

鏈路標示：與 server demo 之間是 demo 內建本機 HTTP 鏈路；真 client SDK
facade（`relay_sdk_client.sdk.RelayClientSdk`，PYTHONPATH 指向
relay-sdk-client checkout）會在頁面顯示偵測狀態，但媒合 session 需
marketplace config，本頁不啟動。Android 版同步同一流程（見下）。

## 其他
```bash
./run.sh --dry-run        # println 模擬，不真送
python3 tests/test_smoke.py && python3 tests/test_demo_flow.py
# 正式送出（真 SDK）：將 relay-sdk-client checkout 加入 PYTHONPATH，
# 依 config.example.json 填設定後：
PYTHONPATH=../relay-sdk-client ./run.sh --url https://api.example.com/v1/ping
```
Dry-run 也可用環境變數 `RELAY_DRY_RUN=1` 開啟。

## Android demo UI
`android/`：Kotlin/Compose demo，session 狀態 + 一鍵怪異
request/response 測試（Flow 即時進度、雙層加密 mock 鏈路）。
GitHub Actions KVM 模擬器自動跑並回傳截圖 artifact，
見 [docs/android-demo.md](docs/android-demo.md)。

## 快速開始：CMP+KMP app（Android + Desktop JVM）
core / shared / app 分層（對齊 chat 專案）：`core/` KMP 邏輯、`shared/` CMP 共用 UI、`app/desktop/` Desktop 入口、`app/androidApp/` Android 入口。Desktop `./gradlew :desktop:run`；Android APK 下載 Actions `cmp` workflow 的 `android-apk` artifact（或 `:androidApp:assembleDebug`）。詳見 [docs/cmp.md](docs/cmp.md)。

## 文件索引

- [docs/README.md](docs/README.md)：文件總索引
- [docs/usage.md](docs/usage.md)：使用說明
- [docs/android-demo.md](docs/android-demo.md)：Android demo UI 與模擬器驗證
- [docs/CHANGELOG.md](docs/CHANGELOG.md)：變更歷史

> PoC 轉正式規劃：[PRODUCTION-PLAN（relay-market-api 主副本）](https://github.com/cybernhl/relay-market-api/blob/main/docs/PRODUCTION-PLAN.md)，本 repo 不複製內容。

> Git 規則：動手前先 fetch / pull --rebase 同步、不開分支、不 force push，見 [docs/git-workflow.md](docs/git-workflow.md)。

> 授權：`LICENSE` 目前為 proprietary 佔位（All rights reserved），正式授權方式待 owner 決定；public 前須先定版，勿逕行套用開源授權。

## History / 變更歷史
- 2026-12-24 v0.1.0-poc：初始示意 app（呼叫端、dry-run、smoke test、CI）。
- 2026-12-24 v0.1.0-poc：README/docs 連結 PRODUCTION-PLAN 主副本（relay-market-api）。
| 2026-12-24 | v0.1.0-poc | Git 工作規則：fetch/pull 先行、不開分支（docs/git-workflow.md） |
| 2026-12-25 | v0.1.0-poc | Android demo UI：Compose + Flow 怪異測試 55 筆、Actions KVM 模擬器截圖 artifact |
| 2026-12-25 | v0.1.0-poc | Android 全流程：SDK 內建 init 等待媒合（角色/身分選擇）、收到通知自動 ack/交握/怪異 demo/回報結算，配對碼輔助領取；傳輸模組 + MatchFlow 模組化 |
- 2026-12-29 v0.1.0-poc：public 前整理：README 結構圖/職責表/文件索引、LICENSE 佔位提醒；secret 與 transport 洩漏掃描。
| 2026-12-29 | v0.2.0-poc | 明碼送出 demo web UI：明碼 request→server key 加密→自動 POST 密文到可設定 post URL（預設 mock）→加密 respond→server 解密→顯示明碼 respond，每步驟逐卡顯示；Android 同步 KeyFlow 區段（模擬器預設 10.0.2.2）；修 README 傳輸詞彙使 public-surface smoke test 回綠 |
| 2026-12-29 | v0.3.0-poc | CMP+KMP client demo：core（ClientFlow 五步）+ shared UI（明碼 request/post URL 可改/逐步顯示）+ app/desktop + app/androidApp，Actions cmp workflow 出 desktop-jar 與 android-apk（docs/cmp.md） |
| 2026-12-29 | v0.4.0-poc | 場景庫 chips（登入帳密→access_token、OTP、付款、怪異形狀等 14 種）、client_id 欄位、access_token 擷取顯示 |
| 2026-12-29 | v0.5.0-poc | 假裝服務場景 24 步（明碼 KV→加密→自動打 mock→解密擷取 token 串接，scripts/simulate_fake_service.py + scenarios/fake-service.json） |
