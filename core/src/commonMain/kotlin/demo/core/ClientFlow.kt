package demo.core

data class FlowStep(val title: String, val ok: Boolean, val payload: String = "")

/**
 * Client Sit flow with client_id: plain request (e.g. login credentials)
 * -> server-sdk encrypts with that client's key -> client-sdk auto-posts
 * ciphertext to post URL (default mock, editable internal URL) ->
 * encrypted respond -> server-sdk decrypts -> plain respond (e.g.
 * access_token) for the UI. This side never holds the key.
 */
object ClientFlow {
    fun run(plain: String, clientId: String, serverUrl: String, postUrl: String,
            onStep: (FlowStep) -> Unit): Boolean {
        val server = serverUrl.trim().trimEnd('/')
        if (plain.isBlank() || server.isEmpty() || postUrl.isBlank() || clientId.isBlank()) {
            onStep(FlowStep("明碼 request / client_id / URL 不可為空", false)); return false
        }
        onStep(FlowStep("1. client UI 明碼 request（client_id=$clientId）", true, plain))
        val envelope = try {
            val (status, body) = postJson("$server/api/encrypt-request",
                "{\"client_id\":\"${JsonMini.escape(clientId)}\",\"plain\":\"${JsonMini.escape(plain)}\"}")
            if (status != 200 || !Envelope.isEnvelopeJson(body)) {
                onStep(FlowStep("2. server-sdk 用該 client 的 key 加密失敗（$status）", false, body)); return false
            }
            body
        } catch (e: Exception) {
            onStep(FlowStep("2. 連不上 server demo（$server）", false, e.message ?: "")); return false
        }
        onStep(FlowStep("2. server-sdk 加密 → 密文丟回 client-sdk", true, envelope))
        val respondEnvelope = try {
            val (status, body) = postJson(postUrl.trim(),
                "{\"client_id\":\"${JsonMini.escape(clientId)}\",\"envelope\":$envelope}")
            if (status != 200) {
                onStep(FlowStep("3. client-sdk 自動打出密文，post URL 回 $status", false, body)); return false
            }
            onStep(FlowStep("3. client-sdk 自動打出密文 POST ${postUrl.trim()}", true, envelope))
            if (!Envelope.isEnvelopeJson(body)) {
                onStep(FlowStep("4. post URL 回應不是加密 envelope", false, body)); return false
            }
            body
        } catch (e: Exception) {
            onStep(FlowStep("3. post URL 連不上（${postUrl.trim()}）", false, e.message ?: "")); return false
        }
        onStep(FlowStep("4. API server 回加密 respond → 拋給 server-sdk", true, respondEnvelope))
        return try {
            val (status, body) = postJson("$server/api/decrypt-respond",
                "{\"client_id\":\"${JsonMini.escape(clientId)}\",\"envelope\":$respondEnvelope}")
            val plainRespond = JsonMini.stringField(body, "plain")
            if (status != 200 || plainRespond == null) {
                onStep(FlowStep("5. server-sdk 解密失敗（$status）", false, body)); false
            } else {
                onStep(FlowStep("5. server-sdk 解密 respond（demo-server Debug 可看解密內容）→ 解密結果給 client-sdk", true, plainRespond))
                JsonMini.stringField(plainRespond, "access_token")?.let {
                    onStep(FlowStep("demo-client 看到解密 body 內的 access_token", true, it))
                }
                true
            }
        } catch (e: Exception) {
            onStep(FlowStep("5. 連不上 server demo", false, e.message ?: "")); false
        }
    }
}
