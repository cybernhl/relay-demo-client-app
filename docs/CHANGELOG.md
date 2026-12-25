## 2026-12-25 Android 全流程

- net/MqttLite.kt（MQTT TLS QoS0）、net/MatchFlow.kt（等待媒合/配對碼領取→ack→hello→怪異 demo→回報）、MainActivity 角色/身分/配對碼 UI、INTERNET 權限；盲寫，Actions KVM 驗證

# Changelog

## v0.1.0-poc (2026-12-25)
- 2026-12-25：Android demo UI（android/，Kotlin/Compose）：session 狀態、一鍵怪異 request/response 測試 55 筆、Kotlin Flow 即時進度、雙層加密 mock 鏈路；GitHub Actions KVM 模擬器 workflow（API 34 google_apis x86_64）截圖/logcat artifact

## v0.1.0-poc (2026-12-24)

- 2026-12-24：Git 工作規則 docs/git-workflow.md（動手前 fetch/pull --rebase 同步、不開分支、禁止 force push）

- 2026-12-24：連結 PRODUCTION-PLAN 主副本（relay-market-api docs/PRODUCTION-PLAN.md），不複製內容
- 初始示意 app：呼叫端、dry-run println、smoke test、CI。
