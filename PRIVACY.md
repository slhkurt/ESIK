# EŞİK Gizlilik Politikası

**Son güncelleme:** 10 Aralık 2026

Bu politika, EŞİK Android uygulamasının hangi bilgileri kullandığını, neden kullandığını ve nasıl silebileceğinizi açıklar. EŞİK'in geliştiricisi Salih Kurt'tur. Gizlilik soruları için: salih.kurt.1511@gmail.com.

## 1. Uygulamanın işleyişi
EŞİK, herkese açık RSS kaynaklarından haberleri toplar, sunucu tarafında yapay zekâ ile özetler ve Android uygulamasında gösterir. Uygulamanın ana backend ve veritabanı Supabase'tir. Android Room yalnızca çevrimdışı önbellek ve cihaz içi durum için kullanılır.

## 2. İşlenen bilgi türleri
- Hesap bilgileri: Supabase Auth üzerinden e-posta/şifre, Google ile giriş veya misafir oturumu kullanılabilir. Giriş yöntemine bağlı olarak e-posta adresi, kullanıcı kimliği ve Google tarafından sağlanan temel profil bilgileri işlenebilir.
- Yorumlar ve bildirimler: yorum metni, haber kimliği, kullanıcı kimliği, görünen ad ve zaman bilgileri; ayrıca içerik bildirimlerinin türü, hedefi, açıklaması ve zaman bilgileri Supabase PostgreSQL'de saklanabilir.
- AI asistan istekleri: AI özelliği kullanıldığında soru metni ve uygulamadaki haber başlığı/özetlerinden oluşan bağlam, Supabase Edge Function üzerinden Google Gemini'ye gönderilir. Gemini API anahtarı sunucuda saklanır; Android uygulamasına gömülmez.
- Cihaz tercihleri: tema, kullanıcı tarafından seçilen ülke/bölge/şehir, bildirim saati, veri tasarrufu, takip edilen anahtar kelimeler, favoriler ve benzeri ayarlar cihazdaki yerel depolamada tutulabilir. Uygulama GPS konumunu kendiliğinden toplamaz.
- Bildirimler: mevcut sürüm cihaz üzerinde planlanan yerel bildirimleri kullanır. Firebase Cloud Messaging kullanılmaz.
- Teknik veriler: Supabase, Google Gemini, GitHub Actions, Android ve barındırma altyapıları hizmet güvenliği, kimlik doğrulama, isteklerin iletilmesi ve hata ayıklama kapsamında teknik günlükleri ve ağ verilerini işleyebilir. Uygulamada reklam SDK'sı bulunmaz.

## 3. Amaçlar ve hukuki dayanak
Bilgiler; uygulamanın temel özelliklerini sunmak, hesap ve oturumları yönetmek, yorumları ve bildirimleri işlemek, kötüye kullanımı önlemek, AI yanıtı üretmek, kullanıcı tercihlerini hatırlamak, güvenliği sağlamak ve yasal yükümlülükleri yerine getirmek için işlenir. Türkiye'de uygulanabilir mevzuat (6698 sayılı KVKK dahil) kapsamında geçerli işleme şartları esas alınır.

## 4. Üçüncü taraf hizmetleri
- Supabase Auth / PostgreSQL / Edge Functions: hesap, kullanıcı içeriği, veri depolama ve sunucu işlevleri.
- Google Gemini API: kullanıcı AI isteği ve haber bağlamından yanıt üretimi.
- GitHub Actions: RSS haberlerini zamanlanmış şekilde toplama ve veritabanına aktarma.
- Herkese açık RSS ve haber kaynakları: haber başlıkları, özetler ve kaynak bağlantıları.

Bu sağlayıcıların kendi gizlilik ve veri işleme koşulları da geçerlidir.

## 5. Saklama süresi
Haberler, olay zaman çizelgeleri, yorumlar ve içerik bildirimleri için yedi günlük sona erme süresi tanımlanmıştır. Sunucu tarafındaki temizlik görevi ve Android cihazdaki önbellek temizliği bu sürenin uygulanmasına yardımcı olur. Hesap verileri kullanıcı hesabı silinene kadar saklanır. Hizmet sağlayıcıların güvenlik günlükleri kendi saklama politikalarına tabi olabilir.

## 6. Verilerin paylaşılması
EŞİK kişisel verileri satmaz. Veriler, yalnızca belirtilen hizmetleri çalıştırmak, güvenliği sağlamak veya yasal yükümlülüklere uymak için ilgili hizmet sağlayıcılarla paylaşılabilir. AI özelliği kullanıldığında soru ve haber bağlamı Google Gemini'ye iletilir.

## 7. Verilerin silinmesi ve haklarınız
Uygulama içindeki Ayarlar > Hesabımı ve Tüm Verilerimi Kalıcı Olarak Sil işlemi, oturum açmış Supabase kullanıcısının hesabını silmeyi ve ilişkili kullanıcı kayıtlarını veritabanından kaldırmayı dener. İşlem başarısız olursa uygulama hata gösterir; yeniden giriş gerekebilir. Cihazdaki yerel uygulama verileri de temizlenir. Yedekler veya hizmet sağlayıcıların güvenlik kayıtları derhal silinmeyebilir.

Uygulamaya erişemiyorsanız EŞİK hesap silme başvuru sayfasını kullanabilirsiniz: https://github.com/slhkurt/ESIK/blob/main/ACCOUNT_DELETION.md. Gizlilik ve KVKK kapsamındaki başvurular için salih.kurt.1511@gmail.com adresine yazın. Parola veya doğrulama kodu göndermeyin.

## 8. Çocukların gizliliği
EŞİK özellikle çocuklara yönelik tasarlanmamıştır. Çocuklara yönelik hedefleme yapılmaz.

## 9. Güvenlik
Kimlik doğrulama, PostgreSQL Row Level Security (RLS), HTTPS bağlantıları ve sunucu tarafında saklanan gizli anahtarlar gibi makul teknik önlemler uygulanır. Hiçbir internet aktarımı veya depolama yöntemi mutlak güvenlik garantisi vermez.

## 10. Değişiklikler ve iletişim
Bu politika uygulama özellikleri veya yasal gereklilikler değiştikçe güncellenebilir. Güncel sürüm bu sayfada yayımlanır.

**İletişim:** Salih Kurt — salih.kurt.1511@gmail.com

> Yayın öncesi not: Bu metin uygulamanın Supabase geçiş mimarisine göre hazırlanmıştır. Play Console'a sunulmadan önce canlı Auth sağlayıcıları, veri akışları ve saklama görevleri test edilmelidir.