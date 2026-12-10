# EŞİK

Ücretsiz, açık kaynak kütüphanelerle geliştirilen AI destekli haber uygulaması.

- Android: ESIK/android/
- Haber toplama ve AI: ESIK/backend/
- Supabase SQL migrations: supabase/migrations/
- Supabase Edge Functions: supabase/functions/
- GitHub Actions: .github/workflows/

## Tek backend mimarisi

Supabase, Eşik'in tek backend ve veritabanıdır:
- Supabase Auth: e-posta/şifre, Google ID token ve misafir oturumları.
- PostgreSQL: haberler, olay zaman çizelgeleri, yorumlar, kullanıcı bildirimleri, profiller, tercihler ve sohbet kayıtları.
- Edge Functions: kimlik doğrulamalı Gemini proxy ve hesap silme.
- RLS: kullanıcıya ait verilerin UID ile sınırlandırılması.
- Android Room: yalnızca çevrimdışı önbellek ve cihaz içi durum.

Firebase Authentication, Firestore, Firebase Messaging ve Google Services Gradle eklentisi uygulama bağımlılığı değildir. Haberler GitHub Actions üzerinden Supabase'e yazılır. Android yalnızca publishable key kullanır; service-role anahtarı hiçbir zaman Android'e eklenmez.

## GitHub Actions secrets
- GEMINI_API_KEY: haber özetleme için Google Gemini anahtarı.
- SUPABASE_SERVICE_ROLE_KEY: yalnızca Eşik haber pipeline'ının sunucu tarafı yazma anahtarı.
- QA_SUPABASE_SERVICE_ROLE_KEY: isteğe bağlı; merkezi QA_TEST_MANAGER Supabase projesine raporlama için kullanılır. Eşik projesinin anahtarıyla karıştırılmamalıdır.
- ANDROID_KEYSTORE_BASE64, ANDROID_KEYSTORE_PASSWORD, ANDROID_KEY_ALIAS, ANDROID_KEY_PASSWORD: imzalı Android App Bundle üretimi.
- GOOGLE_WEB_CLIENT_ID: Google native sign-in için Google Cloud Web OAuth Client ID.

Repository variable ESIK_RSS_FEEDS_JSON isteğe bağlı özel RSS kaynak listesidir. Boşsa backend varsayılan RSS kaynaklarını kullanır.

Supabase Edge Function Secrets: GEMINI_API_KEY zorunludur; GEMINI_MODEL isteğe bağlıdır ve varsayılan gemini-2.5-flash'tir.

SUPABASE_URL ve publishable key Android Gradle yapılandırmasında yer alır; publishable key gizli anahtar değildir. SUPABASE_SERVICE_ROLE_KEY hiçbir istemciye veya Git deposuna yazılmaz.

## Haber saklama ve güvenlik

Haberler, olay zaman çizelgeleri, yorumlar ve kullanıcı bildirimleri yayın/oluşturma zamanından itibaren en fazla yedi gün saklanır. Haber RSS girdileri doğrulanabilir yayın zamanı, yayıncı ve orijinal kaynak bağlantısı olmadan yayımlanmaz. Yalnızca sunucu rolü haber tablolarına yazabilir. Kullanıcı tablolarında RLS zorunludur.

## Eski Firebase verisini bir defaya mahsus aktarma

Eski Firestore kayıtlarını korumak gerekiyorsa GitHub Actions içindeki migrate-firebase-to-supabase.yml akışını elle çalıştırıp onay alanına MIGRATE yaz. Bunun için FIREBASE_SERVICE_ACCOUNT_JSON ve SUPABASE_SERVICE_ROLE_KEY secrets gerekir. Aktarım eski Firebase verisini silmez. Eski Firebase projesini ancak aktarım sayıları ve kullanıcı eşleştirmesi doğrulandıktan sonra kapat.

## Android QA otomasyonu

- PR kontrolleri bir Pixel 7 / Android 15 emülatöründe uygulamanın kurulup açılmasını doğrular.
- 12 profilin tamamını çalıştırmak için GitHub Actions içindeki **EŞİK — Shared App QA** akışında **Run workflow** seç. Bu akış Pixel 2'den Pixel 7'ye kadar tanımlı 12 cihaz profilini kullanır.
- Debug APK ve cihaz tanılama çıktıları GitHub Actions artifact'ı olarak saklanır.
- Merkezi QA_TEST_MANAGER veritabanına sonuç kaydı için EŞİK deposunda `QA_SUPABASE_SERVICE_ROLE_KEY` secret'ı gerekir. Bu anahtar yalnızca QA_TEST_MANAGER projesine ait olmalıdır; EŞİK service-role anahtarını burada kullanma.

## Testler
Backend:
python -m pip install -r ESIK/backend/requirements.txt
python -m py_compile ESIK/backend/scraper_ai.py
python -m pytest ESIK/backend/test_scraper_logic.py -q

Android CI; birim testleri, lint ve debug/release paket ön kontrollerini çalıştırır. Play'e gönderimden önce canlı Supabase Auth (e-posta/Google/misafir), Edge Function secret'ları, RSS pipeline ve imzalı AAB doğrulanmalıdır.