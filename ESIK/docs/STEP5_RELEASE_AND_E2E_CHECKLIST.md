# EŞİK ADIM 5 — Kurulum, Yayın ve Uçtan Uca Doğrulama

Bu belge ADIM 5'in uygulama ve yayın hazırlığı kontrol listesidir. Komutlar depo kök dizininden çalıştırılır. Android projesi `ESIK/android`, Python haber toplayıcı `ESIK/backend` altındadır.

## 1. Uygulama ikonu üretimi

### 1:1 görsel üretim promptu

> Create an original, minimal, premium editorial news-app icon for a Turkish news brand named EŞİK. Square 1:1 composition, no letters, no text, no watermark. A strong architectural threshold / doorway silhouette formed by two precise geometric planes, subtle horizon line, calm deep forest green and warm ivory palette, restrained high contrast, modern Swiss editorial identity, crisp vector-like edges, centered composition, readable at 48 pixels, flat design, no gradients, no mockup, no rounded-square device frame.

İkon üretildikten sonra:
1. Kaynak görseli 1024×1024 PNG olarak dışa aktarın.
2. Android Studio → `app/src/main/res` → New → Image Asset → Launcher Icons (Adaptive and Legacy) yolunu izleyin.
3. Foreground için ikonun şeffaf PNG'sini, background için koyu yeşil düz rengi seçin.
4. Android Studio'nun ürettiği `mipmap-mdpi`, `mipmap-hdpi`, `mipmap-xhdpi`, `mipmap-xxhdpi`, `mipmap-xxxhdpi` kaynaklarını projede tutun.
5. Manifest'te `android:icon` ve `android:roundIcon` değerlerini üretilen mipmap kaynaklarına yönlendirin. Mevcut `@drawable/ic_esik` kaynağını değiştirmeden önce uygulama açılışını ve bildirim küçük ikonunu ayrı test edin.
6. Play Console için ayrıca 512×512 PNG yüksek çözünürlüklü mağaza simgesi ve 1024×500 özellik grafiği hazırlayın. Mağaza simgesine şeffaflık eklemeyin.

## 2. Firebase Console

### Proje ve Android uygulaması
1. Firebase Console'da EŞİK için bir proje oluşturun.
2. Android uygulaması ekleyin; paket adı birebir `com.esik.app` olmalıdır.
3. İndirilen `google-services.json` dosyasını `ESIK/android/app/google-services.json` yoluna koyun. Bu dosyayı herkese açık Git deposuna veya ekran görüntüsüne eklemeyin.
4. Authentication → Sign-in method altında **Email/Password**, **Google** ve **Anonymous** sağlayıcılarını etkinleştirin. Google girişinde SHA-1 ve SHA-256 imzalama parmak izlerini Android uygulamasının Play App Signing ve yerel debug anahtarlarından ekleyin.
5. Firestore Database'i üretim bölgesinde oluşturun. Uygulamanın haber okuma koleksiyonu `news_articles`, yorum koleksiyonu `news_comments`, rapor koleksiyonu `reported_comments` olarak kullanılmalıdır.
6. Firestore Rules ve Indexes dosyalarını depo kökünden yayınlayın:
   ```bash
   npm install -g firebase-tools
   firebase login
   firebase use --add
   firebase deploy --only firestore
   ```
7. Firestore → Time-to-live (TTL) bölümünde `news_articles` için `expiresAt` alanını TTL alanı olarak tanımlayın. TTL alanı Firestore Timestamp türünde olmalıdır. TTL silme işlemi anlık değildir; Android ve backend tarafındaki `expiresAtEpochMillis` kontrolü ayrıca korunur.
8. `news_comments` ve `reported_comments` kayıtlarına da Timestamp türünde `expiresAt` alanı yazılmalı ve her kaydın süresi oluşturulma/yayınlanma zamanından en fazla 7 gün sonrası olmalıdır. Her istemci yazımında `expiresAtEpochMillis` ve `expiresAt` aynı sona erişme anını göstermelidir.
9. Cloud Messaging'i etkinleştirin. Android uygulaması için FCM token'larının alınmasını, bildirim iznini ve bildirim kanalını gerçek cihazda doğrulayın. Token'ları kaynak koda veya herkese açık loglara yazmayın.

### Firestore veri güvenliği
- `news_articles` yalnızca oturum açmış kullanıcılar tarafından okunmalı; istemci yazımı kapalı olmalıdır. Haber yazımını yalnızca güvenilir backend servis hesabı yapmalıdır.
- `news_comments` oluşturma işleminde `authorId == request.auth.uid`, gövde uzunluğu 3–1000 ve bitiş zamanı en fazla 7 gün olmalıdır. Güncelleme kapalı; silme yalnızca yorum sahibine açık olmalıdır.
- `reported_comments` oluşturma işleminde raporlayan UID oturum UID'si ile eşleşmeli, hedef yorum kimliği ve gerekçe sınırlandırılmalı, raporun bitiş zamanı 7 günle sınırlandırılmalıdır. Kullanıcı yalnızca kendi raporlarını okuyup silebilir; başka kullanıcıların raporlarına erişemez, raporları güncelleyemez. Yetkili moderasyon backend'i ayrıca yönetim erişimiyle inceleme yapmalıdır.
- Kullanıcı tercihleri ve sohbet kayıtları kullanıcı UID'si ile sınırlandırılmalıdır. Varsayılan kural tüm diğer yolları reddetmelidir.
- Firebase Emulator Suite ile kuralları anonim, başka kullanıcı, sahip kullanıcı ve yetkisiz kullanıcı senaryolarında test etmeden üretim verisi açmayın.

