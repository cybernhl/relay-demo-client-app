# 假裝服務場景（demo-client）

規劃主文件：relay-demo-server-app `docs/fake-service-api.md`
（心動星球 HeartPlanet：交友 + 遊戲儲值同一帳號錢包，29 支端點）。

## 檔案

- `app/fake_scenarios.py`：24 步場景序列定義（明碼 KV request
  `{method, path, headers, query, body}`，`{{access_token}}` 等 placeholder，
  每步宣告預期內層 status 與要擷取的值）
- `scenarios/fake-service.json`：同一份定義的 JSON 匯出，給其他
  client/agent 匯入（測試保證與 Python 定義同步）
- `scripts/simulate_fake_service.py`：全流程模擬 runner
- `tests/test_fake_scenarios.py`：定義/render/token 串接測試（CI 跑）

## 跑法（明天模擬）

```bash
# 1) demo-server（加密/解密端，8791）設好 demo-client-1 的 key
cd relay-demo-server-app && ./agent-start.sh
# 2) fake mock（8793）用同一組 key
DEMO_CLIENT_KEYS="demo-client-1:<key>" python3 -m mock_service.fake_service
# 3) client 模擬 24 步
cd relay-demo-client-app
python3 scripts/simulate_fake_service.py --reset --client-id demo-client-1
```

每步走正常 demo 鏈：明碼 KV → server-sdk 用 client key 加密 →
client 自動 POST 密文到 mock ingress → 加密 respond →
server-sdk 解密 → 擷取 access_token/match_id/order_id 供下一步
（Authorization header 帶 token 查 /me 等）。
負面步驟（錯密碼 401、付款拒絕 402、登出後 token 401）以內層
status 與分類錯誤碼判定通過，不會被傳輸層吞掉。

種子帳號 `demo` / `demo-pass-123` 是假裝服務示範值；
`--verbose` 會印解密 respond（含 token），勿貼公開處。
CMP app 的場景 chips 尚未加這組序列；Python runner 與 JSON
匯出先行，chips 可照 JSON 定義補。
