# relay-demo-client-app

![CI](https://github.com/cybernhl/relay-demo-client-app/actions/workflows/ci.yml/badge.svg)
Version: v0.1.0-poc

Demo client application built on the client SDK — example caller
that sends requests through a matched session.

示意 client 應用：只用 client SDK 公開介面，送請求並印出
加工後回應，含 dry-run 模式。

## 用途
證明整合者只需呼叫 SDK 的請求介面。Session 建立、媒合與
傳輸都在 SDK 內部處理，應用層無感。

## 快速開始
```bash
./run.sh --dry-run        # println 模擬，不真送
python3 tests/test_smoke.py
# 正式送出：將 relay-sdk-client checkout 加入 PYTHONPATH，
# 依 config.example.json 填設定後：
PYTHONPATH=../relay-sdk-client ./run.sh --url https://api.example.com/v1/ping
```
Dry-run 也可用環境變數 `RELAY_DRY_RUN=1` 開啟。

## Android demo UI
`android/`：Kotlin/Compose demo，session 狀態 + 一鍵怪異
request/response 測試（Flow 即時進度、雙層加密 mock 鏈路）。
GitHub Actions KVM 模擬器自動跑並回傳截圖 artifact，
見 [docs/android-demo.md](docs/android-demo.md)。

## 文件
見 [docs/](docs/)。

> PoC 轉正式規劃：[PRODUCTION-PLAN（relay-market-api 主副本）](https://github.com/cybernhl/relay-market-api/blob/main/docs/PRODUCTION-PLAN.md)，本 repo 不複製內容。

> Git 規則：動手前先 fetch / pull --rebase 同步、不開分支、不 force push，見 [docs/git-workflow.md](docs/git-workflow.md)。

## History / 變更歷史
- 2026-12-24 v0.1.0-poc：初始示意 app（呼叫端、dry-run、smoke test、CI）。
- 2026-12-24 v0.1.0-poc：README/docs 連結 PRODUCTION-PLAN 主副本（relay-market-api）。
| 2026-12-24 | v0.1.0-poc | Git 工作規則：fetch/pull 先行、不開分支（docs/git-workflow.md） |
| 2026-12-25 | v0.1.0-poc | Android demo UI：Compose + Flow 怪異測試 55 筆、Actions KVM 模擬器截圖 artifact |
| 2026-12-25 | v0.1.0-poc | Android 全流程：SDK 內建 init 等待媒合（角色/身分選擇）、收到通知自動 ack/交握/怪異 demo/回報結算，配對碼輔助領取；MqttLite TLS + MatchFlow 模組化 |
