package demo.core

data class FlowStep(val title: String, val ok: Boolean, val payload: String = "")

/**
 * Client-side Sit flow: plain request -> server encrypts with its
 * UI-set key -> client auto-posts ciphertext to the post URL
 * (default mock; editable to a real internal URL) -> encrypted
 * respond -> server decrypts -> plain respond for the UI.
 * This side never holds the key. Failures stop with a visible step.
 */
object ClientFlow {
    fun run(plain: String, serverUrl: String, postUrl: String,
            onStep: (FlowStep) -> Unit): Boolean {
        val server = serverUrl.trim().trimEnd('/')
        if (plain.isBlank() || server.isEmpty() || postUrl.isBlank()) {
            onStep(FlowStep("明碼 request / URL 不可為空", false)); return false
        }
        onStep(FlowStep("1. client UI 明碼 request", true, plain))
        val envelope = try {
            val (status, body) = postJson("$server/api/encrypt-request",
                "{\"plain\":\"${JsonMini.escape(plain)}\"}")
            if (status != 200 || !Envelope.isEnvelopeJson(body)) {
                onStep(FlowStep("2. server 用 key 加密失敗（$status）", false, body)); return false
            }
            body
        } catch (e: Exception) {
            onStep(FlowStep("2. 連不上 server demo（$server）", false, e.message ?: "")); return false
        }
        onStep(FlowStep("2. server 用 key 加密 → 密文丟回 client", true, envelope))
        val respondEnvelope = try {
            val (status, body) = postJson(postUrl.trim(), envelope)
            if (status != 200) {
                onStep(FlowStep("3. client 自動打出密文，post URL 回 $status", false, body)); return false
            }
            onStep(FlowStep("3. client 自動打出密文 POST ${postUrl.trim()}", true, envelope))
            if (!Envelope.isEnvelopeJson(body)) {
                onStep(FlowStep("4. post URL 回應不是加密 envelope", false, body)); return false
            }
            body
        } catch (e: Exception) {
            onStep(FlowStep("3. post URL 連不上（${postUrl.trim()}）", false, e.message ?: "")); return false
        }
        onStep(FlowStep("4. API server 回加密 respond → 拋給 server", true, respondEnvelope))
        return try {
            val (status, body) = postJson("$server/api/decrypt-respond",
                "{\"envelope\":$respondEnvelope}")
            val plainRespond = JsonMini.stringField(body, "plain")
            if (status != 200 || plainRespond == null) {
                onStep(FlowStep("5. server 用 key 解密失敗（$status）", false, body)); false
            } else {
                onStep(FlowStep("5. server 用 key 解密 → client UI 顯示明碼 respond", true, plainRespond)); true
            }
        } catch (e: Exception) {
            onStep(FlowStep("5. 連不上 server demo", false, e.message ?: "")); false
        }
    }
}
