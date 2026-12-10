# EŞİK — Play Console beyan taslağı

**Durum:** Kod incelemesine dayalı ön taslak; Play Console'a girilmeden önce üretim Firebase/Gemini yapılandırması ve gerçek SDK davranışı doğrulanmalıdır.

## Uygulama özeti

- Uygulama: EŞİK
- Paket: `com.esik.app`
- Kategori önerisi: Haberler ve Dergiler
- Reklam: Bu yayın dalında AdMob ve UMP SDK'ları kaldırılmıştır; uygulama reklam göstermez.
- Hedef kitle: Çocuklara özel tasarlanmamıştır. Hedef yaş grubu seçimi ürün sahibinin gerçek hedef kitlesine göre yapılmalıdır.
- Uygulama erişimi: Kullanıcı adı/parola gerektiren bir test hesabı yoktur; Firebase anonim oturumu uygulama tarafından oluşturulur.

## Veri güvenliği formu için gözden geçirilecek veri türleri

| Veri türü | Kodda görülen kullanım | Beyan için not |
|---|---|---|
| Kullanıcı kimlikleri | Firebase Anonymous Authentication UID; yorum, rapor ve hesap silme işlemlerinde kullanılır | "User IDs" / kullanıcı kimliği olarak değerlendirin |
| Kullanıcı tarafından oluşturulan içerik | Haber yorumları ve içerik raporları Firestore'a yazılır | Yorum metni ve rapor açıklaması beyan kapsamındadır |
| Cihaz veya diğer kimlikler | Firebase/FCM hizmetleri bildirim teslimi ve anonim oturum için teknik tanımlayıcılar işleyebilir | Firebase proje ayarları ve SDK veri açıklamalarıyla doğrulayın |
| Uygulama içi ayarlar | Tema, manuel seçilen konum, bildirim saati, takip anahtar kelimeleri ve favoriler cihazda DataStore'da tutulur | Sunucuya yüklenmediği sürece toplanan veri olarak işaretlemeyin; cihazda işleme beyanı gerekebilir |
| AI isteği | Hazır soru metni ve haber bağlamı Gemini proxy üzerinden Google Gemini'ye iletilir | Bu dalda serbest metinli kullanıcı sohbeti yoktur; soru metinleri uygulamadaki hazır eylemlerden gelir |

## Kod incelemesinde görülmeyenler

Mevcut Android manifest ve bağımlılık dosyasında GPS/konum izni, kişiler, rehber, SMS, çağrı kaydı, kamera veya mikrofon izni yoktur. Konum kullanıcı tarafından ülke/bölge/şehir seçimiyle belirlenir ve yerel tercihlerde saklanır. Uygulamada reklam SDK'sı, Firebase Analytics veya Crashlytics bağımlılığı görülmemektedir. Üretim bağımlılıkları değişirse bu bölüm yeniden denetlenmelidir.

## Veri aktarımı ve güvenlik

- Firebase Authentication/Firestore/Cloud Messaging, uygulamanın anonim kimlik, yorum, rapor ve bildirim özelliklerini destekler.
- Gemini proxy, Firebase ID token doğrular; Gemini API anahtarı Android uygulamasına gömülmez.
- AI özelliği kullanıldığında soru ve haber bağlamı Google Gemini'ye gönderilir.
- Firebase/Google servislerine aktarım HTTPS üzerinden yapılır.
- Kullanıcı verileri satılmaz; üçüncü taraf hizmet sağlayıcılar hizmeti sunmak için verileri işleyebilir.

## Silme beyanı

