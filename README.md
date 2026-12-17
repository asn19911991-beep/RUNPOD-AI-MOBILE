# RUNPOD AI MOBILE

Android için Kotlin + Jetpack Compose başlangıç projesi. Mevcut RunPod worker deposundan ayrıdır.

## APK oluşturma
Android Studio'da projeyi açıp Gradle eşitlemesini tamamlayın. JDK 17 ve Android SDK 35 gerekir.
```bash
gradle assembleDebug
```
APK: `app/build/outputs/apk/debug/app-debug.apk`

## Ücretsiz GPU notu
- Kaggle GPU, kota ve oturum süresi sınırlı notebook kaynağıdır; sürekli açık HTTP API değildir.
- Hugging Face ZeroGPU yalnızca desteklenen Space'lerde ve ücretsiz kota sınırları içinde kullanılabilir.
- Uygulama, yapılandırdığınız HTTPS bağlantı servisine `{"prompt":"..."}` gönderir. Henüz hazır bir Kaggle/ZeroGPU API adresi içermez.
- Ücretli RunPod entegrasyonu yoktur.

## Güvenlik
API anahtarlarını APK içine koymayın. Kimlik doğrulamayı HTTPS ara servisinde yapın ve anahtarları sunucu tarafında ortam değişkenlerinde saklayın.
