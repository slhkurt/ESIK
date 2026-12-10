# EŞİK — Google Play yayın akışı (yalnızca GitHub)

Bu proje Android Studio kurulmadan GitHub Actions üzerinde derlenebilir. Android Studio veya yerel Android SDK gerekmez.

## Proje kimliği

- Repository: `slhkurt/ESIK`
- Gradle kökü: `ESIK/`
- Android modülü: `ESIK/android/app`
- Application ID: `com.esik.app`
- minSdk: 26
- targetSdk / compileSdk: 36
- JDK: 17
- Gradle: 8.13
- Android Gradle Plugin: 8.13.2

## GitHub Actions iş akışları

- `EŞİK Android CI`: unit test, lint, debug APK ve imzasız AAB ön kontrolü.
- `EŞİK — Shared App QA`: temiz ortamda build ve Pixel 7 / Android 15 açılış testi.
- `EŞİK Signed Android App Bundle`: GitHub Actions Secrets ile imzalı release AAB üretimi.
- `EŞİK — Deploy Firestore Rules and Indexes`: elle ve açık onayla Firestore kuralları/indeksleri dağıtımı.
- `EŞİK News Fetch and AI`: RSS haber toplama ve Gemini özetleme backend'i.

AAB üretimi için Actions > EŞİK Android CI çalıştırması tamamlanınca `esik-unsigned-preflight-aab` artifact'i görülebilir. Bu dosya Play Console'a yüklenemez; yalnızca release derlemesini doğrular.

## Firebase ve backend secret'ları

Repository Settings > Secrets and variables > Actions > New repository secret bölümünde:

| Secret | İçerik |
|---|---|
| `GOOGLE_SERVICES_JSON` | Firebase Android uygulaması `com.esik.app` için indirilen tam google-services.json içeriği |
| `ESIK_GEMINI_PROXY_URL` | Firebase ID token doğrulayan Gemini proxy HTTPS URL'si |
| `GEMINI_API_KEY` | Gemini API anahtarı; yalnızca backend workflow |
| `FIREBASE_SERVICE_ACCOUNT_JSON` | Backend servis hesabı JSON'u; haber toplama ve Firestore deploy için uygun en az yetkiyle |
| `FIREBASE_PROJECT_ID` | Firebase projesinin Project ID değeri; Firestore deploy workflow'u kullanır |

İsteğe bağlı Actions Variable: `ESIK_RSS_FEEDS_JSON` (RSS feed JSON listesi).

Firebase Console'da Anonymous Authentication ve Firestore etkinleştirilmeli. Firestore kurallarını ve indekslerini dağıtmak için Actions > **EŞİK — Deploy Firestore Rules and Indexes** akışını elle başlatın ve onay alanına tam olarak `DEPLOY` yazın. Bu akış yalnızca `firestore.rules` ve `firestore.indexes.json` dosyalarını dağıtır; TTL politikalarını veya Gemini backend'ini dağıtmaz. Ayrıntılar: [Firebase dağıtım rehberi](FIREBASE_FIRESTORE_DEPLOY.md).

## Upload key ve imzalı AAB

İlk Play yüklemesi için bir upload keystore üretmek gerekir. Bu anahtar Android Studio gerektirmez; Mac Terminal'de veya güvenilir bir JDK ortamında oluşturulabilir:

```bash
mkdir -p "$HOME/.esik-android"
keytool -genkeypair -v \
  -keystore "$HOME/.esik-android/esik-upload.jks" \
  -alias esik-upload \
  -keyalg RSA -keysize 4096 -validity 10000
```

Dosyayı ve parolaları parola yöneticisinde saklayın. Keystore'u repoya, sohbete veya e-postaya yüklemeyin.

Base64 oluşturma (macOS):
```bash
base64 < "$HOME/.esik-android/esik-upload.jks" | tr -d '\n' | pbcopy
```

Aşağıdaki repository Actions Secrets değerlerini ekleyin:

- `ANDROID_KEYSTORE_BASE64`
- `ANDROID_KEYSTORE_PASSWORD`
- `ANDROID_KEY_ALIAS` (örneğin `esik-upload`)
- `ANDROID_KEY_PASSWORD`

Ardından Actions > EŞİK Signed Android App Bundle > Run workflow. İlk sürüm için versionCode `1`, versionName `1.0.0`. Sonraki her yüklemede versionCode artırılmalıdır. Başarılı iş akışından `esik-release-aab-v1.0.0` artifact'ini alın.

## Reklam durumu

Mevcut Android arayüzünde reklam yerleşimi bulunmadığı ve kaynakta Google örnek reklam kimlikleri kullanıldığı için yayın hattında reklam SDK'sı ve örnek reklam kimlikleri kaldırılmıştır. Bu sürüm reklamsızdır. Daha sonra reklam eklenirse gerçek AdMob uygulama/reklam birimi kimlikleri, UMP rıza akışı ve Play Console reklam beyanı birlikte yeniden eklenmelidir.

## Play Console ön koşulları

1. Play Console'da uygulamayı `EŞİK`, paket kimliğini `com.esik.app` ile oluşturun.
2. Uygulama ücretsiz/ücretli seçimini ve destek e-postasını belirleyin.
3. Gizlilik politikası URL'sini, Veri güvenliği, hedef kitle, içerik derecelendirmesi, reklam (bu sürüm için hayır) ve uygulama erişimi beyanlarını tamamlayın.
4. Mağaza açıklaması, 512×512 simge, en az gerekli ekran görüntüleri ve grafik varlıkları ekleyin.
5. Önce internal test veya closed test sürümü yükleyin; gerçek cihazlarda giriş, haber akışı, yorum, AI, bildirim, ses ve hesap/veri silmeyi test edin.
6. Play App Signing'i etkinleştirip AAB'yi yükleyin.

Kişisel Play geliştirici hesapları 13 Kasım 2023'ten sonra oluşturulduysa production erişimi için en az 12 tester'ın closed test'e kesintisiz 14 gün katılmış olması gerekir. Bu, gerçek katılımcılarla tamamlanmalıdır; test hesabı/kimlik doğrulama kısıtlarını aşmaya yönelik otomasyon kullanılmamalıdır.

## Yayın öncesi zorunlu manuel doğrulamalar

- Firebase projesi, google-services.json, Firestore rules/indexes ve backend secret'ları doğru mu?
- Gemini proxy canlı HTTPS URL'si ve Secret Manager GEMINI_API_KEY mevcut mu?
- Gizlilik politikası gerçek veri akışını ve saklama sürelerini doğru açıklıyor mu?
- Hesap silme, kullanıcı yorumları ve raporlar canlı Firebase'de doğrulandı mı?
- Gerçek cihaz testleri ve Play Console pre-launch report temiz mi?
- Mağaza ekran görüntüleri gerçek uygulama ekranlarından mı?

GitHub Actions'ın başarılı olması uygulamanın Google tarafından onaylanacağını garanti etmez.
