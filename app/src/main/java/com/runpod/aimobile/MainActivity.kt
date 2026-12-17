package com.runpod.aimobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { RunPodAiApp() }
    }
}

@Composable
fun RunPodAiApp() {
    var backendUrl by remember { mutableStateOf("") }
    var prompt by remember { mutableStateOf("") }
    var output by remember { mutableStateOf("Henüz bir istek gönderilmedi.") }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    MaterialTheme {
        Scaffold { padding ->
            Column(
                Modifier.fillMaxSize().padding(padding).padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("RUNPOD AI MOBILE", style = MaterialTheme.typography.headlineSmall)
                Text("Ücretsiz GPU bağlantı istemcisi", style = MaterialTheme.typography.titleMedium)
                Card {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("GPU sağlayıcıları", style = MaterialTheme.typography.titleMedium)
                        Text("Kaggle: notebook oturumu ve kota gerekir; sürekli API sunucusu değildir.")
                        Text("Hugging Face ZeroGPU: desteklenen Space ve günlük kota gerekir.")
                        Text("Ücretli GPU bağlantısı bu sürümde yoktur.")
                    }
                }
                OutlinedTextField(
                    value = backendUrl, onValueChange = { backendUrl = it },
                    label = { Text("HTTPS bağlantı servisi adresi") },
                    placeholder = { Text("https://sunucunuz.example/api/chat") },
                    modifier = Modifier.fillMaxWidth(), singleLine = true
                )
                OutlinedTextField(
                    value = prompt, onValueChange = { prompt = it },
                    label = { Text("Mesaj") }, modifier = Modifier.fillMaxWidth(), minLines = 3
                )
                Button(
                    enabled = !busy && prompt.isNotBlank() && backendUrl.startsWith("https://"),
                    onClick = {
                        busy = true
                        output = "Bağlanılıyor…"
                        scope.launch {
                            output = sendPrompt(backendUrl.trim(), prompt.trim())
                            busy = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (busy) "Bekleyin…" else "Gönder") }
                Text("Durum / yanıt", style = MaterialTheme.typography.titleMedium)
                Card(Modifier.fillMaxWidth()) { Text(output, Modifier.padding(14.dp)) }
                Text(
                    "Güvenlik: API anahtarını APK içine yazmayın. Kimlik doğrulamayı bağlantı servisinde tutun.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

private suspend fun sendPrompt(url: String, prompt: String): String = withContext(Dispatchers.IO) {
    try {
        val client = OkHttpClient.Builder().callTimeout(60, TimeUnit.SECONDS).build()
        val json = "{\"prompt\":" + quoteJson(prompt) + "}"
        val body = json.toRequestBody("application/json; charset=utf-8".toMediaType())
        val request = Request.Builder().url(url).post(body).build()
        client.newCall(request).execute().use { response ->
            val text = response.body?.string().orEmpty()
            if (response.isSuccessful) text.take(8000)
            else "Sunucu hatası (${response.code}): ${text.take(1000)}"
        }
    } catch (e: Exception) {
        "Bağlantı kurulamadı: ${e.message ?: "bilinmeyen hata"}"
    }
}

private fun quoteJson(value: String): String =
    "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"")
        .replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t") + "\""
