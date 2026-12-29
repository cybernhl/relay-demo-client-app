"""Fake-service scenario sequence (dating + game top-up).

Planning doc: relay-demo-server-app docs/fake-service-api.md.
Each step is a plain KV request {method, path, headers, query, body};
the runner sends it through the normal demo chain (server-sdk encrypts
with the client's key -> client auto-posts ciphertext to the mock
ingress -> encrypted respond -> server-sdk decrypts). Values extracted
from a decrypted respond (access_token, match_id, order_id...) fill
{{placeholders}} in later steps, e.g. the Authorization header.

Steps with expect_status != 2xx are deliberate negative cases; they
pass when the inner status matches and the error code is classified.
"""
import copy
import json
import re

AUTH = [["Authorization", "Bearer {{access_token}}"]]


def _step(step_id, title, method, path, body=None, headers=None,
          query=None, expect_status=200, extract=None):
    return {"id": step_id, "title": title, "method": method, "path": path,
            "headers": headers or [], "query": query or [],
            "body": body or {}, "expect_status": expect_status,
            "extract": extract or {}}


SEQUENCE = [
    _step("config", "app 啟動抓設定（免登入）", "GET", "/api/v1/config/app"),
    _step("login_wrong", "錯密碼登入（預期 401）", "POST", "/api/v1/auth/login",
          {"username": "{{username}}", "password": "wrong-password"},
          expect_status=401),
    _step("login", "帳密明碼登入 → 拿 access_token", "POST", "/api/v1/auth/login",
          {"username": "{{username}}", "password": "{{password}}",
           "device": {"platform": "android", "model": "Pixel (fake)",
                      "app_version": "1.2.0"}},
          extract={"access_token": "data.access_token",
                   "refresh_token": "data.refresh_token"}),
    _step("me", "header 帶 token 查個人資訊", "GET", "/api/v1/me",
          headers=AUTH),
    _step("me_patch", "改暱稱/自介（unicode+emoji）", "PATCH", "/api/v1/me",
          {"nickname": "小葵 🌻✨", "bio": "明天模擬測試中", "tags": ["示範", "模擬"]},
          headers=AUTH),
    _step("wallet_before", "查錢包與帳本", "GET", "/api/v1/me/wallet",
          headers=AUTH, extract={"coins_before": "data.coins"}),
    _step("discover", "交友探索卡片（分頁）", "GET", "/api/v1/dating/discover",
          headers=AUTH, query=[["limit", "2"]],
          extract={"next_cursor": "data.next_cursor"}),
    _step("discover_page2", "探索第二頁（cursor）", "GET",
          "/api/v1/dating/discover", headers=AUTH,
          query=[["limit", "2"], ["cursor", "{{next_cursor}}"]]),
    _step("swipe", "滑卡 like → 配對成功", "POST", "/api/v1/dating/swipe",
          {"target_id": "u_1001", "action": "like"}, headers=AUTH,
          extract={"match_id": "data.match.match_id"}),
    _step("message", "配對後送訊息", "POST",
          "/api/v1/dating/matches/{{match_id}}/messages",
          {"text": "嗨 👋 明天一起模擬測試嗎？"}, headers=AUTH,
          expect_status=201),
    _step("gifts", "禮物目錄", "GET", "/api/v1/dating/gifts", headers=AUTH),
    _step("gift_send", "送禮扣金幣", "POST", "/api/v1/dating/gifts/send",
          {"target_id": "u_1001", "gift_id": "rose", "qty": 2}, headers=AUTH),
    _step("catalog", "儲值方案目錄", "GET", "/api/v1/game/catalog",
          headers=AUTH),
    _step("order_create", "建儲值訂單（冪等鍵）", "POST",
          "/api/v1/game/topup/orders",
          {"pack_id": "coins_m", "channel": "linepay",
           "idempotency_key": "simulate-{{run_id}}"}, headers=AUTH,
          expect_status=201, extract={"order_id": "data.order_id"}),
    _step("order_pay_decline", "付款被拒（預期 402）", "POST",
          "/api/v1/game/topup/orders/{{order_id}}/pay",
          {"method_token": "tok_fake_decline"}, headers=AUTH,
          expect_status=402),
    _step("order_pay", "付款成功入帳", "POST",
          "/api/v1/game/topup/orders/{{order_id}}/pay",
          {"method_token": "tok_fake_ok"}, headers=AUTH),
    _step("gacha", "抽卡十連（扣寶石、保底）", "POST", "/api/v1/game/gacha/draw",
          {"count": 10}, headers=AUTH),
    _step("checkin", "每日簽到領金幣", "POST", "/api/v1/game/checkin",
          headers=AUTH),
    _step("notifications", "通知清單", "GET", "/api/v1/notifications",
          headers=AUTH),
    _step("refresh", "refresh 輪換換新 token", "POST", "/api/v1/auth/refresh",
          {"refresh_token": "{{refresh_token}}"},
          extract={"access_token": "data.access_token",
                   "refresh_token": "data.refresh_token"}),
    _step("me_after_refresh", "用新 token 查 /me", "GET", "/api/v1/me",
          headers=AUTH),
    _step("wallet_after", "查錢包（核對入帳/扣款）", "GET", "/api/v1/me/wallet",
          headers=AUTH),
    _step("logout", "登出撤銷 token", "POST", "/api/v1/auth/logout",
          headers=AUTH),
    _step("me_after_logout", "登出後 token 失效（預期 401）", "GET", "/api/v1/me",
          headers=AUTH, expect_status=401),
]

_PLACEHOLDER = re.compile(r"\{\{(\w+)\}\}")


def render(step, context):
    """Fill {{placeholders}} from context; return plain KV request dict."""
    text = json.dumps({k: step[k] for k in
                       ("method", "path", "headers", "query", "body")},
                      ensure_ascii=False)

    def sub(m):
        if m.group(1) not in context:
            raise KeyError(f"step {step['id']}: 缺少 context 值 {m.group(1)}")
        return str(context[m.group(1)])

    return json.loads(_PLACEHOLDER.sub(sub, text))


def extract_values(step, respond_body, context):
    """Pull dotted paths (data.access_token) from decrypted respond body."""
    for name, dotted in step["extract"].items():
        node = respond_body
        for part in dotted.split("."):
            if not isinstance(node, dict) or part not in node:
                raise KeyError(f"step {step['id']}: respond 缺 {dotted}")
            node = node[part]
        context[name] = node
    return context


def sequence_json():
    """Serializable copy for other clients/agents (scenarios/*.json)."""
    return copy.deepcopy(SEQUENCE)
