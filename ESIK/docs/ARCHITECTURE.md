# EŞİK — Supabase-first architecture

## Backend ownership
Supabase is the only backend and system of record. Firebase Authentication, Firestore, Cloud Messaging and Google Services are not runtime dependencies.
- Supabase Auth owns permanent and anonymous user identities.
- PostgreSQL owns public news, event timelines, comments, reports, profiles, preferences, conversations and engagement records.
- Supabase Edge Functions own privileged account deletion and authenticated Gemini proxy operations.
- GitHub Actions runs the RSS/AI pipeline with a server-only service-role key.
- Android Room is an offline cache, not a competing backend.

## Location contract
All screens, feed filters, news and event timelines share one location value. Default scope is GLOBAL (Küresel). Selected locations use a canonical object such as {scope:CITY,countryCode:TR,country:Türkiye,region:İstanbul,city:Büyükçekmece}. Python feed configuration and PostgreSQL rows preserve these values.

## Retention
News, timeline items, comments and reports store published/created and expiry epoch milliseconds. The expiry interval is exactly 604800000 ms. The backend pipeline deletes expired server records; Android Room independently filters and periodically removes expired cached rows.

## PostgreSQL tables
public.news_articles, public.events, public.event_timeline, public.news_comments, public.user_reports, public.user_profiles, public.user_preferences, public.chat_conversations, public.chat_messages, public.article_engagements.

All exposed tables have RLS enabled. Public news reads require an authenticated Supabase session (including explicitly enabled anonymous Auth users). News writes are service-role only. User data policies compare owner columns with auth.uid().

## Edge Functions
- gemini-proxy: requires a valid Supabase JWT; Gemini API key remains server-side.
- delete-account: validates the caller's Supabase JWT, deletes the Auth user with the admin API, and relies on foreign-key cascades for owned records.

## Android
The Android app uses supabase-kt for Auth, PostgREST and Edge Functions. It uses only the publishable key. Google native sign-in uses the Google Web OAuth client ID; the Google provider must be configured in Supabase Auth. Room remains the offline cache.