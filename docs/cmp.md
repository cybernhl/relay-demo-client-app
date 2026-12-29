# CMP+KMP Demo（Android + Desktop JVM）

結構對齊 mqtt-chat 的 core / shared / app 分層：

```
core/          KMP 邏輯（commonMain）：envelope 格式、ClientFlow 五步流程、
               純 Kotlin SHA-256/HMAC（本端不持 key）
shared/        CMP 共用 UI（commonMain）：ClientApp——明碼 request、URL 設定、
               逐步結果卡片
app/desktop/   Desktop JVM 入口（Compose Desktop Window）
app/androidApp/ Android 入口（ComponentActivity + setContent）
```

## 啟動
- Desktop：`./gradlew :desktop:run`（CI 用 Actions 編譯）
- Android：`./gradlew :androidApp:assembleDebug`，APK 在
  `app/androidApp/build/outputs/apk/debug/`；或下載 Actions `cmp`
  workflow 的 `android-apk` artifact 直接安裝。
- Desktop artifact：Actions `cmp` workflow 的 `desktop-jar`。

## 流程（Sit key flow，client 端）
1. 先啟 server demo（CMP 版或 Python `./run.sh --ui`），在 server UI 設定 key 並啟動。
2. 本 app 填明碼 request、Server demo URL、Post URL（預設 server 內建 mock
   `http://127.0.0.1:8791/mock-api/echo`；實測改成你的內部網址，該 API 需持
   同一把 key 並支援 envelope 格式）。
3. 按送出：明碼 → server key 加密 → 自動 POST 密文到 post URL → 加密
   respond 拋回 server → server 解密 → UI 顯示明碼 respond，逐步卡片呈現，
   失敗顯示在哪一步。
4. Android 模擬器連 host 把 `127.0.0.1` 改 `10.0.2.2`；真機改 server 機器 IP。

舊 `android/`（怪異測試 + init 等待媒合）與 Python 版保留，envelope 互通。

## 場景庫（v0.4）
UI 上方 chips 可選常見 app 流程與怪異場景：登入帳密（解密後顯示
access_token）、註冊、OTP、付款、refresh token、查詢訂單、GraphQL、
超長字串、空值/null/邊界數字、注入形狀字串、控制字元、RTL/組合字元、
base64 上傳 metadata、裝置資訊。client_id 需先在 server UI 新增並設 key
（或按 server 的「產生示範 clients」用 demo-client-1）。

> 流程標示更正：解密拿 token 是 server-sdk 解密（demo-server Debug 可看解密內容），解密結果給 client-sdk，demo-client 看到解密 body 內的 access_token。
