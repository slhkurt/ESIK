-- EŞİK: Firebase replacement schema. All client access is scoped by Supabase Auth + RLS.
create extension if not exists pgcrypto;

create table if not exists public.news_articles (
  id text primary key, title text not null, summary text not null,
  summary_bullets text[] not null default '{}', category text not null default 'Gündem',
  image_url text, source_name text not null, author_name text not null default '',
  source_url text not null, source_comparison_note text not null default '',
  verified_source_count integer not null default 1 check (verified_source_count >= 1),
  story_cluster_id text not null, country_code text not null default '',
  country text not null default 'Küresel', region text not null default '', city text not null default '',
  published_at_epoch_millis bigint not null check (published_at_epoch_millis > 0),
  expires_at_epoch_millis bigint not null,
  created_at timestamptz not null default now(), updated_at timestamptz not null default now(),
  constraint news_articles_expiry_check check (expires_at_epoch_millis = published_at_epoch_millis + 604800000),
  constraint news_articles_source_url_check check (source_url ~ '^https?://')
);

create table if not exists public.events (
  story_cluster_id text primary key, title text not null,
  published_at_epoch_millis bigint not null, expires_at_epoch_millis bigint not null,
  created_at timestamptz not null default now(), updated_at timestamptz not null default now()
);

create table if not exists public.event_timeline (
  id text primary key, story_cluster_id text not null references public.events(story_cluster_id) on delete cascade,
  title text not null, description text not null default '', source_name text not null,
  author_name text not null default '', source_url text not null,
  published_at_epoch_millis bigint not null, expires_at_epoch_millis bigint not null,
  created_at timestamptz not null default now(),
  constraint event_timeline_source_url_check check (source_url ~ '^https?://')
);

create table if not exists public.news_comments (
  id text primary key, news_id text not null references public.news_articles(id) on delete cascade,
  author_id uuid not null references auth.users(id) on delete cascade,
  author_display_name text not null default 'EŞİK okuyucusu',
  body text not null check (char_length(body) between 3 and 1000),
  published_at_epoch_millis bigint not null, expires_at_epoch_millis bigint not null,
  created_at timestamptz not null default now(),
  constraint news_comments_expiry_check check (
    expires_at_epoch_millis > published_at_epoch_millis
    and expires_at_epoch_millis <= published_at_epoch_millis + 604800000
  )
);

create table if not exists public.user_reports (
  id uuid primary key default gen_random_uuid(),
  type text not null check (type in ('comment', 'assistant_answer', 'article', 'user', 'other')),
  target_id text not null check (char_length(target_id) between 1 and 160),
  reason text not null default '' check (char_length(reason) <= 1000),
  reporter_uid uuid not null references auth.users(id) on delete cascade,
  created_at_epoch_millis bigint not null, expires_at_epoch_millis bigint not null,
  created_at timestamptz not null default now(),
  constraint user_reports_expiry_check check (
    expires_at_epoch_millis > created_at_epoch_millis
    and expires_at_epoch_millis <= created_at_epoch_millis + 604800000
  )
);

