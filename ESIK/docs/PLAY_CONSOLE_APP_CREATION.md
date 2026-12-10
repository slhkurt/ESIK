# EŞİK — Play Console uygulama kaydı ve ilk yükleme

Bu belge, Android Studio kullanmadan GitHub Actions ile oluşturulan AAB'nin Play Console'a ilk kez yüklenmesi için kontrol listesidir.

## 1. Play Console'da uygulama oluştur

1. https://play.google.com/console/ adresinde geliştirici hesabıyla oturum açın.
2. **Tüm uygulamalar > Uygulama oluştur** seçeneğini açın.
3. Uygulama adı: **EŞİK**.
4. Varsayılan dil: **Türkçe (Türkiye)**.
5. Uygulama türü: **Uygulama** (oyun değil).
6. Ücretsiz/ücretli seçimini ürünün gerçek iş modeline göre yapın. Ücretsiz olarak yayımlandıktan sonra aynı uygulamayı ücretliye çeviremeyeceğinizi dikkate alın.
7. Geliştirici beyanlarını okuyup onaylayın ve uygulamayı oluşturun.

Paket kimliği ilk AAB yüklemesinde `com.esik.app` olmalıdır. Başka paket kimliğiyle derleme/yükleme yapmayın.

## 2. İlk AAB'den önce

- [ ] PR #10'daki Android CI ve gerekli QA kontrolleri başarılı.
- [ ] Firebase Android uygulaması `com.esik.app` olarak tanımlı.
- [ ] Üretim Firebase projesi, Anonymous Authentication ve Firestore hazır.
- [ ] `GOOGLE_SERVICES_JSON` ve `ESIK_GEMINI_PROXY_URL` GitHub Actions Secrets olarak eklendi.
- [ ] Upload keystore yerel olarak oluşturuldu ve en az iki güvenli yerde yedeklendi.
- [ ] Dört imzalama secret'ı GitHub'a eklendi.
- [ ] İmzalı AAB workflow'u başarılı; AAB indirildi ve bütünlüğü kontrol edildi.
- [ ] Gizlilik politikası herkese açık, oturum açma gerektirmeyen HTTPS URL'de yayımlandı.
- [ ] Mağaza görselleri gerçek uygulamadan alındı.

## 3. GitHub Actions Secrets

Repository > **Settings > Secrets and variables > Actions > New repository secret**:

| Secret | Değer |
|---|---|
| `ANDROID_KEYSTORE_BASE64` | Yerel `.jks` dosyasının tek satır Base64 içeriği |
| `ANDROID_KEYSTORE_PASSWORD` | Keystore parolası |
| `ANDROID_KEY_ALIAS` | Örn. `esik-upload` |
| `ANDROID_KEY_PASSWORD` | Anahtar parolası |
| `GOOGLE_SERVICES_JSON` | Firebase tarafından indirilen tam JSON içeriği |
| `ESIK_GEMINI_PROXY_URL` | Firebase ID token doğrulayan canlı HTTPS proxy adresi |

Keystore, parola veya servis hesabı JSON dosyasını Git deposuna, issue/PR yorumuna veya sohbete koymayın. GitHub Secrets değerleri sonradan okunamaz; kaybolan parolayı görüntüleyemezsiniz. Parolaları güvenli parola yöneticisinde saklayın.

## 4. İmzalı AAB üretimi

GitHub > Actions > **EŞİK Signed Android App Bundle** > Run workflow:

- İlk yükleme versionCode: `1`
- İlk sürüm versionName: `1.0.0`

Başarılı çalışmanın `esik-release-aab-v1.0.0` artifact'ini indirin. Bu artifact'i Play Console'da **Dahili test** (Internal testing) sürümüne yükleyin. İlk aşamada üretime yayınlamayın.

## 5. Play App Signing

Yeni uygulamada Play App Signing'e kaydolun ve Google'ın uygulama imzalama anahtarını yönetmesine izin verin. GitHub Actions'taki keystore yalnızca upload key'dir. Upload key'i yedekleyin; Google Play'in yönettiği app signing key ile karıştırmayın.

## 6. Mağaza ve politika beyanları

Play Console kontrol panelindeki tüm zorunlu görevleri gerçek uygulama davranışına göre tamamlayın:

- Mağaza adı, kısa/tam açıklama, uygulama simgesi, telefon ekran görüntüleri ve gerekli grafikler.
- Gizlilik politikası URL'si ve Veri güvenliği formu.
- Reklam beyanı (yalnızca yüklenen AAB gerçekten reklamsızsa "Hayır").
- Hedef kitle ve içerik derecelendirmesi.
- Uygulama erişimi (özel giriş/test hesabı gerekiyorsa inceleme talimatları).
- Hesap oluşturma ve hesap/veri silme beyanları.
- Destek e-posta adresi ve iletişim bilgileri.

`PLAY_CONSOLE_DECLARATIONS.md` bir taslaktır; üretim Firebase/Gemini ayarları ve gerçek SDK veri akışıyla karşılaştırmadan kopyalayıp onaylamayın.

## 7. Test ve üretim erişimi

Önce dahili testte gerçek cihazla açılış, haber akışı, kaynak bağlantıları, yorum/rapor, AI, bildirim, ses oynatma ve hesap/veri silme senaryolarını test edin.

13 Kasım 2023'ten sonra oluşturulmuş kişisel geliştirici hesapları için Google'ın güncel şartı, kapalı testte en az 12 gerçek test kullanıcısının kesintisiz en az 14 gün katılımıdır. Şart karşılandıktan sonra Play Console kontrol panelinden üretim erişimi başvurusu yapılır. Test kullanıcıları gerçek kişiler olmalı; sahte hesap, doğrulama atlatma veya katılımı yapay biçimde simüle etme yöntemi kullanılmamalıdır.

Resmî kaynaklar:
- https://support.google.com/googleplay/android-developer/answer/14151465
- https://support.google.com/googleplay/android-developer/answer/9842756
- https://developer.android.com/studio/publish/app-signing

## 8. Yayın kararı

AAB'nin yüklenmesi, uygulamanın otomatik olarak herkese açıldığı anlamına gelmez. İlk olarak dahili test/kapalı testte doğrulayın. Üretime gönderme ve yayınlama kararını Play Console'da hesap sahibi verir.
