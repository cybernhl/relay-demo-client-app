"""Client-side demo web UI for the key-envelope flow.

Type a plain request, press send: the server demo encrypts it with
its UI-set key, this side automatically posts the ciphertext to the
configured post URL (default the server demo's mock API server;
change it to a real internal URL for actual testing), receives the
encrypted respond, hands it to the server side for decryption, and
shows every step plus the decrypted respond. The client never holds
the key.

Link honesty: the hops to the server demo use a direct local HTTP
link built into the demos. The real client SDK facade
(relay_sdk_client.sdk.RelayClientSdk, via PYTHONPATH) is detected
and reported in the UI, but a matched SDK session needs marketplace
config and is not started by this page.
"""
import importlib.util
import json
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

from app.flow import run_flow

DEFAULT_SERVER_URL = "http://127.0.0.1:8791"
DEFAULT_POST_URL = "http://127.0.0.1:8791/mock-api/echo"
DEFAULT_PLAIN = json.dumps(
    {"action": "ping", "amount": 100, "note": "明碼 request 範例"},
    ensure_ascii=False, indent=2)


def sdk_status():
    """Report the real SDK facade presence; never start a session here."""
    try:
        spec = importlib.util.find_spec("relay_sdk_client.sdk")
    except Exception as exc:
        return {"found": False, "detail": f"facade lookup failed: {type(exc).__name__}"}
    if spec is None:
        return {"found": False,
                "detail": "PYTHONPATH 上找不到 relay_sdk_client；本頁走 demo 內建鏈路"}
    try:
        from relay_sdk_client.sdk import RelayClientSdk
    except Exception as exc:
        return {"found": True,
                "detail": f"facade 存在但 import 失敗（{type(exc).__name__}: {exc}）；"
                          "本頁走 demo 內建鏈路"}
    return {"found": True,
            "detail": f"真 SDK facade 可 import：{RelayClientSdk.__module__}."
                      f"{RelayClientSdk.__name__}（媒合 session 需 marketplace "
                      "config，本頁不啟動；本頁走 demo 內建鏈路）"}


PAGE = """<!doctype html>
<html lang="zh-Hant"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Relay Demo Client — 明碼送出端</title>
<style>
 body{font-family:system-ui,-apple-system,"PingFang TC","Microsoft JhengHei",sans-serif;
  margin:0;background:#0f1420;color:#e8ecf4}
 main{max-width:880px;margin:0 auto;padding:24px 16px 48px}
 h1{font-size:22px;margin:0 0 4px} .sub{color:#9fb0c9;font-size:13px;line-height:1.6}
 .card{background:#171e2e;border:1px solid #2a3550;border-radius:12px;padding:16px;margin:14px 0}
 label{display:block;font-size:13px;color:#9fb0c9;margin:10px 0 4px}
 input,textarea{width:100%;box-sizing:border-box;background:#0f1420;color:#e8ecf4;
  border:1px solid #2a3550;border-radius:8px;padding:10px;font-size:14px;
  font-family:ui-monospace,Menlo,monospace}
 button{background:#2f6fed;color:#fff;border:0;border-radius:8px;padding:12px 22px;
  font-size:16px;cursor:pointer;margin-top:14px}
 button:disabled{opacity:.5}
 .step{border-left:3px solid #2f6fed;padding:8px 12px;margin:10px 0;background:#131a29;
  border-radius:0 8px 8px 0;opacity:0;transition:opacity .3s}
 .step.show{opacity:1}.step.bad{border-left-color:#f87171}
 .step .t{font-weight:600;font-size:14px}.step .d{color:#9fb0c9;font-size:12px}
 pre{white-space:pre-wrap;word-break:break-all;background:#0b0f18;border-radius:8px;
  padding:10px;font-size:12px;max-height:240px;overflow:auto}
 .final{border:1px solid #4ade80;border-radius:12px;padding:14px;margin:14px 0;
  background:#10241a;display:none}
</style></head><body><main>
<h1>Relay Demo Client（明碼送出端）</h1>
<p class="sub">流程：本頁送明碼 request → server 用它 UI 設定的 key 加密 → 密文回本頁自動打出
（post URL 可改）→ API server 回加密 respond → 拋給 server 解密 → 本頁顯示明碼 respond。
本頁不持有 key。先到 server UI 設定 key 再送出。<br>
鏈路標示：與 server demo 之間是 <b>demo 內建本機 HTTP 鏈路</b>；真 SDK facade 狀態見下方。</p>

<div class="card">
 <label>明碼 request</label>
 <textarea id="plain" rows="5"></textarea>
 <label>Server demo URL（加密 / 解密端）</label>
 <input id="serverUrl">
 <label>Post URL（密文自動打出的目標；預設 mock API server，實測改內部可用網址）</label>
 <input id="postUrl">
 <button id="run">送出明碼 request</button>
 <p id="sdk" class="sub"></p>
</div>

<div class="final" id="final"><b>解密後 respond</b><pre id="finalBody"></pre></div>
<div class="card"><div style="font-weight:700">每步驟</div>
<div id="steps"><p class="sub">尚未送出。</p></div></div>
</main>
<script>
const $=id=>document.getElementById(id);
const esc=s=>String(s).replace(/&/g,"&amp;").replace(/</g,"&lt;");
$("plain").value=__PLAIN__;
$("serverUrl").value=__SERVER_URL__;
$("postUrl").value=__POST_URL__;
fetch("/api/sdk-status").then(r=>r.json()).then(s=>{
  $("sdk").textContent=(s.found?"✓ ":"✗ ")+s.detail;});
async function run(){
  $("run").disabled=true; $("final").style.display="none";
  $("steps").innerHTML='<p class="sub">執行中…</p>';
  let data;
  try{
    const r=await fetch("/api/run",{method:"POST",
      headers:{"Content-Type":"application/json"},
      body:JSON.stringify({plain:$("plain").value,
        server_url:$("serverUrl").value, post_url:$("postUrl").value})});
    data=await r.json();
  }catch(e){ data={ok:false,steps:[{title:"執行失敗",ok:false,detail:String(e)}]}; }
  $("steps").innerHTML=data.steps.map(s=>
    '<div class="step'+(s.ok?"":" bad")+'"><span class="t">'+
    (s.ok?"✓ ":"✗ ")+esc(s.title)+'</span>'+
    (s.detail?'<div class="d">'+esc(s.detail)+'</div>':'')+
    (s.payload?'<pre>'+esc(s.payload)+'</pre>':'')+'</div>').join("");
  const els=document.querySelectorAll(".step");
  els.forEach((el,i)=>setTimeout(()=>el.classList.add("show"),i*350));
  if(data.ok){
    const last=data.steps[data.steps.length-1];
    setTimeout(()=>{ $("finalBody").textContent=last.payload||"";
      $("final").style.display="block"; }, els.length*350);
  }
  $("run").disabled=false;
}
$("run").onclick=run;
if(new URLSearchParams(location.search).get("autorun")==="1") run();
</script></body></html>
"""


