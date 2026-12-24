package com.example.relaydemo.core

data class WeirdCase(
    val id: String, val category: String, val kind: String, val expect: String,
    val method: String, val path: String, val status: Int,
    val headers: List<Pair<String, String>>, val query: List<Pair<String, String>>,
    val bodyB64: String,
)

sealed interface TestEvent {
    data class Session(val state: String) : TestEvent
    data class Step(val caseId: String, val stage: String, val ok: Boolean, val detail: String = "") : TestEvent
    data class CaseDone(val caseId: String, val passed: Boolean, val detail: String = "") : TestEvent
    data class Finished(val passed: Int, val total: Int) : TestEvent
}
