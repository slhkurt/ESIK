create table if not exists public.legacy_event_comments (
  id text primary key,
  story_cluster_id text not null,
  firebase_uid text,
  payload jsonb not null default '{}'::jsonb,
  expires_at_epoch_millis bigint,
  imported_at timestamptz not null default now()
);
create index if not exists legacy_event_comments_story_idx on public.legacy_event_comments (story_cluster_id);
create index if not exists legacy_event_comments_expiry_idx on public.legacy_event_comments (expires_at_epoch_millis);
alter table public.legacy_event_comments enable row level security;
revoke all on public.legacy_event_comments from anon, authenticated;
grant all on public.legacy_event_comments to service_role;
create policy "service role manages legacy event comments"
  on public.legacy_event_comments for all to service_role using (true) with check (true);
