# EŞİK Android release hazırlığı (GitHub + Mac)

Bu doküman ilk Google Play AAB'sini üretmek için kullanılan güvenli akışı açıklar.

## Mevcut proje değerleri

- Android proje dizini: `ESIK/android`
- Gradle proje dizini: `ESIK`
- Application ID: `com.esik.app`
- Minimum API: 26
- Google Play yeni uygulama hedefi: API 36 veya üzeri (yayın tarihinde tekrar doğrulayın)
- JDK: 17
- Gradle: 8.13
- Android Gradle Plugin: 8.13.2

## 1. Mac'te Android Studio ve araçlar

1. Android Studio'yu güncel kararlı sürümle kurun.
2. Android Studio > Settings > Languages & Frameworks > Android SDK bölümünden Android 16 / API 36 platformunu ve Android SDK Build-Tools 36.0.0'ı yükleyin.
3. Android Studio'nun kullandığı JDK 17 olduğundan emin olun.
4. Depoyu Mac'e klonlayın ve `ESIK` dizinini Android Studio'dan açın. Gradle proje kök dizini `ESIK` olmalıdır.

## 2. Firebase yapılandırması

1. Firebase Console'daki Android uygulamasının paket adı tam olarak `com.esik.app` olmalıdır.
2. İlgili projeye ait `google-services.json` dosyasını `ESIK/android/app/google-services.json` konumuna indirin.
3. Bu dosyayı Git'e commit etmeyin. Depoda gizli tutulmalı; GitHub Actions için içeriğini `GOOGLE_SERVICES_JSON` adlı Actions secret olarak ekleyin.
4. README'de belirtilen Firebase Authentication, Firestore ve FCM kurulumlarının tamamlandığını doğrulayın.

## 3. Upload keystore oluşturma (Mac)

İlk Play yüklemesi için upload key oluşturun. Terminal'de:

```bash
mkdir -p "$HOME/.esik-android"
keytool -genkeypair -v \
  -keystore "$HOME/.esik-android/esik-upload.jks" \
  -alias esik-upload \
  -keyalg RSA -keysize 4096 -validity 10000
```

- Güçlü ve benzersiz parola belirleyin; güvenli parola yöneticisine kaydedin.
- Keystore dosyasını ve parolalarını kaybetmeyin. Bunlar olmadan sonraki güncellemeleri imzalamak zorlaşır.
- Keystore'u Git'e, e-postaya veya sohbete yüklemeyin.
- Google Play App Signing kullanıldığında bu anahtar upload key olarak kullanılır; Google dağıtım imza anahtarını yönetir.

## 4. GitHub Actions secrets

GitHub > slhkurt/ESIK > Settings > Secrets and variables > Actions > New repository secret yolunu açın.

Aşağıdaki secret'ları ekleyin:

| Secret adı | Değer |
|---|---|
| `ANDROID_KEYSTORE_BASE64` | Mac'teki JKS dosyasının Base64 içeriği |
| `ANDROID_KEYSTORE_PASSWORD` | Keystore parolası |
| `ANDROID_KEY_ALIAS` | `esik-upload` |
| `ANDROID_KEY_PASSWORD` | Anahtar parolası |
| `GOOGLE_SERVICES_JSON` | Firebase'den indirilen JSON dosyasının tam içeriği |
| `ESIK_GEMINI_PROXY_URL` | Kimlik doğrulamalı Gemini proxy HTTPS adresi |

JKS dosyasını Base64'e çevirmek için Mac Terminal:

```bash
base64 < "$HOME/.esik-android/esik-upload.jks" | tr -d '\\n' | pbcopy
```

Panoya kopyalanan değeri yalnızca `ANDROID_KEYSTORE_BASE64` secret alanına yapıştırın. Base64 şifreleme değildir; dosyanın içeriğini gizli kabul edin.

## 5. Mac'te yerel derleme

Firebase dosyası yerel olarak yerinde ve upload key mevcutken Terminal'de, Gradle 8.13 kurulu olacak şekilde:

```bash
cd ESIK
export ANDROID_KEYSTORE_PATH="$HOME/.esik-android/esik-upload.jks"
read -s ANDROID_KEYSTORE_PASSWORD
export ANDROID_KEYSTORE_PASSWORD
export ANDROID_KEY_ALIAS="esik-upload"
read -s ANDROID_KEY_PASSWORD
export ANDROID_KEY_PASSWORD
gradle bundleRelease
```

Not: Depoda Gradle Wrapper henüz bulunmuyor; bu nedenle `./gradlew` komutu henüz kullanılamaz. Gradle 8.13'ü yerel olarak kurun veya ilk yerel derleme için Android Studio'nun Gradle kurulumunu tamamlayın.

AAB beklenen konumu:

`ESIK/android/app/build/outputs/bundle/release/app-release.aab`

## 6. GitHub Actions ile imzalı AAB

1. GitHub > Actions bölümüne girin.
2. `EŞİK Signed Android App Bundle` iş akışını seçin.
3. Run workflow düğmesine basın.
4. İlk yayın için versionCode `1`, versionName `1.0.0` girin. Play'e her yeni yüklemede versionCode daha yüksek olmalıdır.
5. İş akışı tamamlandığında `esik-release-aab-v1.0.0` artifact'ini indirin.
6. Artifact'i Play Console'a yüklemeden önce Mac'te ve gerçek cihazda doğrulayın.

## 7. Yayından önce açık kalan ürün kontrolleri

- AndroidManifest içindeki AdMob uygulama kimliği şu anda Google'ın örnek test kimliğidir. Gerçek AdMob hesabı kullanılacaksa üretim kimliğiyle değiştirilmelidir.
- `AdManager` içinde örnek test banner/native reklam birimi kimlikleri tanımlıdır. Gerçek reklam yayınlanacaksa bunlar gerçek birim kimlikleriyle değiştirilmeli; reklam yayınlanmayacaksa reklam entegrasyonu ve beyanları buna göre kapatılmalıdır.
- Uygulama simgesi, ekran görüntüleri, mağaza açıklaması, gizlilik politikası ve Data Safety beyanları tamamlanmalıdır.
- Firebase kuralları, hesap/veri silme akışı, haber kaynaklarının kullanım şartları ve yorum moderasyonu gerçek servislerle test edilmelidir.
- Bu workflow AAB üretir; uygulamanın işlevsel, politika uyumlu veya mağazaya hazır olduğunu tek başına kanıtlamaz.
