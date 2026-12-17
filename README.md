# RUNPOD AI MOBILE

Android için Kotlin + Jetpack Compose uygulaması. Ücretli RunPod GPU entegrasyonu içermez.

## Sağlayıcılar

### Hugging Face ZeroGPU
- Uygulamada sağlayıcı olarak Hugging Face ZeroGPU seçin.
- Herkese açık, Gradio API destekli bir Space'in HTTPS adresini girin.
- Space'in API bölümündeki fonksiyon adını girin (ör. `chat` veya `predict`).
- İstek, Gradio'nun `/gradio_api/call/{api_name}` uç noktasına tek metin girdisi olarak gönderilir.
- Space'in giriş şeması tek metin girdisiyle uyumlu olmalıdır. Özel/gizli Space kimlik doğrulaması bu sürümde desteklenmez.

### Kaggle
- Uygulamada Kaggle'ı seçin.
- Çalışır durumdaki notebook'unuzun HTTPS API adresini girin.
- API, `POST` ile `{"prompt":"..."}` JSON gövdesini kabul etmelidir.
- Notebook oturumları ve GPU kotaları sınırlıdır. Oturum durduğunda bağlantı da durur.

## APK oluşturma

Android Studio'da projeyi açıp Gradle eşitlemesini tamamlayın. JDK 17 ve Android SDK 35 gerekir.

```bash
gradle assembleDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`

## Güvenlik

- APK içine gizli API anahtarı veya parola gömmeyin.
- Yalnızca güvendiğiniz HTTPS Space/API adreslerini kullanın.
- Bu uygulama bir bağlantı istemcisidir; kendi başına GPU sağlamaz.
