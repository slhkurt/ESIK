# EŞİK

Ücretsiz, açık kaynak kütüphanelerle geliştirilen AI destekli haber uygulaması.

- Android: `ESIK/android/`
- Python: `ESIK/backend/`
- GitHub Actions: `.github/workflows/esik_fetch_news.yml` (repo root; GitHub yalnızca bu konumu otomatik keşfeder)

Secrets: `GEMINI_API_KEY`, `FIREBASE_SERVICE_ACCOUNT_JSON`. Bu değerleri repoya yazmayın.

Backend testleri: `python -m pip install -r ESIK/backend/requirements.txt && python -m pytest ESIK/backend/test_scraper_logic.py -q`.

Her haber, olay zaman çizelgesi ve yorum 604800000 ms sonra sona erer. Firestore TTL için `expiresAt` alanı etkinleştirilmelidir.