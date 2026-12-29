## 2026-12-29 public 前整理

## v0.5.0-poc (2026-12-29)
- 假裝服務場景：`app/fake_scenarios.py` 24 步序列（config→錯密碼→登入拿
  token→header 帶 token 查 /me→探索配對訊息送禮→儲值訂單付款→抽卡簽到→
  refresh→登出，含負面步驟），`scenarios/fake-service.json` 匯出，
  `scripts/simulate_fake_service.py` 全流程模擬 runner（實跑 24/24）。
- `app/flow.py` run_flow 加 client_id 參數（多組 keys 時帶給 server）。
  文件 docs/fake-service-scenarios.md；tests/test_fake_scenarios.py 入 CI。

- README 補結構圖（core/shared/app 分層對照）、模組職責表、快速開始、文件索引；LICENSE proprietary 佔位提醒（授權待 owner 決定）
- secret 掃描（工作樹 + git history）：無真實密碼/token/私鑰，命中皆範例/測試佔位值
- transport 洩漏檢查：公開面（README/plugin/demo）維持中性用語；技術文件與程式碼內部實作細節屬內部文件，public 前由 owner 決定揭露範圍

## 2026-12-25 Android 全流程

- net/MqttLite.kt（MQTT TLS QoS0）、net/MatchFlow.kt（等待媒合/配對碼領取→ack→hello→怪異 demo→回報）、MainActivity 角色/身分/配對碼 UI、INTERNET 權限；盲寫，Actions KVM 驗證

# Changelog

## 2026-12-29 流程標示更正
- 流程標示更正：解密拿 token 是 server-sdk 解密（demo-server Debug 可看解密內容），解密結果給 client-sdk，demo-client 看到解密 body 內的 access_token。

## v0.4.0-poc (2026-12-29)
- 場景庫 chips（登入帳密→access_token、OTP、付款、怪異形狀等 14 種）、client_id 欄位、access_token 擷取顯示。

## v0.3.0-poc (2026-12-29)
- CMP+KMP client demo：core（ClientFlow 五步）+ shared UI（明碼 request/post URL 可改/逐步顯示）+ app/desktop + app/androidApp，Actions cmp workflow 出 desktop-jar 與 android-apk。

## v0.2.0-poc (2026-12-29)
- 明碼送出 demo web UI（`./run.sh --ui`，預設 127.0.0.1:8792）：明碼
  request 欄位、server demo URL、可設定 post URL（預設 server demo
  mock API server，實測改內部網址）；送出後自動完成
  加密→打出密文→加密 respond→server 解密→顯示明碼 respond，
  每步驟逐卡顯示、失敗停步顯示錯誤；真 SDK facade（PYTHONPATH）
  偵測狀態標示（demo 內建鏈路與真 SDK session 分開標明）。
- `app/flow.py`（可注入 transport 的流程邏輯）+ `app/envelope.py`
  （與 server demo 共用格式；client 不持 key，僅驗 envelope 形狀）。
- Android 同步：KeyFlow 區段（明碼/server URL/post URL 欄位 + 送出，
  步驟逐行顯示；模擬器預設 10.0.2.2；cleartext 允許本機 demo 鏈路）。
  Gradle 只走 Actions；server demo 無 Android 版（web UI only）。
- tests/test_demo_flow.py（全流程步驟、未設 key 停步、非 envelope
  回應停步）；CI 一併跑。修 README History 傳輸詞彙，public-surface
  smoke test 回綠（2026-12-25 起既有紅燈）。

## v0.1.0-poc (2026-12-25)
- 2026-12-25：Android demo UI（android/，Kotlin/Compose）：session 狀態、一鍵怪異 request/response 測試 55 筆、Kotlin Flow 即時進度、雙層加密 mock 鏈路；GitHub Actions KVM 模擬器 workflow（API 34 google_apis x86_64）截圖/logcat artifact

## v0.1.0-poc (2026-12-24)

- 2026-12-24：Git 工作規則 docs/git-workflow.md（動手前 fetch/pull --rebase 同步、不開分支、禁止 force push）

- 2026-12-24：連結 PRODUCTION-PLAN 主副本（relay-market-api docs/PRODUCTION-PLAN.md），不複製內容
- 初始示意 app：呼叫端、dry-run println、smoke test、CI。
