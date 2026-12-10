import hashlib
import json
import os
import urllib.request
import urllib.error
import uuid
from datetime import datetime, timezone

import firebase_admin
from firebase_admin import auth, credentials, firestore

from scraper_ai import supabase_upsert, supabase_request

RETENTION_MS = 604_800_000
SUPABASE_URL = os.getenv("SUPABASE_URL", "").rstrip("/")
SERVICE_KEY = os.getenv("SUPABASE_SERVICE_ROLE_KEY", "")

def millis(value, fallback=0):
    if hasattr(value, "timestamp"):
        return int(value.timestamp() * 1000)
    try:
        return int(value or fallback)
    except (TypeError, ValueError):
        return fallback

def admin_users_by_email():
    users = {}
    page = 1
    while True:
        url = f"{SUPABASE_URL}/auth/v1/admin/users?page={page}&per_page=1000"
        request = urllib.request.Request(url, headers={
            "apikey": SERVICE_KEY, "Authorization": f"Bearer {SERVICE_KEY}",
        })
        with urllib.request.urlopen(request, timeout=45) as response:
            payload = json.loads(response.read().decode("utf-8"))
        batch = payload.get("users", [])
        for user in batch:
            email = (user.get("email") or "").strip().lower()
            if email and user.get("id"):
                users[email] = user["id"]
        if len(batch) < 1000:
            break
        page += 1
    return users

def firebase_uid_map(firebase_auth, supabase_users):
    mapping = {}
    page = auth.list_users()
    while page:
        for user in page.users:
            email = (user.email or "").strip().lower()
            mapping[user.uid] = supabase_users.get(email)
        page = auth.list_users(page_token=page.next_page_token) if page.next_page_token else None
    rows = [{"firebase_uid": uid, "supabase_user_id": user_id} for uid, user_id in mapping.items()]
    supabase_upsert("legacy_firebase_user_map", rows, "firebase_uid")
    return mapping

def valid_url(value):
    return isinstance(value, str) and value.startswith(("https://", "http://"))

def json_safe(value):
    if isinstance(value, dict):
        return {str(key): json_safe(item) for key, item in value.items()}
    if isinstance(value, (list, tuple)):
        return [json_safe(item) for item in value]
    if hasattr(value, "isoformat"):
        return value.isoformat()
    if value is None or isinstance(value, (str, int, float, bool)):
        return value
    return str(value)