## 3. Gemini API ve GitHub Actions

1. Google AI Studio üzerinden ücretsiz kota ve kullanım şartlarını kontrol ederek bir Gemini API anahtarı oluşturun.
2. Anahtarı Android uygulamasına, Git geçmişine, `local.properties` içine commit edilmiş biçimde veya istemci loglarına koymayın. İstekler backend/proxy üzerinden geçmelidir.
3. GitHub → `slhkurt/ESIK` → Settings → Secrets and variables → Actions → New repository secret:
   - `GEMINI_API_KEY`: Gemini anahtarı.
   - `FIREBASE_SERVICE_ACCOUNT_JSON`: yalnızca backend haber yazma yetkilerine sahip, en az ayrıcalıklı Firebase servis hesabı JSON içeriği.
4. İsteğe bağlı Actions variable `ESIK_RSS_FEEDS_JSON` ile haber RSS kaynaklarını yapılandırın.
5. Gemini proxy Cloud Function'ı için Google Cloud projesi, billing hesabı (ücretsiz katman/kota kontrol edilerek), Secret Manager ve gerekli Cloud Functions/Run API'leri etkin olmalıdır. Projeye göre README'deki deploy komutunu çalıştırın; `GEMINI_API_KEY` Secret Manager'da bulunmalıdır.
6. Android derlemesinde proxy adresini `ESIK/android/gradle.properties` içine yerel olarak `esikGeminiProxyUrl=https://...` şeklinde ekleyin. Gerçek URL'yi commit etmeyin; CI için güvenli Gradle property/secret aktarımı yapılandırın.
7. GitHub Actions'ta `EŞİK Android CI` ve `EŞİK Fetch News` iş akışlarını çalıştırın. Push ile başlayan testin RSS/Gemini/Firestore veri yazımını doğruladığını varsaymayın; haber toplama iş akışını ayrıca manuel tetikleyin ve Firestore'da belge oluştuğunu denetleyin.

## 4. Google Play Console yayın kontrol listesi

### Uygulama ve mağaza
- [ ] Uygulama adı, kısa açıklama, tam açıklama, destek e-postası ve gizlilik politikası URL'si tamamlandı.
- [ ] 512×512 mağaza simgesi, telefon ekran görüntüleri ve 1024×500 özellik grafiği yüklendi.
- [ ] Uygulama erişim talimatları ve test hesabı gereksinimleri doğru beyan edildi.
- [ ] İçerik derecelendirme anketi doğru dolduruldu.
- [ ] Hedef API seviyesi Play Console'un yayın anındaki gereksinimiyle uyumlu.
- [ ] Release AAB imzalı; Play App Signing etkin; versionCode artırıldı.
- [ ] Gizlilik politikası, veri silme ve hesap silme akışları uygulamayla tutarlı.

### Data Safety ve News Policy
- [ ] Data Safety formu gerçek SDK davranışına göre dolduruldu: Firebase Authentication, Firestore, FCM, AdMob/UMP ve varsa tanılama verileri.
- [ ] Veri türleri, amaçlar, paylaşım, şifreleme ve silme beyanları gerçek uygulama yapılandırmasıyla karşılaştırıldı.
- [ ] Haber kaynakları, yayıncı atıfları, orijinal bağlantılar ve düzeltme/şikâyet kanalı açıkça belirtiliyor.
- [ ] Haber içeriği özgün yayıncı içeriğinin yerine geçmiyor; telif ve RSS kullanım şartları gözetiliyor.
- [ ] Haber uygulaması beyanı ve News Policy gereklilikleri güncel Play Console formunda doğrulandı.

### Ücretsiz kullanım, sağlık/finans ve UGC
- [ ] Uygulamada ücretli üyelik, uygulama içi satın alma, coin veya abonelik bulunmadığı doğrulandı; Billing izni/SDK'sı eklenmedi.
- [ ] Sağlık, tıbbi, hukuki, yatırım veya finansal tavsiye verilmediği; AI'nın yalnızca sağlanan haber verisini tarafsız özetlediği açıkça gösteriliyor.
- [ ] AI özetlerinin yapay zekâ ile üretildiği ve doğruluk için orijinal kaynağın kontrol edilmesi gerektiği kullanıcıya belirtiliyor.
- [ ] Yorum ön filtresi, topluluk kuralları onayı, yorum bildirimi, kullanıcı engelleme ve moderasyon süreci çalışıyor.
- [ ] UGC için kullanıcıya görünür iletişim/şikâyet yolu ve raporları inceleyecek operasyonel moderasyon sorumlusu var.
- [ ] Reklam gösterimi UMP rızasına ve çocuk/kişiselleştirilmiş reklam gerekliliklerine uygun; test reklam kimlikleri release'de gerçek reklam kimlikleriyle değiştirildi.

