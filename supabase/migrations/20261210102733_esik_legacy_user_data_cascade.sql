ALTER TABLE public.legacy_firebase_user_map DROP CONSTRAINT legacy_firebase_user_map_supabase_user_id_fkey;
ALTER TABLE public.legacy_firebase_user_map ADD CONSTRAINT legacy_firebase_user_map_supabase_user_id_fkey FOREIGN KEY (supabase_user_id) REFERENCES auth.users(id) ON DELETE CASCADE;
ALTER TABLE public.news_comments ADD CONSTRAINT news_comments_legacy_author_id_fkey FOREIGN KEY (legacy_author_id) REFERENCES public.legacy_firebase_user_map(firebase_uid) ON DELETE CASCADE;
ALTER TABLE public.user_reports ADD CONSTRAINT user_reports_legacy_reporter_uid_fkey FOREIGN KEY (legacy_reporter_uid) REFERENCES public.legacy_firebase_user_map(firebase_uid) ON DELETE CASCADE;
ALTER TABLE public.chat_messages ADD CONSTRAINT chat_messages_legacy_user_id_fkey FOREIGN KEY (legacy_user_id) REFERENCES public.legacy_firebase_user_map(firebase_uid) ON DELETE CASCADE;
ALTER TABLE public.legacy_user_preferences ADD CONSTRAINT legacy_user_preferences_firebase_uid_fkey FOREIGN KEY (firebase_uid) REFERENCES public.legacy_firebase_user_map(firebase_uid) ON DELETE CASCADE;
ALTER TABLE public.legacy_event_comments ADD CONSTRAINT legacy_event_comments_firebase_uid_fkey FOREIGN KEY (firebase_uid) REFERENCES public.legacy_firebase_user_map(firebase_uid) ON DELETE CASCADE;