def render_page():
    return (PAGE
            .replace("__PLAIN__", json.dumps(DEFAULT_PLAIN, ensure_ascii=False))
            .replace("__SERVER_URL__", json.dumps(DEFAULT_SERVER_URL))
            .replace("__POST_URL__", json.dumps(DEFAULT_POST_URL)))


def make_handler():
    class Handler(BaseHTTPRequestHandler):
        protocol_version = "HTTP/1.1"

        def log_message(self, fmt, *args):
            print(f"[client-ui] {self.command} {self.path}", flush=True)

        def _send(self, code, body, content_type="application/json; charset=utf-8"):
            raw = body.encode("utf-8") if isinstance(body, str) else body
            self.send_response(code)
            self.send_header("Content-Type", content_type)
            self.send_header("Content-Length", str(len(raw)))
            self.end_headers()
            self.wfile.write(raw)

        def _json(self, code, obj):
            self._send(code, json.dumps(obj, ensure_ascii=False))

        def do_GET(self):
            if self.path in ("/", "/index.html") or self.path.startswith("/?"):
                self._send(200, render_page(), "text/html; charset=utf-8")
            elif self.path == "/api/sdk-status":
                self._json(200, sdk_status())
            else:
                self._json(404, {"error": "not found"})

        def do_POST(self):
            if self.path != "/api/run":
                return self._json(404, {"error": "not found"})
            length = int(self.headers.get("Content-Length") or 0)
            raw = self.rfile.read(length) if length else b""
            try:
                body = json.loads(raw.decode("utf-8")) if raw else {}
            except (ValueError, UnicodeDecodeError):
                return self._json(400, {"error": "request body is not valid JSON"})
            result = run_flow(body.get("plain") or "",
                              body.get("server_url") or DEFAULT_SERVER_URL,
                              body.get("post_url") or DEFAULT_POST_URL)
            self._json(200, result)

    return Handler


def serve(host="127.0.0.1", port=8792):
    httpd = ThreadingHTTPServer((host, port), make_handler())
    print(f"demo client UI: http://{host}:{port}/", flush=True)
    try:
        httpd.serve_forever()
    except KeyboardInterrupt:
        pass
    return 0