def main():
    if not SUPABASE_URL or not SERVICE_KEY:
        raise RuntimeError("SUPABASE_URL and SUPABASE_SERVICE_ROLE_KEY are required.")
    service_json = os.getenv("FIREBASE_SERVICE_ACCOUNT_JSON", "")
    if not service_json:
        raise RuntimeError("FIREBASE_SERVICE_ACCOUNT_JSON is required for the one-time export.")
    credential = credentials.Certificate(json.loads(service_json))
    if not firebase_admin._apps:
        firebase_admin.initialize_app(credential)
    fs = firestore.client()
    now = int(datetime.now(timezone.utc).timestamp() * 1000)
    supabase_users = admin_users_by_email()
    uid_map = firebase_uid_map(auth, supabase_users)

    counts = {"users_mapped": sum(1 for value in uid_map.values() if value), "news": 0,
              "events": 0, "timeline": 0, "comments": 0, "reports": 0, "preferences": 0, "chat": 0, "event_comments": 0}

    news_rows = []
    for snap in fs.collection("news_articles").stream():
        data = snap.to_dict() or {}
        published = millis(data.get("publishedAtEpochMillis"))
        expires = millis(data.get("expiresAtEpochMillis"), published + RETENTION_MS)
        source_url = data.get("sourceUrl") or data.get("source_url") or ""
        if not published or expires <= now or not valid_url(source_url):
            continue
        news_rows.append({
            "id": snap.id, "title": data.get("title") or "", "summary": data.get("summary") or "",
            "summary_bullets": data.get("summaryBullets") or data.get("summary_bullets") or [],
            "category": data.get("category") or "Gündem", "image_url": data.get("imageUrl") or data.get("image_url"),
            "source_name": data.get("sourceName") or data.get("source_name") or "Bilinmeyen kaynak",
            "author_name": data.get("authorName") or data.get("author_name") or "",
            "source_url": source_url, "source_comparison_note": data.get("sourceComparisonNote") or "",
            "verified_source_count": max(1, int(data.get("verifiedSourceCount") or 1)),
            "story_cluster_id": data.get("storyClusterId") or snap.id,
            "country_code": data.get("countryCode") or "", "country": data.get("country") or "Küresel",
            "region": data.get("region") or "", "city": data.get("city") or "",
            "published_at_epoch_millis": published, "expires_at_epoch_millis": expires,
        })
    supabase_upsert("news_articles", news_rows, "id")
    counts["news"] = len(news_rows)
    imported_news_ids = {row["id"] for row in news_rows}

    legacy_event_comments = []
    for snap in fs.collection("events").stream():
        data = snap.to_dict() or {}
        story_id = data.get("storyClusterId") or snap.id
        published = millis(data.get("publishedAtEpochMillis"))
        expires = millis(data.get("expiresAtEpochMillis"), published + RETENTION_MS)
        if not published or expires <= now:
            continue
        supabase_upsert("events", [{
            "story_cluster_id": story_id, "title": data.get("title") or "Gelişme",
            "published_at_epoch_millis": published, "expires_at_epoch_millis": expires,
        }], "story_cluster_id")
        counts["events"] += 1
        timeline_rows = []
        for item in snap.reference.collection("timeline").stream():
            row = item.to_dict() or {}
            item_published = millis(row.get("publishedAtEpochMillis"))
            item_expires = millis(row.get("expiresAtEpochMillis"), item_published + RETENTION_MS)
            source_url = row.get("sourceUrl") or ""
            if not item_published or item_expires <= now or not valid_url(source_url):
                continue
            timeline_rows.append({
                "id": hashlib.sha256(source_url.encode()).hexdigest()[:32],
                "story_cluster_id": story_id, "title": row.get("title") or "",
                "description": row.get("description") or "", "source_name": row.get("sourceName") or "Kaynak",
                "author_name": row.get("authorName") or "", "source_url": source_url,
                "published_at_epoch_millis": item_published, "expires_at_epoch_millis": item_expires,
            })
        supabase_upsert("event_timeline", timeline_rows, "id")
        counts["timeline"] += len(timeline_rows)
        for item in snap.reference.collection("comments").stream():
            row = item.to_dict() or {}
            created = millis(row.get("publishedAtEpochMillis"), now)
            expires = millis(row.get("expiresAtEpochMillis"), created + RETENTION_MS)
            if expires <= now:
                continue
            legacy_event_comments.append({
                "id": f"{story_id}:{item.id}",
                "story_cluster_id": story_id,
                "firebase_uid": str(row.get("authorId") or "") or None,
                "payload": json_safe(row),
                "expires_at_epoch_millis": expires,
            })
    supabase_upsert("legacy_event_comments", legacy_event_comments, "id")
    counts["event_comments"] = len(legacy_event_comments)

    comments = []
    for snap in fs.collection("news_comments").stream():
        data = snap.to_dict() or {}
        published = millis(data.get("publishedAtEpochMillis"))
        expires = millis(data.get("expiresAtEpochMillis"), published + RETENTION_MS)
        if not published or expires <= now:
            continue
        legacy_uid = str(data.get("authorId") or "")
        comments.append({
            "id": snap.id, "news_id": str(data.get("newsId") or ""),
            "author_id": uid_map.get(legacy_uid), "legacy_author_id": legacy_uid or None,
            "author_display_name": data.get("authorDisplayName") or "EŞİK okuyucusu",
            "body": data.get("body") or "", "published_at_epoch_millis": published,
            "expires_at_epoch_millis": expires,
        })
    comments = [row for row in comments if row["news_id"] in imported_news_ids and 3 <= len(row["body"]) <= 1000]
    supabase_upsert("news_comments", comments, "id")
    counts["comments"] = len(comments)

    reports = []
    for collection, report_type in (("user_reports", "other"), ("reported_comments", "comment")):
        for snap in fs.collection(collection).stream():
            data = snap.to_dict() or {}
            created = millis(data.get("createdAtEpochMillis"), now)
            expires = millis(data.get("expiresAtEpochMillis"), created + RETENTION_MS)
            if expires <= now:
                continue
            legacy_uid = str(data.get("reporterUid") or "")
            report_id = str(uuid.uuid5(uuid.NAMESPACE_URL, f"firebase:{collection}:{snap.id}"))
            reports.append({
                "id": report_id, "type": report_type, "target_id": str(data.get("targetId") or snap.id)[:160],
                "reason": str(data.get("reason") or "")[:1000],
                "reporter_uid": uid_map.get(legacy_uid), "legacy_reporter_uid": legacy_uid or None,
                "created_at_epoch_millis": created, "expires_at_epoch_millis": expires,
            })
    supabase_upsert("user_reports", reports, "id")
    counts["reports"] = len(reports)

    for snap in fs.collection("user_preferences").stream():
        preferences = json_safe(snap.to_dict() or {})
        supabase_uid = uid_map.get(snap.id)
        if supabase_uid:
            supabase_upsert("user_preferences", [{
                "user_id": supabase_uid, "preferences": preferences,
            }], "user_id")
        else:
            supabase_upsert("legacy_user_preferences", [{
                "firebase_uid": snap.id, "preferences": preferences,
            }], "firebase_uid")
        counts["preferences"] += 1

    chat_rows = []
    for snap in fs.collection("chat_messages").stream():
        data = snap.to_dict() or {}
        legacy_uid = str(data.get("userId") or data.get("user_id") or "")
        created = millis(data.get("createdAtEpochMillis"), now)
        content = str(data.get("content") or data.get("text") or "")[:24000]
        role = str(data.get("role") or "USER").upper()
        if not content or role not in ("USER", "ASSISTANT", "SYSTEM"):
            continue
        chat_rows.append({
            "id": snap.id, "conversation_id": None, "user_id": uid_map.get(legacy_uid),
            "legacy_user_id": legacy_uid or None, "role": role, "content": content,
            "cited_news_ids": data.get("citedNewsIds") or [], "created_at_epoch_millis": created,
        })
    supabase_upsert("chat_messages", chat_rows, "id")
    counts["chat"] = len(chat_rows)

    print(json.dumps(counts, ensure_ascii=False))
    print("Legacy Firestore export completed. No Firebase users or data were deleted.")

if __name__ == "__main__":
    main()
