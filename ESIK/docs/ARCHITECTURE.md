# EŞİK Step 1 Architecture

## Location contract
All screens, feed filters, news, event timelines and comments share one location value. Default scope is GLOBAL (Küresel). Selected locations use a canonical object such as {"scope":"CITY","countryCode":"TR","countryName":"Türkiye","region":"İstanbul","city":"Büyükçekmece"}. Python feed configuration and Firestore documents must preserve the same values.

## Retention
News, timeline items and comments each store publishedAtEpochMillis and expiresAtEpochMillis = publishedAtEpochMillis + 604800000. Firestore also stores Timestamp expiresAt and TTL must be enabled for each collection. Python cleanup is a server-side safety net; Android Room must independently filter expired records in every read and periodically delete them with WorkManager.

## Collections
- news/{newsId}
- events/{eventId}
- events/{eventId}/timeline/{timelineId}
- comments/{commentId}

Firebase service account JSON is server-only and must never be included in the Android app.