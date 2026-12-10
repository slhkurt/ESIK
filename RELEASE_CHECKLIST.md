# EŞİK — Release checklist

## Backend / Supabase
- [ ] Supabase project healthy; all SQL migrations tracked.
- [ ] Auth email/anonymous and Google provider configured.
- [ ] Edge Function GEMINI_API_KEY secret set.
- [ ] Security advisor clean; RLS active on all exposed user tables.
- [ ] GitHub SUPABASE_SERVICE_ROLE_KEY and GEMINI_API_KEY configured.
- [ ] News ingestion to Supabase manually verified.
- [ ] Legacy Firebase data migration completed if old records must be preserved.

## Android
- [ ] Firebase SDK and Google Services plugin removed.
- [ ] Supabase Auth email, Google token linking and anonymous session verified.
- [ ] News, comments, timeline, reports and account deletion use Supabase.
- [ ] Offline Room cache, local notifications, TTS and widgets verified.
- [ ] Debug CI, tests and lint pass.

## Play release
- [ ] Android signing secrets configured.
- [ ] GOOGLE_WEB_CLIENT_ID set in release secrets.
- [ ] Signed AAB generated with increasing versionCode.
- [ ] Privacy, account deletion and publisher pages publicly accessible.
- [ ] Data Safety and App Access declarations checked against the production build.

Do not declare the app production-ready until the required Supabase dashboard settings and secrets have been verified.