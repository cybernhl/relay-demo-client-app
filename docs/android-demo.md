# Android demo UI（SDK 開發驗證）

`android/` 是自包含 Android app（Kotlin + Compose），給 SDK 開發驗證用
UI 呈現，不需 sibling checkout 即可在 CI 建置。

## 畫面
- Session 狀態（idle / matching / active / closed，mock）
- 一個按鍵「開始怪異 request/response 測試」
- Kotlin Flow 串聯每筆測試步驟，即時顯示進度、逐筆 PASS/FAIL 與總結

## 測試內容
怪異案例子集 55 筆（accept 42 / reject 13），取自 relay-sdk-core
390 筆向量各分類抽樣，含重複 header/query、Set-Cookie、framing
拒絕、binary/gzip/multipart body、怪異 status 等。

每筆完整鏈路：server KV 封裝加密 → client 拆解重組 → mock target
回加工加密 response → client KV 化再加密（第二層，client 看不到明文）
→ server 雙解加工 → KV 回 client 抽出已解密結果比對。
驗證規則鏡像 sdk-core（framing header 不可來自 KV、204/304 不帶
body、header 名稱/值嚴格檢查等）。

## GitHub Actions KVM 模擬器
`.github/workflows/android-demo.yml`：Gradle 只在 Actions 跑
（本機不跑），建 APK 後用 ReactiveCircus/android-emulator-runner
（API 34 google_apis x86_64、KVM）安裝啟動，intent extra
`autostart=true` 自動開始測試，截圖與 logcat 以 artifact 回傳
（android-demo-result），logcat 需含 `RELAY_DEMO_RESULT ... PASS`
workflow 才綠。

手動驗證：Actions 頁看 android-demo job，下載 artifact 看截圖；
或本機 Android Studio 開 `android/` 執行，按按鍵看 Flow 即時進度。

## 全流程（雙手機）

買方手機選 client/身分 demo-buyer-1、賣方選 server/seller-8f2，按「開始等待媒合」；電腦商城購買後自動 ack/交握/demo/回報。配對碼為輔助領取。手冊見 relay-market-api docs/gen1-full-flow-test.md。

## Key 加密流程區段（2026-12-29，同步 web UI）
畫面新增「Key 加密流程」：明碼 request、Server demo URL、Post URL
三欄位（模擬器預設 `http://10.0.2.2:8791` 與其 `/mock-api/echo`，
連 host 上跑的兩個 Python demo；真機改 LAN IP / 內部網址），按送出
後 `net/KeyFlow.kt` 依序顯示明碼→密文→打出→加密 respond→解密
respond，失敗顯示錯誤行。本機不持有 key。需先在 server demo web UI
設定 key。Actions 模擬器不 autostart 此流程（無 server demo 在
runner 上），僅編譯驗證；實跑需 host 先起雙 Python demo。
