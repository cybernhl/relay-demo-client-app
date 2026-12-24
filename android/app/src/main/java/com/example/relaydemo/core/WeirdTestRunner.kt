package com.example.relaydemo.core

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * Full chain per case, streamed as Flow:
 * server KV -> seal -> client decode/rebuild -> mock target
 * -> encrypted response body -> client KV + seal (2nd layer)
 * -> server double-decrypt + process -> KV back -> client extracts plaintext.
 */
class WeirdTestRunner(
    private val cases: List<WeirdCase> = WeirdCases.all,
    private val stepDelayMs: Long = 30,
) {
    private val transport = SealBox(SealBox.demoKey(0x11))   // session layer
    private val processing = SealBox(SealBox.demoKey(0x77))  // target/server only

    fun run(): Flow<TestEvent> = flow {
        emit(TestEvent.Session("matching…"))
        delay(stepDelayMs * 4)
        emit(TestEvent.Session("session active (mock)"))
        var passed = 0
        for (c in cases) {
            val ok = runCatching { runCase(c) { emit(it) } }
                .getOrElse { e ->
                    val rejected = c.expect == "reject"
                    emit(TestEvent.Step(c.id, "validate", rejected, e.message ?: "rejected"))
                    rejected
                }
            if (ok) passed++
            emit(TestEvent.CaseDone(c.id, ok, c.category))
            delay(stepDelayMs)
        }
        emit(TestEvent.Session("session closed"))
        emit(TestEvent.Finished(passed, cases.size))
    }

    private suspend fun runCase(c: WeirdCase, emit: suspend (TestEvent) -> Unit): Boolean {
        KvValidation.validate(c)
        check(c.expect == "accept") { "expected reject but validated" }

        // 1) server prepares KV, sealed to client
        val prepared = transport.seal(KvCodec.encode(c), "prepared:${c.id}")
        emit(TestEvent.Step(c.id, "server KV sealed", true))

        // 2) client decodes and rebuilds the request for the mock target
        val rebuilt = KvCodec.decode(transport.open(prepared, "prepared:${c.id}"))
        check(rebuilt.headers == c.headers && rebuilt.query == c.query && rebuilt.bodyB64 == c.bodyB64) {
            "KV rebuild mismatch"
        }
        emit(TestEvent.Step(c.id, "client rebuild", true))

        // 3) mock target answers; response body itself is processing-encrypted
        val plainBody = KvCodec.body(c)
        val encryptedBody = if (plainBody.isEmpty()) plainBody
            else processing.seal(plainBody, "processing:${c.status}")
        val responseKv = KvCodec.withBody(
            rebuilt.copy(kind = "response", status = if (c.kind == "response") c.status else 200),
            encryptedBody,
        )
        emit(TestEvent.Step(c.id, "mock target encrypted response", true))

        // 4) client cannot read the body; KV + seal is the second layer
        val toServer = transport.seal(KvCodec.encode(responseKv), "process-response:${c.id}")
        emit(TestEvent.Step(c.id, "client KV sealed (2nd layer)", true))

        // 5) server double-decrypts, processes, returns KV
        val atServer = KvCodec.decode(transport.open(toServer, "process-response:${c.id}"))
        val decrypted = if (plainBody.isEmpty()) plainBody
            else processing.open(KvCodec.body(atServer), "processing:${atServer.status}")
        check(decrypted.contentEquals(plainBody)) { "processing decrypt mismatch" }
        val processed = KvCodec.withBody(
            atServer.copy(headers = atServer.headers + ("X-Processed" to "demo")),
            decrypted,
        )
        val back = transport.seal(KvCodec.encode(processed), "processed:${c.id}")
        emit(TestEvent.Step(c.id, "server double-decrypt + process", true))

        // 6) client extracts the already-decrypted processed response
        val extracted = KvCodec.decode(transport.open(back, "processed:${c.id}"))
        check(KvCodec.body(extracted).contentEquals(plainBody)) { "extracted body mismatch" }
        check(extracted.headers.last() == ("X-Processed" to "demo")) { "processed header missing" }
        emit(TestEvent.Step(c.id, "client extract plaintext", true))
        return true
    }
}