- Uygulama içinde Ayarlar > Hesabımı ve Tüm Verilerimi Kalıcı Olarak Sil seçeneği bulunur.
- Uygulama dışında erişilebilir [ACCOUNT_DELETION.md](https://github.com/slhkurt/ESIK/blob/main/ACCOUNT_DELETION.md) sayfası e-posta yoluyla hesap ve ilişkili veri silme talebi başlatır.
- Kullanıcıya ait yorum, rapor, desteklenen kullanıcı kayıtları ve Firebase anonim hesabı silinmelidir.
- Haber/olay gibi herkese açık uygulama verileri kullanıcı hesabına ait değildir ve kullanıcı hesabı silme işleminde tutulur.
- Veri silme talebi en geç 30 takvim günü içinde işleme alınacak şekilde taahhüt edilmiştir; işletim sürecinde bu SLA karşılanmalıdır.

## Reklam, içerik ve uygulama erişimi

- Reklam içerir mi? **Hayır** (yalnızca bu PR dalı birleştirilip release AAB aynı koddan üretilirse).
- Haber içerikleri üçüncü taraf kaynaklardan geldiğinden içerik derecelendirmesi gerçek içerik örneklerine göre doldurulmalıdır.
- Uygulama erişimi için özel test kullanıcı adı/parolası yoktur. İnceleme ekibine AI ve yorum akışlarının çalışması için Firebase/Gemini servislerinin canlı ve erişilebilir olduğu açıklanmalıdır.
- İçerik derecelendirmesi, hedef kitle, haber içeriği ve uygulama erişim beyanları Play Console soru formlarından tamamlanmalıdır.

## Yayın öncesi zorunlu kontrol

1. Gerçek Firebase projesinde Anonymous Auth ve Firestore yapılandırmasını doğrulayın.
2. Gerçek Gemini proxy URL'sini ve Google Gemini API veri işleme koşullarını doğrulayın.
3. Üretim APK/AAB'sinde gerçekten reklam SDK'sı bulunmadığını doğrulayın.
4. Data Safety formunu Play Console SDK envanteri ve üretim trafik gözlemiyle eşleştirin.
5. Hesap silme e-posta taleplerini izleyip Firebase Auth/Firestore kayıtlarını gerçekten sildiğinizi test edin.
6. Bu taslağı yasal danışmanlık olarak kabul etmeyin; beyanların doğruluğundan uygulama sahibi sorumludur.


## Haberler ve Dergiler beyanı — 10 Aralık 2026 politika düzeltmesi

Bu bölüm, Google Play Console'daki Haberler ve Dergiler beyanını doldururken kullanılacak operasyonel taslaktır. Son seçimler, Play Console'daki gerçek hesap tüzel kişi bilgileriyle karşılaştırılmalıdır.

| Beyan alanı | EŞİK için taslak |
|---|---|
| Haber veya dergi uygulaması mı? | Evet |
| İçerik odağı | Haberler ve güncel olaylar |
| Üçüncü taraf haber toplayıcısı mı? | Evet. BBC, The Guardian ve TRT Haber gibi üçüncü taraf RSS yayıncılarından içerik derlenir ve kaynak bağlantısıyla sunulur. |
| Yayıncı / iletişim URL'si | `https://github.com/slhkurt/ESIK/blob/main/contact.html` (GitHub Pages etkinleştirilip doğrulanırsa `https://slhkurt.github.io/ESIK/contact.html` kullanılabilir.) |
| Yayıncı adı | Salih Kurt (Play Console geliştirici hesabındaki yasal kişi bilgisiyle aynı olmalı) |
| Kuruluş türü | Bireysel/bağımsız özel yayıncı. Console seçenekleri arasında tüzel kişi durumuna uygun olanı seç; şirket veya kâr amacı gütmeyen kuruluş gibi yanlış bir beyan yapma. |
| Editoryal ilkeler URL'si | `https://github.com/slhkurt/ESIK/blob/main/public-site/editorial-policy.html` (Pages doğrulanınca `https://slhkurt.github.io/ESIK/editorial-policy.html`) |

### İçerik güncelliği ve kaynak denetimleri

- Güncel haberler için uygulama 7 günlük saklama penceresi kullanır; bu, Google Play'in güncel olay/haber içeriği için belirttiği 30 günlük üst sınırdan daha kısadır.
- Yayın veya güncelleme tarihi bulunmayan RSS öğeleri artık içeri alım zamanını yayın tarihi gibi göstermez; doğrudan reddedilir.
- Kaynak yayıncı adı veya geçerli orijinal makale URL'si olmayan kayıtlar Firestore'a yazılmaz ve Android'de gösterilmez.
- Yazar bilgisi RSS sağlayıcısı sunuyorsa gösterilir. Sunulmuyorsa asıl yayıncı adı ve orijinal makale bağlantısı gösterilir.
- Uygulama kartlarında kaynak yayıncı ve yayın tarihi; haber ayrıntısında kaynak, yazar (varsa), tarih ve orijinal bağlantı görünür.
- Haberler ve yorumlar için yedi günlük saklama/temizleme tasarımı vardır. RSS iş akışı 15 dakikada bir çalışacak şekilde planlanmıştır; gerçek güncelleme kaynakların ve GitHub Actions/Firebase/Gemini servislerinin erişilebilirliğine bağlıdır.

### Play Console'a göndermeden önce doğrula

1. Yukarıdaki iletişim URL'sini oturum açmadan aç; yayıncı adı ve çalışan e-posta bağlantısı görünmeli.
2. Uygulama içinden Ayarlar > İletişim ve yayıncı bilgileri bağlantısının açıldığını doğrula.
3. En az birkaç farklı güncel haberin kaynak adı, orijinal URL'si ve yayın tarihiyle uygulamada göründüğünü doğrula.
4. GitHub Actions haber işleme çalışmasının Firestore'a gerçek kayıt yazdığını ve boş/tarihsiz akışlarda sahte tarih üretmediğini doğrula.
5. Haberler ve Dergiler beyanını, geliştirici hesabındaki yasal kişi/kuruluş bilgileriyle birebir eşleştir.
6. Uygulama kategorisinin ve mağaza açıklamasının gerçek ürün amacını yansıttığını doğrula.

Editoryal ilkeler beyanı zorunlu bir Play Store şartı değildir; EŞİK'in kaynak, AI özeti, güncellik ve düzeltme yaklaşımını kullanıcılara açıklamak için yayımlanmıştır.
