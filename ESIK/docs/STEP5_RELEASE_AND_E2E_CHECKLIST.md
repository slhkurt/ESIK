# EŞİK — Release ve uçtan uca test kontrol listesi

## Supabase
- [ ] Auth Email ve Anonymous sign-in etkin.
- [ ] Google provider Web Client ID/Secret ile yapılandırıldı ve callback URI doğrulandı.
- [ ] PostgreSQL tabloları ve migration sürümleri Supabase projesinde mevcut.
- [ ] Bütün kullanıcı tablolarında RLS açık; security advisor uyarısı yok.
- [ ] GEMINI_API_KEY Edge Function secret olarak eklendi.
- [ ] gemini-proxy ve delete-account JWT doğrulamasıyla çalışıyor.
- [ ] Haberler, olay zaman çizelgesi, yorumlar ve raporlar yedi günlük süreyle temizleniyor.

## Android
- [ ] E-posta kayıt/giriş ve misafir hesabını e-posta ile yükseltme test edildi.
- [ ] Google ID token mevcut misafir hesaba link ediliyor.
- [ ] Haber akışı Supabase'ten yükleniyor.
- [ ] Haber detayında yorumlar ve olay zaman çizelgesi Supabase'ten yenileniyor.
- [ ] Yorum ekleme, rapor gönderme ve hesap silme test edildi.
- [ ] Yerel bildirimler, TTS, widget, paylaşım ve deep link test edildi.
- [ ] Offline Room önbelleği ve 7 günlük saklama test edildi.

## GitHub Actions
- [ ] Python backend tests ve compile başarılı.
- [ ] Android unit tests, lint ve assembleDebug başarılı.
- [ ] RSS pipeline için SUPABASE_SERVICE_ROLE_KEY ve GEMINI_API_KEY mevcut.
- [ ] RSS → Gemini → Supabase yazma işlemi manuel tetiklenerek doğrulandı.
- [ ] Eski Firebase verisi gerekiyorsa tek seferlik migration workflow'u çalıştırıldı ve kayıt sayıları doğrulandı.

## Google Play
- [ ] İmzalı AAB üretildi ve versionCode artırıldı.
- [ ] Gizlilik politikası ve hesap silme URL'si dışarıdan açılıyor.
- [ ] Data Safety, App Access, içerik derecelendirmesi ve mağaza metinleri gerçek uygulamayla eşleşiyor.
- [ ] Test cihazlarında temiz kurulum ve güncelleme testi yapıldı.

Firebase projesi, veri aktarımı ve hesap eşleştirmesi doğrulanmadan silinmemelidir. Supabase secrets ve OAuth provider yapılandırması tamamlanmadan uygulama yayına hazır sayılmaz.