package com.example.relaydemo.net

import com.example.relaydemo.core.TestEvent
import com.example.relaydemo.core.WeirdTestRunner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

/**
 * Gen1 full flow on phone: SDK built-in init broker, wait for match dispatch,
 * auto ack -> handshake on broker real -> weird demo -> report completion.
 * Auxiliary entry: pairing code claim. Simplified demo transport (public EMQX).
 */
class MatchFlow(
    private val apiBase: String = "https://relay-market-api-demo.sitdev002.workers.dev",
    private val initHost: String = "broker.emqx.io",
) {
    private fun field(json: String, name: String): String =
        Regex("\"$name\"\\s*:\\s*\"([^\"]*)\"").find(json)?.groupValues?.get(1) ?: ""
    private fun topicOf(json: String, section: String): String {
        val idx = json.indexOf("\"$section\""); if (idx < 0) return ""
        return field(json.substring(idx), "topic")
    }

    private suspend fun post(path: String, body: String): String = withContext(Dispatchers.IO) {
        val conn = URL(apiBase + path).openConnection() as HttpURLConnection
        conn.requestMethod = "POST"; conn.doOutput = true
        conn.setRequestProperty("Content-Type", "application/json")
        conn.setRequestProperty("User-Agent", "relay-demo-android/1.0")
        conn.outputStream.use { it.write(body.toByteArray()) }
        val stream = if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream
        stream.bufferedReader().readText()
    }

    fun waitForMatch(identity: String, role: String): Flow<String> = flow {
        emit("SDK 內建 init 連線中（$initHost:8883 TLS）…")
        val queue = LinkedBlockingQueue<String>()
        val init = MqttLite(initHost, 8883, "sdk-$identity-${System.currentTimeMillis() % 100000}")
        init.onMessage = { _, payload -> queue.offer(payload) }
        withContext(Dispatchers.IO) {
            init.connect(); delay(800)
            init.subscribe("relay/gen1/wait/$identity")
        }
        emit("等待媒合通知：身分 $identity / 角色 $role（商城點購買後自動開始）")
        val match = withContext(Dispatchers.IO) { queue.poll(30, TimeUnit.MINUTES) }
            ?: error("等待媒合逾時")
        emit("收到媒合通知：訂單 ${field(match, "order_id")}")
        runMatch(match, init).collect { emit(it) }
    }.flowOn(Dispatchers.IO)

    fun claimByCode(code: String): Flow<String> = flow {
        emit("以配對碼領取媒合資料…")
        val match = post("/api/marketplace/pairing/claim", """{"code":"$code","device":"android-demo"}""")
        check(field(match, "order_id").isNotEmpty()) { "領取失敗：$match" }
        emit("領取成功：訂單 ${field(match, "order_id")} 角色 ${field(match, "role")}")
        val init = MqttLite(initHost, 8883, "sdk-claim-${System.currentTimeMillis() % 100000}")
        withContext(Dispatchers.IO) { init.connect(); delay(800) }
        runMatch(match, init).collect { emit(it) }
    }.flowOn(Dispatchers.IO)

    private fun runMatch(match: String, init: MqttLite): Flow<String> = flow {
        val role = field(match, "role"); val orderId = field(match, "order_id")
        val token = field(match, "token"); val initTopic = topicOf(match, "init")
        val realTopic = topicOf(match, "real")
        withContext(Dispatchers.IO) {
            init.publish(initTopic, """{"kind":"ack","role":"$role","order_id":"$orderId"}""")
        }
        emit("ack 已送出（init）")
        val real = MqttLite(initHost, 8883, "sdk-real-$role-${System.currentTimeMillis() % 100000}")
        val hellos = LinkedBlockingQueue<String>()
        real.onMessage = { _, payload -> if (payload.contains("\"hello\"")) hellos.offer(payload) }
        withContext(Dispatchers.IO) {
            real.connect(); delay(800); real.subscribe(realTopic); delay(300)
            real.publish(realTopic, """{"kind":"hello","role":"$role"}""")
        }
        val peer = withContext(Dispatchers.IO) { hellos.poll(20, TimeUnit.SECONDS) }
        emit(if (peer != null) "broker real 交握完成（收到對方 hello）" else "交握等待逾時，繼續 demo（對方可能稍後加入）")
        post("/api/marketplace/pairing/report", """{"code":"$token","status":"handshaked","detail":"ack+hello"}""")
        emit("已回報商城：handshaked")
        var summary = ""
        WeirdTestRunner(stepDelayMs = 10).run().collect { event ->
            when (event) {
                is TestEvent.CaseDone -> if (!event.passed) emit("FAIL ${event.caseId}")
                is TestEvent.Finished -> summary = "${event.passed}/${event.total} " +
                    if (event.passed == event.total) "PASS" else "FAIL"
                else -> Unit
            }
        }
        emit("怪異 request/response 雙層加密 demo：$summary")
        withContext(Dispatchers.IO) {
            real.publish(realTopic, """{"kind":"result","role":"$role","detail":"$summary"}""")
        }
        val report = post("/api/marketplace/pairing/report",
            """{"code":"$token","status":"completed","detail":"weird $summary"}""")
        emit("已回報商城：completed → $report")
        emit("全流程完成，商城訂單將結算（雙手機皆完成後）")
        withContext(Dispatchers.IO) { real.close(); init.close() }
    }.flowOn(Dispatchers.IO)
}
