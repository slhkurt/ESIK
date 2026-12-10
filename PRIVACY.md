# EŞİK Gizlilik Politikası

**Son güncelleme:** 9 Aralık 2026

Bu politika, EŞİK Android uygulamasının hangi bilgileri kullandığını, neden kullandığını ve nasıl silebileceğinizi açıklar. EŞİK'in geliştiricisi Salih Kurt'tur. Gizlilik soruları için: salih.kurt.1511@gmail.com.

## 1. Uygulamanın işleyişi

EŞİK; herkese açık RSS haber kaynaklarını derler, haberleri sunucu tarafında yapay zekâ ile özetler ve Android uygulamasında gösterir. Kullanıcı ayarları ve bazı tercihler cihazda saklanır. Yorum ve içerik bildirimi gibi özellikler Firebase hizmetlerini kullanır.

## 2. İşlenen bilgi türleri

- **Anonim uygulama kimliği:** Firebase Anonymous Authentication, uygulamanın yorum ve bildirim özelliklerini kötüye kullanıma karşı sınırlamak ve kullanıcının kendi içeriğini yönetebilmesini sağlamak için anonim bir Firebase kullanıcı kimliği oluşturabilir. Uygulama kullanıcıdan ad, soyad veya parola istemez.
- **Yorumlar ve bildirimler:** Kullanıcının yazdığı yorum metni, yorumun haber kimliği, anonim kullanıcı kimliği ve zaman bilgileri; ayrıca gönderilen içerik bildirimlerinin türü, hedefi, açıklaması ve zaman bilgileri Firestore'da işlenebilir.
- **AI asistan istekleri:** AI özelliği kullanıldığında soru metni ve uygulamadaki haber başlığı/özetlerinden oluşan bağlam, Firebase kimlik doğrulamasıyla korunan sunucu proxy'si üzerinden Google Gemini hizmetine gönderilir. Proxy, Gemini API anahtarını uygulama içine koymaz. Uygulama şu an hazır soru akışları sunar; serbest metinli sohbet özelliği ayrıca etkinleştirilmedikçe kullanıcıdan serbest sohbet metni alınmaz.
- **Cihazda saklanan tercihler:** Tema, uygulama içinden seçilen ülke/bölge/şehir, bildirim saati, veri tasarrufu, takip edilen anahtar kelimeler, favori radyo istasyonları ve benzeri ayarlar Android cihazındaki yerel depolamada tutulur. Uygulama konumunu GPS ile okumaz; kullanıcı konum kapsamını kendisi seçer.
- **Bildirimler:** Bildirim izni verilirse Android bildirimleri ve Firebase Cloud Messaging altyapısı kullanılabilir. Google/Firebase hizmetleri bildirim teslimi için gerekli cihaz ve token bilgilerini işleyebilir.
- **Teknik veriler:** Firebase, Google Play Services, Android ve barındırma sağlayıcıları hizmet güvenliği, kimlik doğrulama, isteklerin iletilmesi ve hata ayıklama kapsamında kendi teknik günlüklerini ve cihaz/ağ verilerini işleyebilir. EŞİK uygulamasında reklam SDK'sı veya uygulama içi reklam gösterimi bulunmaz.

## 3. Amaçlar ve hukuki dayanak

Bilgiler; uygulamanın temel özelliklerini sunmak, yorumları ve bildirimleri yönetmek, kötüye kullanımı önlemek, AI yanıtı üretmek, kullanıcı tercihlerini hatırlamak, güvenliği sağlamak ve yasal yükümlülükleri yerine getirmek için işlenir. Türkiye'de uygulanabilir mevzuat (6698 sayılı KVKK dahil) kapsamında gerekli hallerde açık rıza veya diğer geçerli işleme şartları esas alınır.

## 4. Üçüncü taraf hizmetleri

