package com.example.relaydemo

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.relaydemo.core.TestEvent
import com.example.relaydemo.core.WeirdCases
import com.example.relaydemo.core.WeirdTestRunner
import com.example.relaydemo.net.KeyFlow
import com.example.relaydemo.net.MatchFlow
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val autostart = intent?.getBooleanExtra("autostart", false) == true
        setContent { MaterialTheme { Surface(Modifier.fillMaxSize()) { DemoScreen(autostart) } } }
    }
}

@Composable
fun DemoScreen(autostart: Boolean) {
    var session by remember { mutableStateOf("idle") }
    var running by remember { mutableStateOf(false) }
    var done by remember { mutableIntStateOf(0) }
    var passed by remember { mutableIntStateOf(0) }
    var summary by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("client") }
    var identity by remember { mutableStateOf("demo-" + "buyer-1") }
    var code by remember { mutableStateOf("") }
    var waiting by remember { mutableStateOf(false) }
    var plainReq by remember { mutableStateOf(KeyFlow.DEFAULT_PLAIN) }
    var serverUrl by remember { mutableStateOf(KeyFlow.DEFAULT_SERVER_URL) }
    var postUrl by remember { mutableStateOf(KeyFlow.DEFAULT_POST_URL) }
    var keyRunning by remember { mutableStateOf(false) }
    val lines = remember { mutableStateListOf<String>() }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val total = WeirdCases.all.size

    fun start() {
        if (running) return
        running = true; done = 0; passed = 0; summary = ""; lines.clear()
        scope.launch {
            WeirdTestRunner().run().collect { event ->
                when (event) {
                    is TestEvent.Session -> session = event.state
                    is TestEvent.Step ->
                        lines.add("${if (event.ok) "✓" else "✗"} ${event.caseId} ${event.stage} ${event.detail}")
                    is TestEvent.CaseDone -> {
                        done++; if (event.passed) passed++
                        lines.add("${if (event.passed) "PASS" else "FAIL"} ${event.caseId} (${event.detail})")
                    }
                    is TestEvent.Finished -> {
                        summary = "RESULT ${event.passed}/${event.total} " +
                            if (event.passed == event.total) "PASS" else "FAIL"
                        Log.i("RELAY_DEMO_RESULT", summary)
                        running = false
                    }
                }
            }
        }
    }

    fun runFlow(flow: kotlinx.coroutines.flow.Flow<String>) {
        if (waiting) return
        waiting = true; session = "waiting match"
        scope.launch {
            runCatching { flow.collect { line -> lines.add(line); session = line } }
                .onFailure { lines.add("ERROR " + (it.message ?: it.toString())) }
            waiting = false
        }
    }
    LaunchedEffect(autostart) { if (autostart) start() }
    LaunchedEffect(lines.size) { if (lines.isNotEmpty()) listState.animateScrollToItem(lines.lastIndex) }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Relay SDK Demo", style = MaterialTheme.typography.headlineMedium)
        Text("Session: $session")
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Button(onClick = { role = "client"; identity = "demo-" + "buyer-1" }, enabled = !waiting) { Text("買方 client") }
            Button(onClick = { role = "server"; identity = "seller-" + "8f2" }, enabled = !waiting) { Text("賣方 server") }
        }
        OutlinedTextField(identity, { identity = it }, label = { Text("SDK 身分（與商城相同）") },
            modifier = Modifier.fillMaxWidth())
        Button(onClick = { runFlow(MatchFlow().waitForMatch(identity.trim(), role)) },
            enabled = !waiting, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Text(if (waiting) "等待媒合中…" else "開始等待媒合（SDK 內建 init）")
        }
        Row(Modifier.fillMaxWidth()) {
            OutlinedTextField(code, { code = it }, label = { Text("輔助配對碼") },
                modifier = Modifier.weight(1f))
            Button(onClick = { runFlow(MatchFlow().claimByCode(code.trim())) }, enabled = !waiting) {
                Text("領取")
            }
        }
        Text("Key 加密流程（server UI 先設 key）",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = 10.dp))
        OutlinedTextField(plainReq, { plainReq = it }, label = { Text("明碼 request") },
            modifier = Modifier.fillMaxWidth())
        OutlinedTextField(serverUrl, { serverUrl = it },
            label = { Text("Server demo URL（加密/解密端）") },
            modifier = Modifier.fillMaxWidth())
        OutlinedTextField(postUrl, { postUrl = it },
            label = { Text("Post URL（密文打出目標，實測改內部網址）") },
            modifier = Modifier.fillMaxWidth())
        Button(onClick = {
            if (!keyRunning) {
                keyRunning = true
                scope.launch {
                    runCatching {
                        KeyFlow.run(plainReq, serverUrl, postUrl)
                            .collect { line -> lines.add(line) }
                    }.onFailure { lines.add("ERROR " + (it.message ?: it.toString())) }
                    keyRunning = false
                }
            }
        }, enabled = !keyRunning, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Text(if (keyRunning) "執行中…" else "送出明碼 request（加密→打出→解密）")
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            Button(onClick = { start() }, enabled = !running) {
                Text(if (running) "Testing…" else "開始怪異 request/response 測試")
            }
            Text("  $passed/$done of $total", Modifier.padding(top = 12.dp))
        }
        LinearProgressIndicator(
            progress = { if (total == 0) 0f else done.toFloat() / total },
            modifier = Modifier.fillMaxWidth(),
        )
        if (summary.isNotEmpty()) {
            Text(
                summary,
                color = if (summary.endsWith("PASS")) Color(0xFF1B7A2E) else Color.Red,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(vertical = 8.dp),
            )
        }
        LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
            items(lines) { line ->
                Text(line, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
