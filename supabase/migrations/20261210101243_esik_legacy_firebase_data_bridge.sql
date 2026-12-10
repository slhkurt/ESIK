alter table public.news_comments alter column author_id drop not null;
alter table public.news_comments add column if not exists legacy_author_id text;
alter table public.user_reports alter column reporter_uid drop not null;
alter table public.user_reports add column if not exists legacy_reporter_uid text;
alter table public.chat_messages alter column user_id drop not null;
alter table public.chat_messages add column if not exists legacy_user_id text;

create table if not exists public.legacy_firebase_user_map (
  firebase_uid text primary key,
  supabase_user_id uuid references auth.users(id) on delete set null,
  mapped_at timestamptz not null default now()
);
create table if not exists public.legacy_user_preferences (
  firebase_uid text primary key,
  preferences jsonb not null default '{}'::jsonb,
  updated_at timestamptz not null default now()
);
alter table public.legacy_firebase_user_map enable row level security;
alter table public.legacy_user_preferences enable row level security;
revoke all on public.legacy_firebase_user_map, public.legacy_user_preferences from anon, authenticated;
grant all on public.legacy_firebase_user_map, public.legacy_user_preferences to service_role;
