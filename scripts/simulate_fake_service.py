#!/usr/bin/env python3
"""Simulate the fake service end-to-end through the relay demo chain.

Prereqs (same client key everywhere, never in repo):
  demo-server  :8791  DEMO_CLIENT_KEYS="demo-client-1:<key>" ./agent-start.sh
  fake mock    :8793  DEMO_CLIENT_KEYS="demo-client-1:<key>" \
                      python3 -m mock_service.fake_service   (in demo-server repo)

Each step: plain KV request -> server encrypts -> this client auto-posts
ciphertext to the mock ingress -> encrypted respond -> server decrypts ->
token/ids extracted for the next step. Negative steps (wrong password,
declined payment, token after logout) pass on matching inner status.
"""
import argparse
import json
import os
import secrets
import sys
import urllib.request

sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))
from app.fake_scenarios import SEQUENCE, extract_values, render  # noqa: E402
from app.flow import run_flow  # noqa: E402


def main(argv=None):
    ap = argparse.ArgumentParser(description="假裝服務全流程模擬")
    ap.add_argument("--server-url", default="http://127.0.0.1:8791",
                    help="demo-server（加密/解密端）")
    ap.add_argument("--post-url",
                    default="http://127.0.0.1:8793/mock-api/fake-service",
                    help="密文自動打出的目標（fake mock ingress）")
    ap.add_argument("--client-id", default="demo-client-1")
    ap.add_argument("--username", default="demo")
    ap.add_argument("--password", default="demo-pass-123",
                    help="假裝服務種子帳號密碼（示範值）")
    ap.add_argument("--reset", action="store_true",
                    help="先 POST mock /__test__/reset 重置種子資料")
    ap.add_argument("--verbose", action="store_true",
                    help="印每步解密後 respond（內含 token，勿貼公開處）")
    args = ap.parse_args(argv)

    post_url = args.post_url
    if "client_id=" not in post_url:
        post_url += ("&" if "?" in post_url else "?") + \
            f"client_id={args.client_id}"
    if args.reset:
        base = post_url.split("/mock-api/")[0]
        req = urllib.request.Request(base + "/__test__/reset", data=b"{}",
                                     method="POST",
                                     headers={"Content-Type": "application/json"})
        with urllib.request.urlopen(req, timeout=10) as resp:
            print(f"reset mock: {resp.status}")

    context = {"username": args.username, "password": args.password,
               "run_id": secrets.token_hex(4)}
    passed = failed = 0
    for step in SEQUENCE:
        plain = json.dumps(render(step, context), ensure_ascii=False)
        result = run_flow(plain, args.server_url, post_url,
                          client_id=args.client_id)
        if not result["ok"]:
            failed += 1
            last = result["steps"][-1]
            print(f"FAIL {step['id']}: {step['title']} — "
                  f"{last['title']}: {last.get('detail', '')}")
            break
        respond = json.loads(result["steps"][-1]["payload"])
        status, body = respond.get("status"), respond.get("body", {})
        ok = status == step["expect_status"]
        detail = ""
        if body.get("ok") is False:
            detail = f" error={body['error']['code']}"
        if ok:
            try:
                extract_values(step, body, context)
            except KeyError as exc:
                ok, detail = False, f" {exc}"
        print(f"{'PASS' if ok else 'FAIL'} {step['id']}: {step['title']} "
              f"-> inner {status}{detail}")
        if args.verbose:
            print(json.dumps(body, ensure_ascii=False, indent=2)[:800])
        passed, failed = passed + ok, failed + (not ok)
        if not ok:
            break
    print(f"fake-service simulation: {passed} passed, {failed} failed "
          f"of {len(SEQUENCE)} steps")
    return 0 if failed == 0 and passed == len(SEQUENCE) else 1


if __name__ == "__main__":
    raise SystemExit(main())
