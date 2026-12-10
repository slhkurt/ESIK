# EŞİK Google Play yayın kontrol listesi

## GitHub / derleme
- [ ] PR #12 politika düzeltmeleri PR #10 release pipeline dalına birleştirildi
- [ ] PR #12 Android CI ve backend pytest başarılı
- [ ] PR #10 içindeki Android CI başarılı
- [ ] Shared App QA başarılı (emülatör açılış testi dahil)
- [ ] Release lint ve unit test başarılı
- [ ] İmzasız AAB ön kontrol artifact'i oluştu
- [ ] Firebase ve Gemini release secrets güvenli şekilde eklendi
- [ ] Upload keystore oluşturuldu ve yedeklendi
- [ ] İmzalı AAB workflow başarılı; artifact indirildi
- [ ] AAB gerçek cihazda test edildi (internal test)

## Firebase / backend
- [ ] Firebase Android app applicationId `com.esik.app`
- [ ] `google-services.json` GitHub Secret olarak eklendi
- [ ] Anonymous Authentication etkin
- [ ] `FIREBASE_PROJECT_ID` ve uygun yetkili `FIREBASE_SERVICE_ACCOUNT_JSON` secrets eklendi
- [ ] Firestore rules ve indexes Actions workflow'u ile canlı projeye deploy edildi
- [ ] Firestore TTL politikaları gereken collection group'lar için ayrıca etkinleştirildi
- [ ] Backend servis hesabı least-privilege yetkilerle oluşturuldu
- [ ] `GEMINI_API_KEY` secret eklendi
- [ ] Gemini proxy deploy edildi; Firebase ID token doğrulaması canlıda test edildi
- [ ] `ESIK_GEMINI_PROXY_URL` secret eklendi
- [ ] `GEMINI_API_KEY` ve `FIREBASE_SERVICE_ACCOUNT_JSON` Actions secrets dolu; ikisi de son workflow loglarında boş değil
- [ ] Haber toplama workflow'u gerçek Firestore'a veri yazabildi
- [ ] RSS kaydı yayın tarihi/güncelleme tarihi olmadan içeri alınmıyor
- [ ] Haber kartı ve detayında kaynak yayıncı, orijinal bağlantı ve tarih görünür; yazar varsa gösterilir
- [ ] Uygulama örnek/seed haber göstermiyor; eski seed kayıtları temizleniyor
- [ ] 7 günlük içerik saklama penceresi ve düzenli güncelleme gerçek Firestore verisiyle doğrulandı

## Google Play Console
- [ ] Geliştirici hesabı ve uygulama kaydı tamam
- [ ] Paket kimliği `com.esik.app`
- [ ] Uygulama adı, dil, ücretsiz/ücretli seçimi, destek e-postası
- [ ] Haberler ve Dergiler beyanı tamamlandı (üçüncü taraf haber toplayıcısı: evet; haberler/güncel olaylar)
- [ ] Haberler ve Dergiler iletişim URL'si herkese açık, yayıncı adı ve e-posta gösteriyor
- [ ] Editoryal ilkeler ve kaynak politikası bağlantısı erişilebilir
- [ ] Gizlilik politikası herkese açık standart HTTPS web sayfasında
- [ ] Veri güvenliği formu gerçek SDK/veri akışına göre tamam
- [ ] Reklam beyanı: bu kod dalında reklam SDK'sı kaldırıldığı için "reklam yok"
- [ ] Hedef kitle ve içerik derecelendirmesi
- [ ] Uygulama erişim talimatları (gerekiyorsa)
- [ ] Mağaza açıklaması, simge, ekran görüntüleri, özellik grafiği
- [ ] Play App Signing etkin
- [ ] Internal/closed test release oluşturuldu
- [ ] Pre-launch report ve gerçek cihaz kontrolleri incelendi
- [ ] Production access koşulları karşılandı

## Gerçek kullanıcı testi
- [ ] Haber akışı ve kaynak bağlantıları
- [ ] AI yanıtı / yerel fallback
- [ ] Konum tercihi (manuel seçim)
- [ ] Yorum oluşturma, silme ve raporlama
- [ ] Bildirim izni ve teslimi
- [ ] Radyo/sesli oynatma ve arka plan davranışı
- [ ] Hesap ve yerel verilerin silinmesi
- [ ] Çevrimdışı ve zayıf ağ senaryoları

## Henüz otomatik tamamlanamayacak işler
Google Play Console hesabı, Firebase projesi, özel anahtar/parolalar, mağaza görselleri ve gerçek cihaz testi kullanıcıya/hesap sahibine bağlıdır. Bu işlemler yapılmadan "yayına hazır" veya "yayınlandı" denemez.
