package demo.shared

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import demo.core.ClientFlow
import demo.core.FlowStep
import demo.core.Scenarios
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Client demo: pick a common/weird app scenario, run the full flow. */
@Composable
fun ClientApp() {
    var plain by remember { mutableStateOf(Scenarios.all[0].plain) }
    var note by remember { mutableStateOf(Scenarios.all[0].note) }
    var clientId by remember { mutableStateOf("demo-client-1") }
    var serverUrl by remember { mutableStateOf("http://127.0.0.1:8791") }
    var postUrl by remember { mutableStateOf("http://127.0.0.1:8791/mock-api/echo") }
    var busy by remember { mutableStateOf(false) }
    val steps = remember { mutableStateListOf<FlowStep>() }
    val scope = rememberCoroutineScope()
    MaterialTheme {
        Column(Modifier.fillMaxSize().padding(16.dp),
               verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Relay Demo Client（CMP+KMP）", style = MaterialTheme.typography.headlineSmall)
            Text("常見 app 流程與怪異 request/respond 場景：明碼（如登入帳密）→ server-sdk 用該 client 的 key 加密" +
                 " → client-sdk 自動 post 密文（預設 mock，可改內部網址）→ 加密 respond → server-sdk 解密（demo-server Debug 可看）→ 解密結果給 client-sdk，demo-client 看到解密 body 內的 access_token。先在 server UI 新增同名 client_id 並設定 key。")
            Row(Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Scenarios.all.forEach { scenario ->
                    AssistChip(onClick = { plain = scenario.plain; note = scenario.note },
                        label = { Text(scenario.name) })
                }
            }
            Text(note)
            OutlinedTextField(plain, { plain = it }, label = { Text("明碼 request（可改）") },
                modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(clientId, { clientId = it }, label = { Text("client_id") },
                    singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(serverUrl, { serverUrl = it }, label = { Text("Server demo URL") },
                    singleLine = true, modifier = Modifier.weight(1f))
            }
            OutlinedTextField(postUrl, { postUrl = it },
                label = { Text("Post URL（自動打出密文的位置，可改內部網址）") },
                modifier = Modifier.fillMaxWidth(), singleLine = true)
            Text("Android 模擬器連 host 把 127.0.0.1 改 10.0.2.2；真機改 server 機器 IP。")
            Button(enabled = !busy, onClick = {
                steps.clear(); busy = true
                scope.launch {
                    withContext(Dispatchers.Default) {
                        ClientFlow.run(plain, clientId.trim(), serverUrl, postUrl) { steps.add(it) }
                    }
                    busy = false
                }
            }) { Text(if (busy) "執行中…" else "送出（自動跑完整流程）") }
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(steps.toList()) { step ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(10.dp)) {
                            Text((if (step.ok) "\u2713 " else "\u2717 ") + step.title)
                            if (step.payload.isNotEmpty()) Text(step.payload)
                        }
                    }
                }
            }
        }
    }
}
