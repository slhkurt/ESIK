# EŞİK — Gemini AI ve Supabase Edge Function

Gemini API anahtarı Android uygulamasına eklenmez. Uygulama, Supabase Auth oturum JWT'siyle Supabase Edge Function gemini-proxy'yi çağırır. Function JWT'yi doğrular, istek boyutunu sınırlar ve sunucu tarafındaki GEMINI_API_KEY ile Google Gemini API'ye istek gönderir.

## Kurulum
1. Supabase Dashboard > Edge Functions > Secrets bölümüne GEMINI_API_KEY ekleyin.
2. İsteğe bağlı GEMINI_MODEL değerini gemini-2.5-flash olarak belirleyin.
3. Authentication > Providers altında Email, Anonymous ve Google girişlerini etkinleştirin.
4. Google provider için Web OAuth Client ID ve Client Secret girin. Supabase callback URL'sini Google Cloud Console'a ekleyin.
5. Android uygulamasında Supabase URL ve publishable key kullanılır; service-role key hiçbir zaman istemciye konulmaz.

## Güvenlik
- gemini-proxy verify_jwt=true ile dağıtılmıştır.
- İstekler yalnızca geçerli Supabase JWT'si ile kabul edilir.
- İstek boyutu ve metin uzunluğu sınırlandırılır.
- Gemini API anahtarı yalnızca Edge Function Secrets içinde tutulur.
- AI yanıtı hata verirse uygulama son 7 günlük yerel haber önbelleğinden sınırlı özet sunar.

Edge Function kaynakları supabase/functions/gemini-proxy/index.ts içinde tutulur.