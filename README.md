# EŞİK

Ücretsiz, açık kaynak kütüphanelerle geliştirilen AI destekli haber uygulaması.

- Android: `ESIK/android/`
- Python: `ESIK/backend/`
- GitHub Actions: `.github/workflows/esik_fetch_news.yml` (repo root; GitHub yalnızca bu konumu otomatik keşfeder)

Secrets: `GEMINI_API_KEY`, `FIREBASE_SERVICE_ACCOUNT_JSON`. Bu değerleri repoya yazmayın.

Backend testleri: `python -m pip install -r ESIK/backend/requirements.txt && python -m pytest ESIK/backend/test_scraper_logic.py -q`.

Her haber, olay zaman çizelgesi ve yorum 604800000 ms sonra sona erer. Firestore TTL için `expiresAt` alanı etkinleştirilmelidir.

## Firebase / Firestore deployment

1. Firebase Console'da Authentication > Sign-in method bölümünden Anonymous girişini etkinleştirin.
2. Firestore Database oluşturun.
3. Repository kökünde Firebase CLI ile `firebase deploy --only firestore` komutunu çalıştırın. Bu işlem `firestore.rules` ve `firestore.indexes.json` dosyalarını yayımlar.
4. GitHub Actions Secrets bölümüne `GEMINI_API_KEY` ve `FIREBASE_SERVICE_ACCOUNT_JSON` ekleyin. İkinci değer, Firestore yazma yetkisi olan servis hesabının JSON içeriğidir; repoya veya Android uygulamasına koymayın.
5. Actions Variables bölümünde isteğe bağlı `ESIK_RSS_FEEDS_JSON` değişkenini JSON feed listesi olarak tanımlayın. Tanımlanmazsa backend içindeki varsayılan RSS listesi kullanılır.
6. Android için Firebase Android uygulaması `com.esik.app` kimliğiyle kaydedilmeli ve `ESIK/android/app/google-services.json` dosyası yerel build ortamına eklenmelidir. Bu dosyayı Git'e göndermeyin.
7. Gemini proxy adresi Android Gradle özelliği `esikGeminiProxyUrl` ile verilmelidir. Proxy, Firebase ID token doğrulaması yapar.

Firestore haber belgeleri `news_articles` koleksiyonuna yazılır. Android istemcisi aynı koleksiyondan `title`, `summary`, `category`, `sourceName`, `sourceUrl`, `sourceComparisonNote`, `verifiedSourceCount`, `storyClusterId`, `countryCode`, `country`, `region`, `city`, `publishedAtEpochMillis` ve `expiresAtEpochMillis` alanlarını okur. Yorumlar `news_comments`, kullanıcı bildirimleri `user_reports` koleksiyonundadır.

Güvenlik kuralları istemci haber yazımını kapatır; haberler yalnızca güvenilir backend servis hesabı tarafından yazılır. Yorum ve bildirim oluşturma işlemleri oturum UID'siyle sınırlandırılır. Kuralları yayımlamadan gerçek kullanıcı verisiyle canlıya çıkmayın.


## Gemini proxy deployment

Backend proxy dosyası `ESIK/backend/gemini_proxy.py` içindeki `gemini_proxy` HTTP giriş noktasını kullanır. Google Cloud Functions (2. nesil) için repository kökünden aşağıdaki komutla dağıtılabilir; dağıtım projesi, bölge, servis hesabı ve Secret Manager secret'ı önceden hazırlanmalıdır:

```bash
gcloud functions deploy gemini-proxy \
  --gen2 --runtime=python312 --region=europe-west1 \
  --source=ESIK/backend --entry-point=gemini_proxy \
  --trigger-http --allow-unauthenticated \
  --set-secrets=GEMINI_API_KEY=GEMINI_API_KEY:latest \
  --set-env-vars=GEMINI_MODEL=gemini-2.5-flash
```

HTTP endpoint herkese açık tetikleyici olarak dağıtılır; uygulama her istekte Firebase ID token gönderir ve proxy token'ı sunucu tarafında doğrular. Secret Manager anahtarını hiçbir zaman istemciye veya Git deposuna koymayın. Dağıtım sonrası HTTPS URL'sini Android Gradle özelliği `esikGeminiProxyUrl` olarak verin. Bu komut gerçek Google Cloud dağıtımı yapmaz; yalnızca tekrarlanabilir dağıtım yönergesidir.


## Android release build

The Android app uses package `com.esik.app`, `minSdk 26`, and Android 16 `compileSdk/targetSdk 36`. Current release identity is `versionCode 2` / `versionName 1.0.0`.

From the repository root, build and test with JDK 17 and Android SDK Platform 36:

```bash
cd ESIK
gradle clean testDebugUnitTest lintDebug assembleDebug bundleRelease
```

The release bundle is written to `ESIK/android/app/build/outputs/bundle/release/app-release.aab`. It is not ready for Play upload until it is signed with the dedicated upload key configured through the CI secrets below. For a signed CI build, configure these GitHub Actions secrets:

- `ESIK_UPLOAD_KEYSTORE_BASE64`
- `ESIK_UPLOAD_KEYSTORE_PASSWORD`
- `ESIK_UPLOAD_KEY_ALIAS`
- `ESIK_UPLOAD_KEY_PASSWORD`

Never commit the keystore or its passwords. Keep a secure backup of the upload key.

## Store and policy documents

- [Privacy policy](PRIVACY.md)
- [Terms and community rules](TERMS.md)
- [Account deletion instructions](DELETE_ACCOUNT.md)
- [Turkish Play Store listing draft](ESIK/docs/PLAY_STORE_LISTING_TR.md)
- [External production blockers](ESIK/docs/RELEASE_BLOCKERS.md)
- [Architecture](ESIK/docs/ARCHITECTURE.md)

A successful CI build does not mean Firebase, Gemini, AdMob, UMP, FCM or Play Console production configuration has been completed. See the release blockers document before submitting to Play.
