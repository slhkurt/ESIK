# Supabase migration and production setup

Project: ESIK (urvwwvjkaqccmfnybklh)

## Already deployed
- PostgreSQL schema and indexes for news, event timelines, comments, reports, profiles, preferences, chat and article engagement.
- RLS enabled on all public tables and explicit Data API grants.
- SECURITY DEFINER execution on the unrelated helper rls_auto_enable() revoked from PUBLIC, anon and authenticated.
- Edge Functions gemini-proxy and delete-account deployed with JWT verification enabled.

## Required dashboard setup
1. In Authentication > Sign-in / Providers, enable Email and Anonymous sign-ins.
2. Configure Google provider using the existing Google Cloud OAuth Web Client ID and Client Secret. Add the Supabase callback URL shown in the dashboard to the Google OAuth authorized redirect URIs. The Android app uses the Web Client ID, not the Android client ID.
3. Add GEMINI_API_KEY to Edge Functions > Secrets. Optionally add GEMINI_MODEL=gemini-2.5-flash.
4. Confirm email confirmation and redirect settings match the product's sign-up flow. Android upgrades a guest account to email/password or links a Google ID token so the same Supabase UID and its data are preserved.
5. Verify the Supabase Data API is enabled. The migration explicitly grants only the table operations needed by authenticated users; RLS still enforces ownership.

## GitHub Actions secrets and variables
Required secrets:
- SUPABASE_SERVICE_ROLE_KEY (Eşik news ingestion only; never expose to Android)
- QA_SUPABASE_SERVICE_ROLE_KEY (optional, only for the separate central QA_TEST_MANAGER Supabase project; do not use the Eşik project key here)
- GEMINI_API_KEY (news ingestion)
- GOOGLE_WEB_CLIENT_ID (native Android Google sign-in)
- Existing Android signing secrets for Play release.

The Supabase URL is fixed in the ESIK workflow and Android Gradle config. ESIK_RSS_FEEDS_JSON remains an optional repository variable.

## Supabase Edge Functions
Deploy with Supabase CLI v2:
- supabase link --project-ref urvwwvjkaqccmfnybklh
- supabase functions deploy gemini-proxy --project-ref urvwwvjkaqccmfnybklh
- supabase functions deploy delete-account --project-ref urvwwvjkaqccmfnybklh

The functions are also deployed directly to the connected project from this migration.

## Legacy Firebase data and identity migration
The Android runtime and news pipeline no longer use Firebase. A one-time data bridge is included: the workflow migrate-firebase-to-supabase.yml reads the legacy FIREBASE_SERVICE_ACCOUNT_JSON and writes unexpired news, events/timelines, comments, reports, chat messages and preferences into Supabase. It matches Firebase accounts to existing Supabase accounts by email; unmatched UIDs and preferences are preserved in restricted legacy tables. Firebase password hashes are not imported. Users should create a new Supabase account with the same verified email address or sign in with Google using that same email; the migration then maps their old Firebase UID to the Supabase UID. Run the workflow manually with the confirmation input MIGRATE only after SUPABASE_SERVICE_ROLE_KEY is added. The workflow never deletes the old Firebase project or data. Verify imported counts and account mapping before disabling the old project.
