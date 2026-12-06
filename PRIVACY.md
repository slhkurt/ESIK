# EŞİK Gizlilik Politikası

**Son güncelleme: 6 Aralık 2026**

EŞİK, haberleri kaynaklarıyla takip etmeye ve son yedi gün içindeki içerikleri özetlemeye yardımcı olan bir Android uygulamasıdır. Bu politika, uygulamanın hangi verileri işlediğini, neden işlediğini ve kullanıcıların haklarını açıklar.

## 1. Veri sorumlusu ve iletişim

Uygulama geliştiricisi: EŞİK uygulama geliştiricisi  
İletişim: [salih.kurt.1511@gmail.com](mailto:salih.kurt.1511@gmail.com)

Gizlilik, veri erişimi veya silme talepleri için bu e-posta adresinden bize ulaşabilirsiniz.

## 2. Hesap ve kimlik doğrulama

Uygulama Firebase Authentication kullanır. Uygulama, haberleri okuyabilmek için anonim bir Firebase oturumu başlatabilir. Kullanıcı ayrıca e-posta/şifre veya Google ile hesap oluşturmayı ya da giriş yapmayı seçebilir.

Kimlik doğrulama sağlayıcısı, hesap kimliği ve sağlayıcı tarafından sunulan temel hesap bilgileri oturumun yürütülmesi için işlenir. Şifreler EŞİK sunucularında tutulmaz; kimlik doğrulama Firebase tarafından yönetilir.

## 3. Uygulama içinde işlenen veriler

Kullanılan özelliklere göre aşağıdaki veriler işlenebilir:

- **Yorumlar:** Haber kimliği, yorum metni, görünen ad, kullanıcı kimliği ve oluşturulma zamanı.
- **Yorum/ içerik bildirimleri:** Bildirilen içerik kimliği, bildirim nedeni, bildiren kullanıcı kimliği ve zaman bilgisi.
- **Tercihler:** Tema, kullanıcının kendi seçtiği haber konumu, takip edilen anahtar kelimeler, engellenen kullanıcı kimlikleri, bildirim saati ve favori radyo istasyonları.
- **Yerel uygulama verileri:** Haber önbelleği, favoriler ve okuma bilgileri cihazda Room veritabanında tutulur.
- **Bildirimler:** Kullanıcı izin verirse Android bildirimleri gösterilir. Firebase Cloud Messaging altyapısı push bildirimlerinin alınması için uygulamaya dahil edilmiştir.
- **AI asistanı:** Kullanıcının sorusu ve uygulamada bulunan son yedi günlük haber başlıkları/özetleri, Gemini üzerinden yanıt oluşturulması için yapılandırılmış proxy servisine gönderilebilir. Proxy, Firebase oturum belirtecini doğrular. Gemini API anahtarı Android uygulamasına gömülmez.
- **Reklam ve izin:** Google Mobile Ads ve User Messaging Platform SDK'ları uygulamada yer alır. Reklam isteği yalnızca SDK'nın izin durumuna göre yapılmalıdır. Reklam sağlayıcısı, kendi politikaları uyarınca cihaz ve reklam etkileşimi verilerini işleyebilir.

EŞİK, haber konumunu kullanıcı tarafından seçilen ülke/il/bölge/şehir tercihi olarak kullanır. Uygulamanın mevcut sürümü cihazın GPS konumunu istemez.

## 4. Haber kaynakları ve içerik

Haberler herkese açık RSS akışlarından ve kaynak yayıncıların sayfalarından alınır. Haber başlığı, özet, kaynak adı, kaynak bağlantısı, kategori ve yayın zamanı işlenebilir. AI tarafından oluşturulan özetler kaynak içeriğin yerine geçmez; kullanıcıya orijinal yayıncı bağlantısını kontrol etmesi önerilir.

Haber, olay zaman çizelgesi ve yorum kayıtları için uygulama tasarımında yedi günlük saklama süresi uygulanır. Cihazdaki süresi dolmuş kayıtlar otomatik temizlenir. Sunucu tarafında da süre sonu alanları ve temizlik mekanizması kullanılır; altyapı sağlayıcısının TTL silme işlemi gecikmeli gerçekleşebilir.

## 5. Verilerin paylaşılması

Veriler, ilgili özelliğin çalışması için aşağıdaki hizmet sağlayıcılarla işlenebilir:

- Google Firebase: kimlik doğrulama, veritabanı ve mesajlaşma altyapısı.
- Google Gemini: kullanıcı isteğine dayalı haber özetleme/yanıtlama.
- Google Mobile Ads ve UMP: reklam sunumu ve gizlilik/izin yönetimi (reklam özelliği etkinleştirildiğinde).
- RSS haber yayıncıları ve Radio Browser: haber ve radyo akışlarının alınması.

EŞİK, kişisel verileri satmaz. Uygulama, reklam geliri amacıyla hassas profil oluşturmayı hedeflemez. Hizmet sağlayıcıların kendi veri işleme koşulları ayrıca geçerlidir.

## 6. Saklama ve güvenlik

Haber, zaman çizelgesi ve yorum içeriği uygulama içinde en fazla yedi gün tutulacak şekilde tasarlanmıştır. Hesapla ilişkili yorumlar, bildirimler ve tercihler, kullanıcı hesabı silinene veya ilgili kayıtlar silinene kadar hizmetin gerektirdiği ölçüde saklanabilir. Güvenlik kuralları kullanıcı verilerine erişimi oturum kimliğiyle sınırlandırır. Hiçbir internet aktarımı veya depolama yöntemi mutlak güvenlik garantisi vermez.

## 7. Hesap ve veri silme\n\nHesap silme talebi için herkese açık yönerge: https://github.com/slhkurt/ESIK/blob/main/DELETE_ACCOUNT.md.

Hesap oluşturduysanız uygulama içindeki **Ayarlar → Hesabımı ve Tüm Verilerimi Kalıcı Olarak Sil** seçeneğini kullanabilirsiniz. Bu işlem, hesabınıza bağlı yorum, bildirim, tercih ve sohbet kayıtlarını silmeyi; Firebase hesabını ve bu cihazdaki yerel uygulama verilerini kaldırmayı amaçlar.

Uygulamaya erişemiyorsanız [salih.kurt.1511@gmail.com](mailto:salih.kurt.1511@gmail.com) adresine konu satırı **EŞİK veri silme talebi** olan bir e-posta gönderin. Talebin size ait olduğunu doğrulamak için makul doğrulama istenebilir. Haber yayıncılarının herkese açık kaynak içerikleri veya yasal olarak saklanması gereken kayıtlar hesap silme işlemiyle otomatik olarak kaldırılmayabilir.

## 8. Çocukların gizliliği

EŞİK çocuklara yönelik tasarlanmamıştır ve çocuklardan bilerek kişisel veri toplamayı amaçlamaz.

## 9. Politika değişiklikleri

Bu politika, uygulama özellikleri veya mevzuat değişikliklerine göre güncellenebilir. Güncel metin bu sayfada yayımlanır. Önemli değişiklikler uygulama içinde ayrıca duyurulabilir.

## 10. İletişim

Gizlilik ve veri talepleri: [salih.kurt.1511@gmail.com](mailto:salih.kurt.1511@gmail.com)
