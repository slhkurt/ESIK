# EŞİK — Üretim Yayını Engelleri

Bu liste, kaynak kodu değişikliğiyle tek başına tamamlanamayacak üretim ve Play Console işlemlerini ayırır.

## Geliştirici tarafından yapılması gereken harici işlemler

- [ ] Firebase üretim projesi oluşturulmalı; Android app package `com.esik.app` kaydedilmeli.
- [ ] `ESIK_GOOGLE_SERVICES_JSON_BASE64` GitHub Actions Secret olarak eklenmeli; CI dosyayı `ESIK/android/app/google-services.json` konumuna geçici olarak yazar (Git'e eklenmemeli).
- [ ] Firebase Authentication Email/Password, Google ve Anonymous sağlayıcıları yapılandırılmalı.
- [ ] Firestore Rules ve Indexes üretim projesine dağıtılmalı; TTL alanı her gerekli koleksiyonda etkinleştirilmeli.
- [ ] Firebase servis hesabı için yalnızca gerekli Firestore yazma izinleri verilmeli.
- [ ] GitHub Actions Secrets: `GEMINI_API_KEY`, `FIREBASE_SERVICE_ACCOUNT_JSON`.
- [ ] Gemini proxy Google Cloud Functions'a dağıtılmalı; Secret Manager anahtarı bağlanmalı.
- [ ] `ESIK_GEMINI_PROXY_URL` GitHub Actions Secret olarak eklenmeli; CI bunu geçici Gradle property olarak aktarır.
- [ ] İmzalama için GitHub Secrets: `ESIK_UPLOAD_KEYSTORE_BASE64`, `ESIK_UPLOAD_KEYSTORE_PASSWORD`, `ESIK_UPLOAD_KEY_ALIAS`, `ESIK_UPLOAD_KEY_PASSWORD` (keystore güvenli yerde yedeklenmeli).
- [ ] Google OAuth SHA-1/SHA-256 imzalama parmak izleri Play App Signing ve debug anahtarları için tanımlanmalı.
- [ ] `ESIK_ADMOB_APP_ID` GitHub Actions Secret olarak gerçek AdMob uygulama kimliğiyle eklenmeli; yoksa derleme test uygulama kimliğini kullanır ve AAB Play'e yüklenmemelidir. Reklam birimleri de üretimden önce test kimliklerinden ayrılmalıdır.
- [ ] UMP formu AdMob Privacy & messaging içinde yapılandırılmalı; EEA/UK/Türkiye hedefleme gereksinimleri incelenmeli.
- [ ] FCM bildirim gönderim kaynağı ve token kayıt stratejisi yapılandırılmalı; gerçek cihaz testi yapılmalı.
- [ ] Google Play Console geliştirici hesabında uygulama kaydı açılmalı.
- [ ] News & Magazine declaration, Data Safety, content rating, target audience, ads ve app access beyanları tamamlanmalı.
- [ ] Gizlilik politikası URL'si: https://github.com/slhkurt/ESIK/blob/main/PRIVACY.md
- [ ] Hesap silme URL'si: https://github.com/slhkurt/ESIK/blob/main/DELETE_ACCOUNT.md
- [ ] Her iki sayfa da Play Console'da ve uygulama içinde açılabildiği doğrulanmalı.
- [ ] Play Store 512×512 simgesi, 1024×500 feature graphic ve gerçek ekran görüntüleri hazırlanmalı.
- [ ] Play App Signing etkinleştirilmeli; upload key güvenli şekilde oluşturulmalı ve saklanmalı.
- [ ] İmzalı AAB Play Console internal testing kanalına yüklenmeli; gerçek cihaz testleri ve Play pre-launch report incelenmeli.
- [ ] Geliştirici hesabı için gerekli closed testing koşulları varsa tamamlanmalı.

## Kod/CI doğrulaması

- [ ] API 36 compile/target ve release bundle CI başarılı.
- [ ] Backend pytest başarılı.
- [ ] Firebase Emulator Rules testleri başarılı.
- [ ] Gerçek Firebase + Gemini + RSS + FCM + UMP + AdMob entegrasyon testleri tamamlandı.
- [ ] Release AAB imzalı ve Play Console tarafından kabul edildi.

**Önemli:** Bir GitHub Actions derlemesinin başarılı olması, Firebase/Google Cloud/AdMob servislerinin üretimde yapılandırıldığı veya Play Console incelemesinin geçtiği anlamına gelmez.
