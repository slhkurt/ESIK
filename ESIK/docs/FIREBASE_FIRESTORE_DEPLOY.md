# EŞİK — Firebase Firestore dağıtımı (GitHub Actions)

Bu depo Firestore güvenlik kurallarını ve sorgu indekslerini içerir. Bunların depoda bulunması, canlı Firebase projesine dağıtıldıkları anlamına gelmez.

## GitHub Actions secrets

Repository → Settings → Secrets and variables → Actions bölümünde şu iki **repository secret** tanımlanmalıdır:

- `FIREBASE_PROJECT_ID`: Firebase projesinin Project ID değeri (görünen proje adı değil).
- `FIREBASE_SERVICE_ACCOUNT_JSON`: yalnızca bu proje için yetkilendirilmiş Google Cloud service-account JSON anahtarının tamamı.

JSON anahtarını sohbete, depoya veya issue/PR yorumlarına koymayın. Service account'a Firestore Rules dağıtımı ve Firestore index yönetimi için gereken en az yetki verilmelidir. Gerekli IAM rolleri Google Cloud Console'da proje yöneticisi tarafından atanmalıdır.

## Çalıştırma

1. GitHub → Actions → **EŞİK — Deploy Firestore Rules and Indexes**.
2. **Run workflow** seçin.
3. Onay alanına tam olarak `DEPLOY` yazın.
4. Çalışma başarılı olursa `firestore.rules` ve `firestore.indexes.json` yapılandırmaları secret içindeki projeye gönderilir.

Workflow yalnızca elle başlatılır; normal push/PR işlemleri canlı veritabanı kurallarını değiştirmez. Dağıtım hedefi, service-account JSON içindeki `project_id` ile ayrıca eşleştirilir.

## Önemli

- Önce Firebase Console'da doğru proje ve Firestore database'in oluşturulduğunu doğrulayın.
- Firestore TTL politikaları bu workflow tarafından yapılandırılmaz. Kodun kullandığı `expiresAt` alanları için TTL gerekiyorsa Firebase Console'da ilgili collection group TTL politikalarını ayrıca etkinleştirin.
- Bu workflow Gemini proxy veya haber toplama backend'ini dağıtmaz; yalnızca Firestore rules ve indexes dağıtır.
- Canlı deploy öncesinde kuralları Firebase Emulator Suite veya test projesinde doğrulayın.
