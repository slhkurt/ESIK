# EŞİK — Google Play Data Safety / App Access ön taslağı

**Durum:** Supabase geçiş kodu ve veritabanı tasarımına dayalı ön taslak. Play Console'a gönderilmeden önce canlı Auth sağlayıcıları, Edge Function secrets, gerçek veri akışı ve SDK davranışı doğrulanmalıdır.

## Hesap ve kimlik
- Supabase Auth: e-posta/şifre, Google ID token ve misafir oturumu.
- Kullanıcı kimliği: Supabase UUID; yorum, rapor ve hesap silme işlemlerinde kullanılır.
- Google girişinde sağlayıcının temel profil bilgileri Supabase Auth tarafından işlenebilir.

## Kullanıcı tarafından oluşturulan içerik
- Haber yorumları ve içerik raporları Supabase PostgreSQL'de saklanabilir.
- AI asistanına gönderilen soru metni ve haber bağlamı Supabase Edge Function üzerinden Google Gemini'ye iletilir.
- Kullanıcı ayarlarının önemli bölümü cihazda yerel olarak saklanır.

## Cihaz ve konum
Manifestte GPS konum izni yoktur. Kullanıcı ülke/bölge/şehir seçimini kendisi yapar; GPS ile konum toplama beyanı yapılmamalıdır.

## Üçüncü taraf hizmetleri
- Supabase Auth, PostgreSQL ve Edge Functions.
- Google Gemini API.
- GitHub Actions ile zamanlanmış RSS haber işleme.
- Herkese açık RSS ve haber kaynakları.

Uygulamada reklam SDK'sı veya Firebase Analytics/Crashlytics bağımlılığı bulunmamalıdır. Firebase Cloud Messaging kaldırılmıştır; cihazdaki yerel bildirimler kullanılabilir.

## Hesap silme
Uygulama içi hesap silme Supabase Auth kullanıcısını siler ve ilişkili kullanıcı tablolarını foreign-key cascade ile temizler. Dış başvuru: ACCOUNT_DELETION.md.

## Saklama
Haber, olay zaman çizelgesi, yorum ve rapor kayıtları için 7 günlük sona erme tasarımı vardır. Gerçek saklama beyanı, canlı temizlik görevlerinin çalıştığı doğrulandıktan sonra yapılmalıdır.