## 5. GitHub çalışma akışı

Depo kökünde:

```bash
git checkout main
git pull --ff-only origin main
git checkout -b feat/esik-step5-detail-widget-main

# ADIM 5 dosyalarını ekleyip gözden geçirdikten sonra:
git add .
git diff --cached --check
git diff --cached
git commit -m "feat: complete ESIK step 5 detail widget and app shell"
git push -u origin feat/esik-step5-detail-widget-main
```

GitHub'da bu daldan `main` hedefine Pull Request açın. CI kontrolleri tamamlanmadan birleştirmeyin. İnceleme ve kontroller başarılı olduktan sonra GitHub arayüzünden merge edin. İsteğe bağlı yerel merge akışı (PR merge yerine kullanmayın; korumalı dal kurallarına uyun):

```bash
git checkout main
git pull --ff-only origin main
git merge --no-ff feat/esik-step5-detail-widget-main
git push origin main
git status --short --branch
git tag -a v1.0.0-esik -m "EŞİK 1.0.0"
git push origin v1.0.0-esik
```

PR üzerinden birleştirme yapıldıysa yerel `git merge` komutlarını tekrar çalıştırmayın. PR merge SHA'sını ve Actions sonuçlarını kontrol edin. `git status` çıktısında çalışma ağacı temiz olmalıdır.

## 6. Uçtan uca test protokolü

Python backend:

```bash
cd ESIK/backend
python -m pip install -r requirements.txt
pytest test_scraper_logic.py -v
```

Android:

```bash
cd ESIK/android
./gradlew clean testDebugUnitTest lintDebug assembleDebug --warning-mode all
```

Başarı kriterleri:
1. Python test komutu sıfır başarısız test ile tamamlanır.
2. Android unit testleri sıfır başarısız test ile tamamlanır.
3. `lintDebug` hata vermez. Android Lint raporunda sıfır uyarı hedeflenir. `--warning-mode all` Gradle uyarılarını gösterir; GitHub Actions runner'ın Node.js sürüm uyarıları uygulama Lint uyarısı değildir.
4. `assembleDebug` başarılıdır ve APK `ESIK/android/app/build/outputs/apk/debug/app-debug.apk` konumunda oluşur.
5. Gerçek cihazda Firebase giriş, haber yenileme, kaynak linki, yorum gönderme/bildirme/engelleme, TTS, widget tıklamaları, deep link, bildirim izni ve UMP rıza akışı test edilir.
6. Firestore TTL politikası, RSS → Gemini → Firestore yazımı ve FCM teslimatı konsol/Emulator/gerçek cihaz üzerinden ayrıca doğrulanır. CI derlemesi bu dış servisleri kendiliğinden doğrulamaz.
7. Release AAB, Play Console internal testing kanalına yüklenir; crash, ANR, Data Safety ve politika kontrolleri tamamlanmadan production'a gönderilmez.

## 7. Manuel cihaz senaryoları

- Haber detayına ana akıştan girin; okuma çubuğunun kaydırma ile ilerlediğini doğrulayın.
- A− ve A+ düğmelerinin başlık/özet metnini okunabilir aralıkta değiştirdiğini doğrulayın.
- Favoriye ekleyin, geri dönün, Favoriler filtresinde göründüğünü ve tekrar çıkarıldığını doğrulayın.
- Paylaş menüsünden sistem paylaşım sayfasını açın.
- Sesli dinlemeyi başlatın, durdurun ve ekrandan çıkınca sesin sürmediğini doğrulayın.
- AI özetinde en fazla üç madde ve AI uyarısı bulunduğunu kontrol edin.
- Aynı `storyClusterId` içindeki olay adımlarının yalnızca son 7 gününü gösterdiğini, adım bağlantılarının doğru kaynağı açtığını kontrol edin.
- Topluluk Kuralları onaylanmadan yorum gönderilemediğini; küfür/spam örneklerinin engellendiğini; bildirim ve engelleme eylemlerinin çalıştığını kontrol edin.
- 2×2 ve 4×2 ana ekran widget boyutlarında başlık, lokasyon, haberler, AI özeti ve yenileme eylemini deneyin. Kilit ekranı desteği cihaz/Android sürümü ve üretici politikalarına bağlıdır; her cihazda görünmesi garanti değildir.
- `esik://news/{newsId}` bağlantısını, widget haber tıklamasını ve günlük bildirim tıklamasını doğrulayın.
- Cihaz saatini ileri alarak değil, test verisinin sona erişme zamanını geçmişe ayarlayarak 7 günlük saklama temizliğini doğrulayın.
