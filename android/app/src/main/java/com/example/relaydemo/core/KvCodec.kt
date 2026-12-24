package com.example.relaydemo.core

import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject

/** KV pair-array encode/decode: preserves duplicate keys and order. */
object KvCodec {
    fun encode(c: WeirdCase): ByteArray {
        val o = JSONObject()
        o.put("id", c.id); o.put("kind", c.kind); o.put("method", c.method)
        o.put("path", c.path); o.put("status", c.status); o.put("body_b64", c.bodyB64)
        o.put("headers", pairs(c.headers)); o.put("query", pairs(c.query))
        return o.toString().toByteArray(Charsets.UTF_8)
    }

    fun decode(bytes: ByteArray): WeirdCase {
        val o = JSONObject(String(bytes, Charsets.UTF_8))
        return WeirdCase(
            o.getString("id"), "", o.getString("kind"), "",
            o.getString("method"), o.getString("path"), o.getInt("status"),
            unpairs(o.getJSONArray("headers")), unpairs(o.getJSONArray("query")),
            o.getString("body_b64"),
        )
    }

    fun body(c: WeirdCase): ByteArray =
        if (c.bodyB64.isEmpty()) ByteArray(0) else Base64.decode(c.bodyB64, Base64.DEFAULT)

    fun withBody(c: WeirdCase, body: ByteArray): WeirdCase =
        c.copy(bodyB64 = if (body.isEmpty()) "" else Base64.encodeToString(body, Base64.NO_WRAP))

    private fun pairs(p: List<Pair<String, String>>): JSONArray {
        val a = JSONArray()
        for ((k, v) in p) a.put(JSONArray().put(k).put(v))
        return a
    }

    private fun unpairs(a: JSONArray): List<Pair<String, String>> =
        (0 until a.length()).map { val p = a.getJSONArray(it); p.getString(0) to p.getString(1) }
}
