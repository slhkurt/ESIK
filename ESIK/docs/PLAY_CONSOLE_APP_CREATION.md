# Google Play Console — EŞİK uygulama kaydı

Package ID: com.esik.app
Uygulama: EŞİK
Platform: Android

## Yayın öncesi zorunlu kontroller
- [ ] Play Console uygulaması doğru paket kimliğiyle açıldı.
- [ ] Supabase Auth e-posta ve Google sağlayıcıları test edildi; misafir oturumu etkin.
- [ ] Supabase PostgreSQL RLS ve Edge Function JWT doğrulaması test edildi.
- [ ] Gemini API key Supabase Edge Function Secrets bölümüne eklendi.
- [ ] GitHub Actions SUPABASE_SERVICE_ROLE_KEY ve GEMINI_API_KEY secrets eklendi.
- [ ] GOOGLE_WEB_CLIENT_ID release secret olarak tanımlandı; Google Cloud OAuth redirect URI Supabase callback adresiyle eşleşiyor.
- [ ] İmzalı AAB oluşturuldu, gerçek cihazda test edildi ve Play Console'a yüklendi.
- [ ] Gizlilik ve hesap silme sayfaları herkese açık açılıyor.

## GitHub release secrets
ANDROID_KEYSTORE_BASE64, ANDROID_KEYSTORE_PASSWORD, ANDROID_KEY_ALIAS, ANDROID_KEY_PASSWORD, GOOGLE_WEB_CLIENT_ID.

## Supabase secrets
GitHub: SUPABASE_SERVICE_ROLE_KEY, GEMINI_API_KEY. Supabase Edge Function: GEMINI_API_KEY. Service-role key Android uygulamasına konulmaz.

Google Play Data Safety ve App Access beyanları, üretim uygulamasının gerçek veri akışlarıyla karşılaştırılmadan onaylanmamalıdır.