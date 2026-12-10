create index if not exists chat_messages_legacy_user_id_idx on public.chat_messages (legacy_user_id);
create index if not exists legacy_event_comments_firebase_uid_idx on public.legacy_event_comments (firebase_uid);
create index if not exists news_comments_legacy_author_id_idx on public.news_comments (legacy_author_id);
create index if not exists user_reports_legacy_reporter_uid_idx on public.user_reports (legacy_reporter_uid);
