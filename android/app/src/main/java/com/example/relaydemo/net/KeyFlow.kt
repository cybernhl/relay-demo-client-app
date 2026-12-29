package com.example.relaydemo.net

import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import org.json.JSONObject

/**
 * Sit key-envelope flow, Android client side (mirrors app/flow.py):
 * plain request -> server demo encrypts with its UI-set key ->
 * ciphertext auto-posted to the configured post URL (default the
 * server demo mock API; point it at a real internal URL to test) ->
 * encrypted respond -> server side decrypts -> plain respond shown.
 * This side never holds the key. Emulator defaults use 10.0.2.2 to
 * reach the host running the two Python demo UIs.
 */
object KeyFlow {
    const val DEFAULT_SERVER_URL = "http://10.0.2.2:8791"
    const val DEFAULT_POST_URL = "http://10.0.2.2:8791/mock-api/echo"
    const val DEFAULT_PLAIN = "{\"action\":\"ping\",\"amount\":100}"

    fun run(plain: String, serverUrl: String, postUrl: String): Flow<String> = flow {
        val server = serverUrl.trim().trimEnd('/')
        emit("1. 明碼 request: $plain")
        val enc = postJson("$server/api/encrypt-request",
            JSONObject().put("plain", plain).toString())
        val envelope = unwrap(enc) ?: run {
            emit("✗ 2. server 加密失敗: $enc"); return@flow
        }
        emit("2. server 用 key 加密 → 密文: $envelope")
        val respond = postJson(postUrl.trim(), envelope.toString())
        emit("3. 已自動打出密文 POST ${postUrl.trim()}")
        val respondEnvelope = unwrap(respond) ?: run {
            emit("✗ 4. post URL 回應不是加密 envelope: $respond"); return@flow
        }
        emit("4. API server 回加密 respond: $respondEnvelope")
        val dec = postJson("$server/api/decrypt-respond",
            JSONObject().put("envelope", respondEnvelope).toString())
        val plainRespond = dec.optString("plain", "")
        if (plainRespond.isEmpty()) {
            emit("✗ 5. server 解密失敗: $dec"); return@flow
        }
        emit("5. 解密後 respond: $plainRespond")
    }.flowOn(Dispatchers.IO)

    private fun unwrap(body: JSONObject): JSONObject? {
        if (body.has("ciphertext") && body.has("tag")) return body
        val inner = body.optJSONObject("envelope")
        return if (inner != null && inner.has("ciphertext")) inner else null
    }

    private fun postJson(url: String, payload: String): JSONObject {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.connectTimeout = 10_000
        conn.readTimeout = 10_000
        conn.doOutput = true
        conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
        conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
        val stream = if (conn.responseCode in 200..299) conn.inputStream
            else conn.errorStream
        val text = stream?.bufferedReader(Charsets.UTF_8)?.readText() ?: ""
        return try {
            JSONObject(text)
        } catch (e: Exception) {
            JSONObject().put("error", "HTTP ${conn.responseCode}: $text")
        }
    }
}
