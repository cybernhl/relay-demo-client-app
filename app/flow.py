"""Client-side key-envelope flow (Sit spec), step by step:

1. plain request from the client UI
2. server side encrypts it with its UI-set key -> ciphertext envelope
3. client automatically posts the ciphertext to the configured
   post URL (default: the server demo's mock API server; Sit can
   point it at a real internal URL for actual testing)
4. API server returns an encrypted respond
5. client hands it to the server side, which decrypts with the key
6. decrypted respond shown in the client UI

The client never holds the key. Every step is returned for UI
display; a failed step stops the flow with a visible error instead
of being swallowed. The post function is injectable for tests.
"""
import json
import urllib.error
import urllib.request

from app.envelope import unwrap_envelope


def post_json(url, payload, timeout=10):
    """POST JSON, return (status, parsed body). HTTP errors return
    their status/body instead of raising; transport errors raise."""
    raw = json.dumps(payload, ensure_ascii=False).encode("utf-8")
    req = urllib.request.Request(
        url, data=raw, method="POST",
        headers={"Content-Type": "application/json; charset=utf-8"})
    try:
        with urllib.request.urlopen(req, timeout=timeout) as resp:
            return resp.status, _parse(resp.read())
    except urllib.error.HTTPError as exc:
        return exc.code, _parse(exc.read())


def _parse(raw):
    text = raw.decode("utf-8", "replace")
    try:
        return json.loads(text)
    except ValueError:
        return text


def _err_text(body):
    if isinstance(body, dict) and body.get("error"):
        return str(body["error"])
    return str(body)[:300]


def run_flow(plain, server_url, post_url, post=post_json, client_id=None):
    steps = []

    def step(step_id, title, ok, detail="", payload=None):
        steps.append({"id": step_id, "title": title, "ok": ok,
                      "detail": detail, "payload": payload})
        return ok

    def fail(step_id, title, detail):
        step(step_id, title, False, detail)
        return {"ok": False, "steps": steps}

    server_url = (server_url or "").rstrip("/")
    if not plain:
        return fail("plain", "明碼 request", "明碼 request 不可為空")
    if not server_url or not post_url:
        return fail("plain", "明碼 request", "server URL 與 post URL 都要填")
    step("plain", "1. client UI 明碼 request", True, payload=plain)

    try:
        status, body = post(server_url + "/api/encrypt-request",
                            {"plain": plain, "client_id": client_id})
    except Exception as exc:
        return fail("ciphertext", "2. server 用 key 加密",
                    f"連不上 server demo（{server_url}）：{exc}")
    envelope = unwrap_envelope(body) if status == 200 else None
    if envelope is None:
        return fail("ciphertext", "2. server 用 key 加密",
                    f"server 回應 {status}：{_err_text(body)}")
    step("ciphertext", "2. server 用 key 加密 → 密文丟回 client", True,
         payload=json.dumps(envelope, ensure_ascii=False, indent=2))

    try:
        status, body = post(post_url, envelope)
    except Exception as exc:
        return fail("posted", "3. client 自動打出密文",
                    f"post URL 連不上（{post_url}）：{exc}")
    if status != 200:
        return fail("posted", "3. client 自動打出密文",
                    f"post URL 回應 {status}：{_err_text(body)}")
    step("posted", "3. client 自動打出密文", True,
         detail=f"POST {post_url} → {status}",
         payload=json.dumps(envelope, ensure_ascii=False, indent=2))

    respond_envelope = unwrap_envelope(body)
    if respond_envelope is None:
        return fail("encrypted_respond", "4. API server 回加密 respond",
                    "post URL 回應不是加密 envelope（需 app/envelope.py 格式）：" +
                    _err_text(body))
    step("encrypted_respond", "4. API server 回加密 respond → 拋給 server", True,
         payload=json.dumps(respond_envelope, ensure_ascii=False, indent=2))

    try:
        status, body = post(server_url + "/api/decrypt-respond",
                            {"envelope": respond_envelope,
                             "client_id": client_id})
    except Exception as exc:
        return fail("decrypted", "5. server 用 key 解密 respond",
                    f"連不上 server demo（{server_url}）：{exc}")
    if status != 200 or not isinstance(body, dict) or "plain" not in body:
        return fail("decrypted", "5. server 用 key 解密 respond",
                    f"server 回應 {status}：{_err_text(body)}")
    step("decrypted", "5. server 用 key 解密 → client UI 顯示明碼 respond",
         True, payload=body["plain"])
    return {"ok": True, "steps": steps}
