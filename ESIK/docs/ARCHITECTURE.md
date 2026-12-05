# EŞİK Step 1 Architecture

## Location contract
All screens, feed filters, news, event timelines and comments share one location value. Default scope is GLOBAL (Küresel). Selected locations use a canonical object such as {"scope":"CITY","countryCode":"TR","countryName":"Türkiye","region":"İstanbul","city":"Büyükçekmece"}. Python feed configuration and Firestore documents must preserve the same values.

## Retention
News, timeline items and comments each store publishedAtEpochMillis and expiresAtEpochMillis = publishedAtEpochMillis + 604800000. Firestore also stores Timestamp expiresAt and TTL must be enabled for each collection. Python cleanup is a server-side safety net; Android Room must independently filter expired records in every read and periodically delete them with WorkManager.

## Collections
- news_articles/{newsId}
- events/{eventId}
- events/{eventId}/timeline/{timelineId}
- news_comments/{commentId}
- user_reports/{reportId}

Firebase service account JSON is server-only and must never be included in the Android app.

## Android / backend Firestore contract
The RSS pipeline writes only to `news_articles`. Every document exposes the flat fields consumed by Android: `title`, `summary`, `category`, `sourceName`, `sourceUrl`, `sourceComparisonNote`, `verifiedSourceCount`, `storyClusterId`, `countryCode`, `country`, `region`, `city`, `publishedAtEpochMillis` and `expiresAtEpochMillis`. The three generated summary bullets are also retained in `summaryBullets`. The root `news_comments` collection stores comments; `user_reports` stores user reports. `firestore.rules` denies client-side news writes and scopes user-owned data by authenticated UID.
