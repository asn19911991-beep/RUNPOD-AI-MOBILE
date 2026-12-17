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
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { RunPodAiApp() }
    }
}

private enum class GpuProvider(val title: String) {
    HUGGING_FACE("Hugging Face ZeroGPU"),
    KAGGLE("Kaggle")
}

@Composable
fun RunPodAiApp() {
    var provider by remember { mutableStateOf(GpuProvider.HUGGING_FACE) }
    var backendUrl by remember { mutableStateOf("") }
    var apiName by remember { mutableStateOf("chat") }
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
                        Text("GPU sağlayıcısı", style = MaterialTheme.typography.titleMedium)
                        GpuProvider.entries.forEach { item ->
                            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                RadioButton(selected = provider == item, onClick = { provider = item })
                                Text(item.title)
                            }
                        }
                        Text(
                            if (provider == GpuProvider.HUGGING_FACE)
                                "Herkese açık Gradio tabanlı ZeroGPU Space adresi gerekir. Ücretsiz kota ve Space durumuna bağlıdır."
                            else
                                "Çalışır durumdaki Kaggle notebook'unun HTTPS API adresi gerekir. Notebook oturumu kapanırsa bağlantı kesilir.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                OutlinedTextField(
                    value = backendUrl, onValueChange = { backendUrl = it },
                    label = { Text(if (provider == GpuProvider.HUGGING_FACE) "Hugging Face Space adresi" else "Kaggle HTTPS API adresi") },
                    placeholder = { Text(if (provider == GpuProvider.HUGGING_FACE) "https://kullanici-adi-space-adi.hf.space" else "https://...") },
                    modifier = Modifier.fillMaxWidth(), singleLine = true
                )

                if (provider == GpuProvider.HUGGING_FACE) {
                    OutlinedTextField(
                        value = apiName, onValueChange = { apiName = it.trim().replace("/", "") },
                        label = { Text("Gradio API adı") },
                        supportingText = { Text("Space'in API bölümündeki fonksiyon adı; örnek: chat veya predict") },
                        modifier = Modifier.fillMaxWidth(), singleLine = true
                    )
                }

                OutlinedTextField(
                    value = prompt, onValueChange = { prompt = it },
                    label = { Text("Mesaj") }, modifier = Modifier.fillMaxWidth(), minLines = 3
                )

                Button(
                    enabled = !busy && prompt.isNotBlank() && backendUrl.startsWith("https://") &&
                        (provider == GpuProvider.KAGGLE || apiName.isNotBlank()),
                    onClick = {
                        busy = true
                        output = "Bağlanılıyor…"
                        scope.launch {
                            output = if (provider == GpuProvider.HUGGING_FACE) {
                                sendHuggingFacePrompt(backendUrl.trim(), apiName.trim(), prompt.trim())
                            } else {
                                sendKagglePrompt(backendUrl.trim(), prompt.trim())
                            }
                            busy = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (busy) "Bekleyin…" else "Gönder") }

                Text("Durum / yanıt", style = MaterialTheme.typography.titleMedium)
                Card(Modifier.fillMaxWidth()) { Text(output, Modifier.padding(14.dp)) }

                Text(
                    "Güvenlik: APK içine gizli API anahtarı koymayın. Bu sürüm herkese açık HTTPS servisleri içindir; özel Space kimlik doğrulaması otomatik yapılmaz.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

private val httpClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .callTimeout(150, TimeUnit.SECONDS)
        .build()
}

private suspend fun sendKagglePrompt(url: String, prompt: String): String = withContext(Dispatchers.IO) {
    try {
        val json = JSONObject().put("prompt", prompt).toString()
        val body = json.toRequestBody("application/json; charset=utf-8".toMediaType())
        val request = Request.Builder().url(url).post(body).build()
        httpClient.newCall(request).execute().use { response ->
            val text = response.body?.string().orEmpty()
            if (response.isSuccessful) text.take(8000)
            else "Kaggle API hatası (${response.code}): ${text.take(1000)}"
        }
    } catch (e: Exception) {
        "Kaggle bağlantısı kurulamadı: ${e.message ?: "bilinmeyen hata"}"
    }
}

private suspend fun sendHuggingFacePrompt(spaceUrl: String, apiName: String, prompt: String): String =
    withContext(Dispatchers.IO) {
        try {
            val base = spaceUrl.trimEnd('/')
            val endpoint = "$base/gradio_api/call/$apiName"
            val payload = JSONObject().put("data", JSONArray().put(prompt)).toString()
            val body = payload.toRequestBody("application/json; charset=utf-8".toMediaType())
            val startRequest = Request.Builder().url(endpoint).post(body).build()

            val eventId = httpClient.newCall(startRequest).execute().use { response ->
                val text = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext "Hugging Face isteği başarısız (${response.code}): ${text.take(1000)}"
                }
                JSONObject(text).optString("event_id").ifBlank {
                    return@withContext "Space event_id döndürmedi. API adını ve Space'in herkese açık olduğunu kontrol edin."
                }
            }

            val resultRequest = Request.Builder()
                .url("$endpoint/$eventId")
                .get()
                .build()

            httpClient.newCall(resultRequest).execute().use { response ->
                val stream = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    "Hugging Face sonuç hatası (${response.code}): ${stream.take(1000)}"
                } else {
                    val dataLine = stream.lineSequence()
                        .lastOrNull { it.startsWith("data:") }
                        ?.removePrefix("data:")?.trim()
                    dataLine ?: stream.take(8000)
                }
            }
        } catch (e: Exception) {
            "Hugging Face bağlantısı kurulamadı: ${e.message ?: "bilinmeyen hata"}. Space URL'sini ve API adını kontrol edin."
        }
    }
