# EŞİK — GitHub ve Android yayın rehberi

## Backend mimarisi
EŞİK'in tek backend'i Supabase'tir. Auth, PostgreSQL, RLS ve Edge Functions kullanılır. Android Room çevrimdışı önbellektir. Firebase Auth, Firestore ve FCM uygulama bağımlılığı değildir.

## Gerekli secrets
- ANDROID_KEYSTORE_BASE64, ANDROID_KEYSTORE_PASSWORD, ANDROID_KEY_ALIAS, ANDROID_KEY_PASSWORD
- GOOGLE_WEB_CLIENT_ID
- SUPABASE_SERVICE_ROLE_KEY (haber pipeline'ı)
- GEMINI_API_KEY (haber pipeline'ı)

Supabase Edge Function Secrets bölümünde ayrıca GEMINI_API_KEY tanımlanmalıdır. ESIK_RSS_FEEDS_JSON isteğe bağlı repository variable'dır.

## Google OAuth
Google Cloud Console'daki Web OAuth client ID/secret Supabase Auth > Providers > Google alanlarına eklenir. Supabase'in gösterdiği callback URL Google OAuth redirect URI listesine eklenir. Android uygulaması Web Client ID kullanır.

## Haber otomasyonu
esik_fetch_news.yml 15 dakikada bir test ve RSS/Gemini/Supabase işleme akışını çalıştırır. Otomasyonun gerçek veri yazabilmesi için SUPABASE_SERVICE_ROLE_KEY ve GEMINI_API_KEY gereklidir. Backend testleri tek başına dış servis yazımını doğrulamaz.

## Android release
GitHub Actions EŞİK Android CI test, lint ve debug build yapar. İmzalı release workflow'u keystore secrets ve GOOGLE_WEB_CLIENT_ID gerektirir. Unsigned AAB ön kontrolü, Play'e gönderim anlamına gelmez.

## Eski veriler
Firebase'de geçmiş kullanıcı verisi varsa, migrate-firebase-to-supabase.yml workflow'u manuel onayla çalıştırılır. Bu işlem eski Firebase verisini silmez. Firebase hesapları e-posta eşleşmesiyle Supabase kullanıcılarına bağlanır; eşleşmeyen kullanıcı kimlikleri legacy alanlarda korunur. Eski Firebase projesini dışa aktarım ve hesap eşleştirmesi doğrulanmadan kapatmayın.