EŞİK şu hizmetlerle bağlantı kurabilir:
- **Google Firebase Authentication / Firestore / Cloud Messaging:** anonim kimlik doğrulama, yorum ve bildirim verileri, uygulama bildirimleri.
- **Google Gemini API:** AI özet yanıtları üretimi.
- **Google Cloud Functions / Cloud altyapısı:** Gemini proxy ve haber işleme backend'i.
- **Herkese açık RSS ve haber kaynakları:** haber başlıkları, özetler ve kaynak bağlantıları.

Bu sağlayıcıların kendi gizlilik ve veri işleme koşulları da geçerlidir. EŞİK, haber kaynaklarının kullanıcı tarafından açılan orijinal sayfalarının içerik ve gizlilik uygulamalarını kontrol etmez.

## 5. Saklama süresi

Uygulamanın mevcut backend tasarımında haber, olay zaman çizelgesi, yorum ve içerik bildirimi kayıtları için yedi günlük sona erme süresi tanımlanmıştır. Bu süre, ilgili Firestore temizleme işinin çalışması ve TTL yapılandırmasının etkin olması koşuluna bağlıdır. Anonim Firebase hesabı, kullanıcı silme işlemi yapılana kadar kalabilir. Cihazdaki tercihler, uygulama verisi temizlenene veya kullanıcı silme işlemini tamamlayana kadar saklanır. Google/Firebase ve diğer sağlayıcıların güvenlik günlükleri kendi saklama politikalarına tabi olabilir.

## 6. Verilerin paylaşılması

EŞİK kişisel verileri satmaz. Veriler, yalnızca yukarıda belirtilen hizmetleri çalıştırmak, güvenliği sağlamak veya yasal yükümlülüklere uymak için ilgili hizmet sağlayıcılarla paylaşılabilir. AI özelliği kullanıldığında soru ve haber bağlamı Google Gemini'ye iletilir.

## 7. Verilerin silinmesi ve haklarınız

Uygulama içindeki **Ayarlar > Hesabımı ve Tüm Verilerimi Kalıcı Olarak Sil** işlemi; oturum açmış anonim Firebase kullanıcısına ait yorum, bildirim ve desteklenen kullanıcı kayıtlarını, Firebase anonim hesabını ve cihazdaki yerel verileri silmeyi dener. İşlem başarısız olursa uygulama hata gösterir; yeniden kimlik doğrulama gerekebilir. Yedekler veya hizmet sağlayıcıların güvenlik kayıtları derhal silinmeyebilir.

Uygulamaya erişemiyorsanız [EŞİK dış hesap silme başvuru sayfasını](https://github.com/slhkurt/ESIK/blob/main/ACCOUNT_DELETION.md) kullanarak e-posta yoluyla talep gönderebilirsiniz. Ayarlar ekranından anonim Firebase UID'nizi kopyalayabilirsiniz. KVKK kapsamındaki erişim/düzeltme/silme başvuruları ve gizlilik soruları için **salih.kurt.1511@gmail.com** adresine başvurabilirsiniz. Başvuruda parola veya doğrulama kodu göndermeyin.

## 8. Çocukların gizliliği

EŞİK özellikle çocuklara yönelik tasarlanmamıştır. Ebeveyn/veli izni ve çocuklara yönelik uygulama gereklilikleri ayrıca değerlendirilmeden çocuklara yönelik hedefleme yapılmaz.

## 9. Güvenlik

Kimlik doğrulama, Firestore güvenlik kuralları, sunucu tarafında saklanan API anahtarları ve HTTPS bağlantıları gibi makul teknik önlemler uygulanır. İnternet üzerinden hiçbir aktarım veya depolama yöntemi mutlak güvenlik garantisi vermez.

## 10. Değişiklikler ve iletişim

Bu politika uygulama özellikleri veya yasal gereklilikler değiştikçe güncellenebilir. Güncel sürüm bu sayfada yayımlanır.

**İletişim:** Salih Kurt — salih.kurt.1511@gmail.com

> Yayın öncesi not: Bu metin depodaki mevcut uygulama kodu ve yapılandırmasına göre hazırlanmış taslaktır. Firebase/Cloud proje ayarları, gerçek veri akışları ve saklama/TTL yapılandırması üretimde doğrulanmadan hukuki uyumluluk garantisi vermez.
