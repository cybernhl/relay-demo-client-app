"""Demo client application: sends a request through a matched
session via the client SDK public interface and prints the
processed response. Dry-run prints instead of really sending.
"""
import argparse, json, os, sys

def build_request(args):
    return {"method": args.method, "url": args.url,
            "headers": {"Accept": "application/json"}, "body": args.body}

def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--method", default="GET")
    ap.add_argument("--url", default="https://api.example.com/v1/ping")
    ap.add_argument("--body", default="")
    ap.add_argument("--dry-run", action="store_true",
                    help="print the request instead of sending it")
    ap.add_argument("--config", default="config.example.json")
    ap.add_argument("--ui", action="store_true",
                    help="serve the plain-request demo web UI")
    ap.add_argument("--host", default="127.0.0.1")
    ap.add_argument("--port", type=int, default=8792)
    args = ap.parse_args()
    if args.ui:
        from app.demo_ui import serve
        return serve(args.host, args.port)
    req = build_request(args)
    if args.dry_run or os.environ.get("RELAY_DRY_RUN") == "1":
        print(f"[println] {req['method']} {req['url']}")
        print(f"[println] headers={req['headers']} body={req['body']!r}")
        print("[println] simulated response: {\"ok\": true, \"simulated\": true}")
        return 0
    try:
        from relay_sdk_client.sdk import RelayClientSdk
    except ImportError:
        print("Client SDK not found. Set PYTHONPATH to the relay-sdk-client checkout (see README), or use --dry-run.")
        return 2
    cfg = json.load(open(args.config))
    sdk = RelayClientSdk(cfg["sdk"], cfg["identity"]).start()
    status, headers, body = sdk.relay_request(req["method"], req["url"], req["headers"], req["body"])
    print("status:", status)
    print("headers:", headers)
    print("body:", body.decode() if isinstance(body, (bytes, bytearray)) else body)
    return 0

if __name__ == "__main__":
    sys.exit(main())
