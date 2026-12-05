# EŞİK ADIM 3 — Uygulama ve doğrulama

## Eklenen Android modülleri

- `data/preferences/UserPreferencesStore.kt`: DataStore tercihleri, ortak lokasyon, tema, veri tasarrufu, günlük özet saati, en fazla sekiz takip anahtar kelimesi, engellenen kullanıcılar, yorum kuralları, haftalık özet, favori radyo kimlikleri ve hesap silme sonrası yerel veri temizliği.
- `domain/RecommendationEngine.kt`: kartta kalma, detay okuma, sesli dinleme, bülten, beğeni, favori, anahtar kelime, paylaşım ve yorum sinyallerini yerel olarak puanlar; TF-IDF ve cosine similarity benzeri içerik yakınlığı ile sıralama yapar.
- `data/repository/NewsAssistantRepository.kt`: yalnızca son yedi günlük Room haberlerinden konum öncelikli bağlam kurar; dört hazır soru sağlar; haber kimliklerini döndürür ve AI servisi yoksa yerel özet sunar.
- `data/repository/RadioRepository.kt`: Radio Browser haber etiketli ve ülke bazlı uç noktalarını kullanır; hata halinde seed istasyonlarını sunar; favorileri DataStore'da tutar.
- `service/EsikAudioService.kt` ve `audio/NewsTtsManager.kt`: Media3 MediaSession arka plan radyo oynatımı ve Android TTS haber/bülten okuması.
- `worker/DailySummaryWorker.kt`: seçilen saat için WorkManager bildirimi ve Glance widget yenilemesi.
- `ads/AdManager.kt`: UMP rıza akışı ve Google'ın test reklam birimi kimlikleri.
- `share/ShareManager.kt`: metin paylaşımı, panoya kopyalama, WhatsApp/Telegram/SMS hedefleri, 1080×1920 haber kartı ve Instagram Hikâyeler paylaşım intent'i.
- `ui/screen/AiBriefingScreen.kt` ve `NewsDetailScreen.kt`: bildirim ve haber deep link hedefleri.

## Gemini güvenliği ve sunucu proxy kurulumu

Android APK içine Gemini API anahtarı konulmaz. `backend/gemini_proxy.py` Cloud Functions/Cloud Run Functions HTTP giriş noktasıdır. Firebase ID token doğrulaması yapar, istek boyutunu sınırlar ve Gemini anahtarını yalnızca sunucu ortamından okur. Android uygulaması Firebase Anonymous Authentication ile ID token alır ve proxy'ye `Authorization: Bearer` başlığıyla gönderir.

Firebase Console'da Authentication → Sign-in method → Anonymous yöntemini etkinleştir ve Android uygulamasına ait `google-services.json` dosyasını `ESIK/android/app/` dizinine ekle. Dosya Git'e eklenmemelidir. Gradle Google Services eklentisini yalnızca bu dosya mevcutsa uygular. Firebase başlatılamazsa AI asistanı yerel haber özetine döner.

Gemini model kimliği sunucuda `GEMINI_MODEL` ile değiştirilebilir; varsayılan model `gemini-3.5-flash-lite` olarak ayarlanmıştır. Gemini API anahtarını Secret Manager'a kaydet:

```bash
gcloud secrets create gemini-api-key --replication-policy=automatic
gcloud secrets versions add gemini-api-key --data-file=gemini-api-key.txt
```

Functions Framework giriş noktasını dağıt:

```bash
gcloud functions deploy esik-gemini-proxy \
  --gen2 \
  --runtime=python312 \
  --region=europe-west1 \
  --source=ESIK/backend \
  --entry-point=gemini_proxy \
  --trigger-http \
  --allow-unauthenticated \
  --set-secrets=GEMINI_API_KEY=gemini-api-key:latest \
  --set-env-vars=GEMINI_MODEL=gemini-3.5-flash-lite
```

HTTP erişimi platform seviyesinde açık görünse de işlev her POST isteğinde Firebase ID token doğrular. Üretim dağıtımında çağıran servis hesabına en az ayrıcalık verilmeli ve Firebase projesinin kullanım limitleri izlenmelidir. Dağıtım URL'sini Gradle özelliği olarak ver:

```properties
esikGeminiProxyUrl=https://YOUR_DEPLOYED_FUNCTION_URL
```

Derleme örneği:

```bash
gradle -PesikGeminiProxyUrl=https://YOUR_DEPLOYED_FUNCTION_URL testDebugUnitTest compileDebugKotlin --warning-mode all
```

Proxy URL'si boşsa veya Firebase oturumu alınamazsa asistan yalnızca son 7 günlük yerel Room verisinden yedek özet üretir.

## Yerel doğrulama

Depoda Gradle Wrapper dosyaları bulunmuyorsa önce:

```bash
gradle wrapper --gradle-version 9.3.1
```

Ardından:

```bash
./gradlew testDebugUnitTest compileDebugKotlin --warning-mode all
```

## Git akışı

ADIM 1 ve ADIM 2 PR kayıtları main üzerinde gerçekten birleştirilmiş değilse ADIM 3 dalı, ADIM 2 dalından türetilir:

```bash
git fetch origin
git checkout feat/esik-step2-theme-models-room
git pull --ff-only origin feat/esik-step2-theme-models-room
git checkout -b feat/esik-step3-ai-audio-share-ads
git add .
git commit -m "feat(esik): implement Step 3 preferences AI audio ads and sharing"
git push -u origin feat/esik-step3-ai-audio-share-ads
```

PR #1 ve PR #2 main'e birleştirildikten ve ADIM 3 CI başarılı olduktan sonra ADIM 3 PR hedefi main yapılır. Yerel birleştirme gerekiyorsa:

```bash
git checkout main
git pull --ff-only origin main
git merge --no-ff feat/esik-step3-ai-audio-share-ads
git push origin main
```

Birleştirmeden sonra testler yeniden çalıştırılır:

```bash
./gradlew testDebugUnitTest compileDebugKotlin --warning-mode all
```

Başarılı test ve Kotlin derlemesi görülmeden birleştirme tamamlanmış kabul edilmez.