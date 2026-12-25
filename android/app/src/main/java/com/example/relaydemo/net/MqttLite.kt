package com.example.relaydemo.net

import java.io.DataInputStream
import java.io.OutputStream
import java.net.Socket
import javax.net.ssl.SSLSocketFactory
import kotlin.concurrent.thread

/** Minimal MQTT 3.1.1 QoS0 client over TLS (demo; SDK built-in init broker). */
class MqttLite(private val host: String, private val port: Int, private val clientId: String) {
    @Volatile var onMessage: ((String, String) -> Unit)? = null
    private var socket: Socket? = null
    private var out: OutputStream? = null
    @Volatile private var open = false

    fun connect() {
        val s = SSLSocketFactory.getDefault().createSocket(host, port) as Socket
        s.soTimeout = 30000
        socket = s; out = s.getOutputStream(); open = true
        send(0x10, utf8("MQTT") + byteArrayOf(4, 0x02, 0, 60) + utf8(clientId))
        thread(isDaemon = true) { readLoop(DataInputStream(s.getInputStream())) }
        thread(isDaemon = true) { while (open) { Thread.sleep(25000); runCatching { send(0xC0, ByteArray(0)) } } }
    }

    fun subscribe(topic: String) = send(0x82, byteArrayOf(0, 1) + utf8(topic) + byteArrayOf(0))
    fun publish(topic: String, payload: String) =
        send(0x30, utf8(topic) + payload.toByteArray(Charsets.UTF_8))
    fun close() { open = false; runCatching { send(0xE0, ByteArray(0)) }; runCatching { socket?.close() } }

    @Synchronized private fun send(type: Int, body: ByteArray) {
        val o = out ?: return
        o.write(type); o.write(varint(body.size)); o.write(body); o.flush()
    }

    private fun readLoop(input: DataInputStream) {
        try {
            while (open) {
                val type = input.read(); if (type < 0) break
                var len = 0; var shift = 0
                while (true) { val b = input.read(); len = len or ((b and 127) shl shift); shift += 7; if (b and 128 == 0) break }
                val body = ByteArray(len); input.readFully(body)
                if (type shr 4 == 3 && len >= 2) {
                    val tl = ((body[0].toInt() and 255) shl 8) or (body[1].toInt() and 255)
                    val topic = String(body, 2, tl, Charsets.UTF_8)
                    val payload = String(body, 2 + tl, len - 2 - tl, Charsets.UTF_8)
                    onMessage?.invoke(topic, payload)
                }
            }
        } catch (_: Exception) { /* closed/timeout */ }
    }

    private fun utf8(s: String): ByteArray {
        val b = s.toByteArray(Charsets.UTF_8)
        return byteArrayOf((b.size shr 8).toByte(), b.size.toByte()) + b
    }
    private fun varint(n0: Int): ByteArray {
        var n = n0; val out = mutableListOf<Byte>()
        do { var b = n % 128; n /= 128; if (n > 0) b = b or 128; out.add(b.toByte()) } while (n > 0)
        return out.toByteArray()
    }
}
