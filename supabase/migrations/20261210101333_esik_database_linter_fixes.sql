create index if not exists article_engagements_article_id_idx on public.article_engagements (article_id);
create index if not exists chat_conversations_user_id_idx on public.chat_conversations (user_id);
create index if not exists chat_messages_user_id_idx on public.chat_messages (user_id);
create index if not exists legacy_firebase_user_map_supabase_user_id_idx on public.legacy_firebase_user_map (supabase_user_id);
create index if not exists news_comments_author_id_idx on public.news_comments (author_id);
create index if not exists user_reports_reporter_uid_idx on public.user_reports (reporter_uid);

create policy "service role manages legacy firebase user map"
  on public.legacy_firebase_user_map for all to service_role using (true) with check (true);
create policy "service role manages legacy user preferences"
  on public.legacy_user_preferences for all to service_role using (true) with check (true);
