# EŞİK Google Play yayın kontrol listesi

## GitHub / derleme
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
- [ ] Haber toplama workflow'u gerçek Firestore'a veri yazabildi

## Google Play Console
- [ ] Geliştirici hesabı ve uygulama kaydı tamam
- [ ] Paket kimliği `com.esik.app`
- [ ] Uygulama adı, dil, ücretsiz/ücretli seçimi, destek e-postası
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
