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
