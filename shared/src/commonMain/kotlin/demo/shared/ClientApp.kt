package demo.shared

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import demo.core.ClientFlow
import demo.core.FlowStep
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Client demo UI: plain request in, decrypted respond out, step by step. */
@Composable
fun ClientApp() {
    var plain by remember { mutableStateOf("{\"action\":\"ping\",\"amount\":100}") }
    var serverUrl by remember { mutableStateOf("http://127.0.0.1:8791") }
    var postUrl by remember { mutableStateOf("http://127.0.0.1:8791/mock-api/echo") }
    var busy by remember { mutableStateOf(false) }
    val steps = remember { mutableStateListOf<FlowStep>() }
    val scope = rememberCoroutineScope()
    MaterialTheme {
        Column(Modifier.fillMaxSize().padding(16.dp),
               verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Relay Demo Client（CMP+KMP）", style = MaterialTheme.typography.headlineSmall)
            Text("明碼 request → server 用它 UI 設定的 key 加密 → 自動打出密文到 post URL" +
                 "（預設 mock，可改成你的內部網址）→ 加密 respond 拋回 server 解密 → 顯示明碼 respond。" +
                 "Android 模擬器連 host 請把 127.0.0.1 改 10.0.2.2。")
            OutlinedTextField(plain, { plain = it }, label = { Text("明碼 request") },
                modifier = Modifier.fillMaxWidth())
            OutlinedTextField(serverUrl, { serverUrl = it }, label = { Text("Server demo URL") },
                modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(postUrl, { postUrl = it },
                label = { Text("Post URL（自動打出密文的位置，可改內部網址）") },
                modifier = Modifier.fillMaxWidth(), singleLine = true)
            Button(enabled = !busy, onClick = {
                steps.clear(); busy = true
                scope.launch {
                    withContext(Dispatchers.Default) {
                        ClientFlow.run(plain, serverUrl, postUrl) { step -> steps.add(step) }
                    }
                    busy = false
                }
            }) { Text(if (busy) "執行中…" else "送出明碼 request（自動跑完整流程）") }
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(steps) { step ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(10.dp)) {
                            Text((if (step.ok) "✓ " else "✗ ") + step.title)
                            if (step.payload.isNotEmpty()) Text(step.payload)
                        }
                    }
                }
            }
        }
    }
}
