# 使用說明

## 明碼送出 demo UI（Sit 流程）
先啟 server demo（relay-demo-server-app `./run.sh --ui`，8791）並在其
UI 設定 key，再 `./run.sh --ui` 開 http://127.0.0.1:8792/
（`--host`/`--port` 可改）：

- 明碼 request：任意文字（預設 JSON 範例）。
- Server demo URL：加密/解密端，預設 `http://127.0.0.1:8791`。
- Post URL：密文自動打出的目標，預設 mock API server
  `http://127.0.0.1:8791/mock-api/echo`。Sit 實測時改成內部可用網址；
  該 API server 需持有同一把 key 並支援 `app/envelope.py` 格式
  （bare envelope 進、bare envelope 或 `{"envelope":{...}}` 出）。

按送出後每步驟逐卡顯示：1 明碼、2 server 加密密文、3 自動打出、
4 加密 respond、5 server 解密後明碼 respond（另有綠色結果卡）。
未設 key、連不上、回應非 envelope、解密失敗都會停在該步顯示錯誤。
本頁不持有 key。`?autorun=1` 載入即自動送出。

鏈路標示：與 server demo 之間是 demo 內建本機 HTTP 鏈路。真 client SDK
facade（`relay_sdk_client.sdk.RelayClientSdk`，PYTHONPATH 現況）頁面會
偵測並顯示；媒合 session 需 marketplace config，本頁不啟動。Android
版（android/）同步同一流程，模擬器預設 server/post URL 用 10.0.2.2
連 host 上的兩個 Python demo；server demo 無 Android 版（web UI only）。

## SDK 呼叫端（原示意）
整合者以 SDK 公開介面送請求、收加工後回應。`--dry-run` 或
`RELAY_DRY_RUN=1` 時只 println 模擬請求與回應，不真送，適合簡報與除錯。
啟動與設定見 README。