create table if not exists public.user_profiles (
  user_id uuid primary key references auth.users(id) on delete cascade,
  display_name text not null default 'EŞİK okuyucusu' check (char_length(display_name) <= 80),
  avatar_path text, created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists public.user_preferences (
  user_id uuid primary key references auth.users(id) on delete cascade,
  preferences jsonb not null default '{}'::jsonb,
  updated_at timestamptz not null default now()
);

create table if not exists public.chat_conversations (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  title text not null default 'Yeni sohbet' check (char_length(title) <= 160),
  created_at timestamptz not null default now(), updated_at timestamptz not null default now()
);

create table if not exists public.chat_messages (
  id text primary key,
  conversation_id uuid references public.chat_conversations(id) on delete cascade,
  user_id uuid not null references auth.users(id) on delete cascade,
  role text not null check (role in ('USER', 'ASSISTANT', 'SYSTEM')),
  content text not null check (char_length(content) <= 24000),
  cited_news_ids text[] not null default '{}',
  created_at_epoch_millis bigint not null, created_at timestamptz not null default now()
);

create table if not exists public.article_engagements (
  user_id uuid not null references auth.users(id) on delete cascade,
  article_id text not null references public.news_articles(id) on delete cascade,
  is_bookmarked boolean not null default false, is_liked boolean not null default false,
  read_count integer not null default 0 check (read_count >= 0),
  last_read_at_epoch_millis bigint,
  card_dwell_millis bigint not null default 0 check (card_dwell_millis >= 0),
  detail_read_millis bigint not null default 0 check (detail_read_millis >= 0),
  audio_listen_millis bigint not null default 0 check (audio_listen_millis >= 0),
  shared boolean not null default false, commented boolean not null default false,
  updated_at timestamptz not null default now(),
  primary key (user_id, article_id)
);

create index if not exists news_articles_expiry_published_idx on public.news_articles (expires_at_epoch_millis desc, published_at_epoch_millis desc);
create index if not exists news_articles_location_idx on public.news_articles (country_code, region, city, published_at_epoch_millis desc);
create index if not exists news_articles_category_idx on public.news_articles (category, published_at_epoch_millis desc);
create index if not exists events_expiry_idx on public.events (expires_at_epoch_millis);
create index if not exists event_timeline_story_published_idx on public.event_timeline (story_cluster_id, published_at_epoch_millis asc);
create index if not exists event_timeline_expiry_idx on public.event_timeline (expires_at_epoch_millis);
create index if not exists news_comments_article_expiry_idx on public.news_comments (news_id, expires_at_epoch_millis, published_at_epoch_millis desc);
create index if not exists user_reports_expiry_idx on public.user_reports (expires_at_epoch_millis);
create index if not exists chat_messages_conversation_created_idx on public.chat_messages (conversation_id, created_at_epoch_millis);
create index if not exists article_engagements_user_updated_idx on public.article_engagements (user_id, updated_at desc);

alter table public.news_articles enable row level security;
alter table public.events enable row level security;
alter table public.event_timeline enable row level security;
alter table public.news_comments enable row level security;
alter table public.user_reports enable row level security;
alter table public.user_profiles enable row level security;
alter table public.user_preferences enable row level security;
alter table public.chat_conversations enable row level security;
alter table public.chat_messages enable row level security;
alter table public.article_engagements enable row level security;

create policy "authenticated read active news" on public.news_articles
  for select to authenticated using (expires_at_epoch_millis > (extract(epoch from now()) * 1000)::bigint);
create policy "authenticated read active events" on public.events
  for select to authenticated using (expires_at_epoch_millis > (extract(epoch from now()) * 1000)::bigint);
create policy "authenticated read active event timeline" on public.event_timeline
  for select to authenticated using (expires_at_epoch_millis > (extract(epoch from now()) * 1000)::bigint);

create policy "authenticated read active comments" on public.news_comments
  for select to authenticated using (expires_at_epoch_millis > (extract(epoch from now()) * 1000)::bigint);
create policy "users create own comments" on public.news_comments
  for insert to authenticated with check (
    author_id = (select auth.uid())
    and expires_at_epoch_millis > published_at_epoch_millis
    and expires_at_epoch_millis <= published_at_epoch_millis + 604800000
    and exists (select 1 from public.news_articles n where n.id = news_id)
  );
create policy "users delete own comments" on public.news_comments
  for delete to authenticated using (author_id = (select auth.uid()));

create policy "users create own reports" on public.user_reports
  for insert to authenticated with check (reporter_uid = (select auth.uid()));
create policy "users read own reports" on public.user_reports
  for select to authenticated using (reporter_uid = (select auth.uid()));
create policy "users delete own reports" on public.user_reports
  for delete to authenticated using (reporter_uid = (select auth.uid()));

create policy "users read own profile" on public.user_profiles
  for select to authenticated using (user_id = (select auth.uid()));
create policy "users insert own profile" on public.user_profiles
  for insert to authenticated with check (user_id = (select auth.uid()));
create policy "users update own profile" on public.user_profiles
  for update to authenticated using (user_id = (select auth.uid())) with check (user_id = (select auth.uid()));

create policy "users read own preferences" on public.user_preferences
  for select to authenticated using (user_id = (select auth.uid()));
create policy "users insert own preferences" on public.user_preferences
  for insert to authenticated with check (user_id = (select auth.uid()));
create policy "users update own preferences" on public.user_preferences
  for update to authenticated using (user_id = (select auth.uid())) with check (user_id = (select auth.uid()));

create policy "users read own conversations" on public.chat_conversations
  for select to authenticated using (user_id = (select auth.uid()));
create policy "users insert own conversations" on public.chat_conversations
  for insert to authenticated with check (user_id = (select auth.uid()));
create policy "users update own conversations" on public.chat_conversations
  for update to authenticated using (user_id = (select auth.uid())) with check (user_id = (select auth.uid()));
create policy "users delete own conversations" on public.chat_conversations
  for delete to authenticated using (user_id = (select auth.uid()));

create policy "users read own chat messages" on public.chat_messages
  for select to authenticated using (user_id = (select auth.uid()));
create policy "users insert own chat messages" on public.chat_messages
  for insert to authenticated with check (
    user_id = (select auth.uid())
    and (conversation_id is null or exists (
      select 1 from public.chat_conversations c
      where c.id = conversation_id and c.user_id = (select auth.uid())
    ))
  );
create policy "users delete own chat messages" on public.chat_messages
  for delete to authenticated using (user_id = (select auth.uid()));

create policy "users read own article engagements" on public.article_engagements
  for select to authenticated using (user_id = (select auth.uid()));
create policy "users insert own article engagements" on public.article_engagements
  for insert to authenticated with check (user_id = (select auth.uid()));
create policy "users update own article engagements" on public.article_engagements
  for update to authenticated using (user_id = (select auth.uid())) with check (user_id = (select auth.uid()));
create policy "users delete own article engagements" on public.article_engagements
  for delete to authenticated using (user_id = (select auth.uid()));

grant select on public.news_articles, public.events, public.event_timeline to authenticated;
grant select, insert, delete on public.news_comments to authenticated;
grant select, insert, delete on public.user_reports to authenticated;
grant select, insert, update on public.user_profiles, public.user_preferences to authenticated;
grant select, insert, update, delete on public.chat_conversations to authenticated;
grant select, insert, delete on public.chat_messages to authenticated;
grant select, insert, update, delete on public.article_engagements to authenticated;
grant all on public.news_articles, public.events, public.event_timeline,
  public.news_comments, public.user_reports, public.user_profiles,
  public.user_preferences, public.chat_conversations, public.chat_messages,
  public.article_engagements to service_role;
