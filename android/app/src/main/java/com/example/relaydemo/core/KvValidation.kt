package com.example.relaydemo.core

/** Mirror of relay-sdk-core weird-http validation rules. */
object KvValidation {
    private val token = Regex("^[!#\$%&'*+\\-.^_`|~0-9A-Za-z]+$")
    private val framing = setOf("content-length", "transfer-encoding")

    fun validate(c: WeirdCase) {
        if (c.kind == "request") {
            require(token.matches(c.method)) { "bad method token" }
            validatePath(c.path)
        } else {
            require(c.status in 200..599) { "status ${c.status} not final" }
            require(!(c.status in setOf(204, 304) && c.bodyB64.isNotEmpty())) { "${c.status} must not carry body" }
        }
        for ((name, value) in c.headers) {
            require(token.matches(name)) { "bad header name" }
            checkValue(value)
            require(name.lowercase() !in framing) { "framing header from KV not allowed" }
        }
        for ((k, v) in c.query) for (s in listOf(k, v))
            require(s.none { it == '\r' || it == '\n' || it == '\u0000' }) { "CR/LF/NUL in query" }
    }

    private fun checkValue(v: String) {
        require(!v.startsWith(" ") && !v.startsWith("\t")) { "obs-fold/leading whitespace" }
        for (ch in v) {
            val o = ch.code
            require(o != 0x0d && o != 0x0a && o != 0x00) { "CR/LF/NUL in value" }
            require(!(o < 0x20 && ch != '\t')) { "control char" }
            require(o != 0x7f) { "DEL in value" }
            require(o <= 0xff) { "non-latin-1 must be encoded" }
        }
    }

    private fun validatePath(path: String) {
        require(path.startsWith("/")) { "path must start with /" }
        for (ch in path) require(ch.code in 0x21..0x7e) { "path char must be percent-encoded" }
        var i = 0
        while (i < path.length) {
            if (path[i] == '%') {
                require(path.substring(i, minOf(i + 3, path.length)).matches(Regex("%[0-9A-Fa-f]{2}"))) {
                    "malformed percent-encoding"
                }
                i += 3
            } else i++
        }
    }
}
