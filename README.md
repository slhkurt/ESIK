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


## Google Play News & Magazine policy readiness

- Android no longer inserts fictional offline sample stories into the public news feed. Previously cached sample rows are removed at startup and before refresh.
- RSS items without a verifiable publication/update timestamp are rejected; ingestion time is never substituted as a publication date.
- Empty article bodies, missing publisher names, invalid source URLs, expired items and future-dated records are rejected.
- Each public article carries its original publisher, source URL, publication timestamp and author name when the RSS publisher supplies one. The Android detail screen displays the publication date, publisher and available byline.
- The current-events feed uses a seven-day retention window, stricter than the Play policy's 30-day maximum for current news. The RSS pipeline is scheduled every 15 minutes, subject to enabled GitHub Actions and configured secrets.

### Public publisher information pages

The `public-site/` directory is deployed by `.github/workflows/deploy-public-pages.yml`. In repository Settings > Pages, choose **GitHub Actions** as the build and deployment source. Then open Actions > Deploy EŞİK public information pages > Run workflow. After a successful deployment, verify:

- `https://slhkurt.github.io/ESIK/contact.html`
- `https://slhkurt.github.io/ESIK/privacy.html`

If GitHub Pages has not yet been enabled, the in-app fallback points to the existing public repository page at `https://github.com/slhkurt/ESIK/blob/main/contact.html`. Use either URL in Play Console only after confirming that it opens publicly and shows the current publisher email.

### Backend tests

Run from `ESIK/backend/`:

```bash
python -m pip install -r requirements.txt
python -m py_compile scraper_ai.py
python -m pytest -q
```

Do not publish a new Android App Bundle until Android/backend CI passes, public pages are verified, and the live RSS-to-Firestore pipeline is confirmed.
