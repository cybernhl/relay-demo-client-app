import json, sys, pathlib
sys.path.insert(0, str(pathlib.Path(__file__).resolve().parents[1]))
from app.envelope import decrypt_text, encrypt_text
from app.flow import run_flow

KEY = "test-key-not-a-real-secret"

def fake_post_factory(key_set=True):
    """Simulate server demo + mock API server with the shared format."""
    def post(url, payload):
        if url.endswith("/api/encrypt-request"):
            if not key_set:
                return 409, {"error": "server 尚未設定 key"}
            return 200, {"envelope": encrypt_text(KEY, payload["plain"])}
        if url.endswith("/mock-api/echo"):
            plain = decrypt_text(KEY, payload)
            respond = json.dumps({"ok": True, "echo": json.loads(plain)})
            return 200, encrypt_text(KEY, respond)
        if url.endswith("/api/decrypt-respond"):
            return 200, {"plain": decrypt_text(KEY, payload["envelope"])}
        return 404, {"error": "not found"}
    return post

def test_full_flow_steps():
    result = run_flow('{"action":"ping"}', "http://127.0.0.1:8791",
                      "http://127.0.0.1:8791/mock-api/echo",
                      post=fake_post_factory())
    assert result["ok"], result
    assert [s["id"] for s in result["steps"]] == [
        "plain", "ciphertext", "posted", "encrypted_respond", "decrypted"]
    assert "ping" not in result["steps"][1]["payload"]  # ciphertext hides plain
    final = json.loads(result["steps"][-1]["payload"])
    assert final == {"ok": True, "echo": {"action": "ping"}}

def test_key_not_set_stops_visibly():
    result = run_flow("hello", "http://127.0.0.1:8791",
                      "http://127.0.0.1:8791/mock-api/echo",
                      post=fake_post_factory(key_set=False))
    assert not result["ok"]
    assert result["steps"][-1]["id"] == "ciphertext"
    assert "尚未設定 key" in result["steps"][-1]["detail"]

def test_non_envelope_respond_stops_visibly():
    def post(url, payload):
        if url.endswith("/api/encrypt-request"):
            return 200, {"envelope": encrypt_text(KEY, payload["plain"])}
        return 200, {"hello": "not encrypted"}
    result = run_flow("hello", "http://s", "http://api/x", post=post)
    assert not result["ok"]
    assert result["steps"][-1]["id"] == "encrypted_respond"

if __name__ == "__main__":
    test_full_flow_steps(); test_key_not_set_stops_visibly()
    test_non_envelope_respond_stops_visibly(); print("ok")
