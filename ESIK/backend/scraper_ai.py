"""EŞİK RSS/AI pipeline. Secrets are read only from the environment."""
from __future__ import annotations
import calendar, hashlib, json, logging, os, re, urllib.error, urllib.parse, urllib.request
from datetime import datetime, timezone
from typing import Any
from urllib.parse import urlparse
import feedparser
import trafilatura
from bs4 import BeautifulSoup

logging.basicConfig(level=os.getenv("LOG_LEVEL", "INFO").upper(), format="%(asctime)s %(levelname)s %(message)s")
LOG = logging.getLogger("esik")
RETENTION_MS = 604_800_000
AI_SYSTEM_INSTRUCTION = "Yalnızca sağlanan güncel haber başlıkları ve özetlerinden tarafsız bilgi aktar; tıbbi, sağlık, hukuki veya yatırım/finansal tavsiye verme; veritabanında olmayan hiçbir bilgiyi uydurma."
CATEGORIES = ("Gündem", "Dünya", "Ekonomi", "Teknoloji", "Bilim", "Spor", "Kültür", "Diğer")
DEFAULT_FEEDS = [
    {"url": "https://feeds.bbci.co.uk/news/world/rss.xml", "scope": "GLOBAL", "countryCode": "", "country": "Küresel", "region": "", "city": ""},
    {"url": "https://www.theguardian.com/world/rss", "scope": "GLOBAL", "countryCode": "", "country": "Küresel", "region": "", "city": ""},
    {"url": "https://www.trthaber.com/sondakika.rss", "scope": "COUNTRY", "countryCode": "TR", "country": "Türkiye", "region": "", "city": ""},
]

def expiry_epoch_millis(published_at_epoch_millis: int) -> int:
    if published_at_epoch_millis < 0:
        raise ValueError("published timestamp must be non-negative")
    return published_at_epoch_millis + RETENTION_MS

def clean_text(value: str) -> str:
    return re.sub(r"\s+", " ", BeautifulSoup(value or "", "html.parser").get_text(" ", strip=True)).strip()

def cluster_id(title: str, published_ms: int) -> str:
    normalized = re.sub(r"[^a-z0-9çğıöşü]+", " ", title.lower()).strip()
    return hashlib.sha256(f"{normalized}|{published_ms // 86_400_000}".encode()).hexdigest()[:24]

def feeds_from_environment() -> list[dict[str, str]]:
    raw = os.getenv("ESIK_RSS_FEEDS_JSON")
    if not raw:
        return DEFAULT_FEEDS
    data = json.loads(raw)
    if not isinstance(data, list):
        raise ValueError("ESIK_RSS_FEEDS_JSON must be a JSON array")
    feeds = []
    for item in data:
        if not isinstance(item, dict) or not item.get("url"):
            raise ValueError("Every feed requires url")
        parsed = urlparse(str(item["url"]))
        if parsed.scheme not in ("http", "https"):
            raise ValueError("RSS URL must use HTTP or HTTPS")
        country = str(item.get("country", "Küresel"))
        city = str(item.get("city", ""))
        feeds.append({"url": str(item["url"]),
                      "scope": str(item.get("scope", "GLOBAL" if country == "Küresel" and not city else "CITY" if city else "COUNTRY")),
                      "countryCode": str(item.get("countryCode", "")),
                      "country": country,
                      "region": str(item.get("region", "")),
                      "city": city})
    return feeds

def published_ms(entry: Any, now_ms: int | None = None) -> int:
    # Never manufacture a publication date from ingestion time.
    parsed = getattr(entry, "published_parsed", None) or getattr(entry, "updated_parsed", None)
    return calendar.timegm(parsed) * 1000 if parsed else 0

def author_name(entry: Any) -> str:
    detail = getattr(entry, "author_detail", None)
    candidate = (getattr(detail, "name", None) if detail else None) or entry.get("author") or entry.get("dc_creator") or ""
    return clean_text(str(candidate))[:180]

def article_text(url: str, fallback: str) -> str:
    try:
        downloaded = trafilatura.fetch_url(url)
        extracted = trafilatura.extract(downloaded, include_comments=False, include_tables=False) if downloaded else None
        return clean_text(extracted or fallback)[:12000]
    except Exception:
        LOG.exception("Article text extraction failed: %s", url)
        return clean_text(fallback)[:12000]

def collect_entries(feeds: list[dict[str, str]], now_ms: int) -> list[dict[str, Any]]:
    rows = []
    for feed in feeds:
        try:
            parsed = feedparser.parse(feed["url"])
            if getattr(parsed, "bozo", False):
                LOG.warning("RSS parse warning %s: %s", feed["url"], parsed.get("bozo_exception"))
            source = clean_text(parsed.feed.get("title") or urlparse(feed["url"]).netloc)
            for entry in parsed.entries:
                title = clean_text(entry.get("title", ""))
                url = str(entry.get("link", "")).strip()
                if not title or urlparse(url).scheme not in ("http", "https"):
                    continue
                pub = published_ms(entry)
                if pub <= 0 or pub > now_ms + 300_000 or now_ms - pub > RETENTION_MS:
                    continue
                if not source:
                    continue
                fallback = clean_text(entry.get("summary", entry.get("description", "")))
                content = article_text(url, fallback)
                if not content:
                    continue
                rows.append({"title": title, "text": content, "sourceName": source,
                             "authorName": author_name(entry), "sourceUrl": url, "publishedAtEpochMillis": pub,
                             "location": {"scope": feed["scope"], "countryCode": feed["countryCode"],
                                          "country": feed["country"], "region": feed["region"],
                                          "city": feed["city"]}})
        except Exception:
            LOG.exception("Feed failed: %s", feed["url"])
    return rows

def group_stories(entries: list[dict[str, Any]]) -> list[list[dict[str, Any]]]:
    groups: dict[str, list[dict[str, Any]]] = {}
    for row in entries:
        groups.setdefault(cluster_id(row["title"], row["publishedAtEpochMillis"]), []).append(row)
    return list(groups.values())

def ai_summary(group: list[dict[str, Any]], api_key: str | None) -> dict[str, Any]:
    if not api_key:
        raise RuntimeError("GEMINI_API_KEY is missing")
    from google import genai
    source_text = "\n\n".join(
        f"Kaynak: {item['sourceName']}\nBaşlık: {item['title']}\nMetin: {item['text'][:4500]}"
        for item in group[:8]
    )
    prompt = (AI_SYSTEM_INSTRUCTION + " Türkçe ve tarafsız yanıt ver. Clickbait ifadelerini çıkar. "
              "Yalnızca kaynaklarda doğrulanan bilgileri kullan. JSON nesnesi döndür: title, "
              "summaryBullets (tam 3 kısa madde), category, sourceComparisonNote. "
              f"Kategori seçenekleri: {', '.join(CATEGORIES)}.\nKaynaklar:\n{source_text}")
    client = genai.Client(api_key=api_key)
    response = client.models.generate_content(
        model=os.getenv("GEMINI_MODEL", "gemini-2.5-flash"), contents=prompt,
        config={"system_instruction": AI_SYSTEM_INSTRUCTION, "response_mime_type": "application/json"})
    result = json.loads(response.text or "{}")
    title, bullets = clean_text(str(result.get("title", ""))), result.get("summaryBullets")
    if not title or not isinstance(bullets, list) or len(bullets) != 3 or any(not clean_text(str(x)) for x in bullets):
        raise ValueError("AI response must have a title and exactly three non-empty bullets")
    category = str(result.get("category", "Diğer"))
    if category not in CATEGORIES:
        category = "Diğer"
    return {"title": title, "summaryBullets": [clean_text(str(x)) for x in bullets],
            "category": category, "sourceComparisonNote": clean_text(str(result.get("sourceComparisonNote", "")))[:1000]}

def build_news_document(group: list[dict[str, Any]], summary: dict[str, Any], now_ms: int) -> dict[str, Any]:
    if not group:
        raise ValueError("A story cluster cannot be empty")
    primary = max(group, key=lambda item: int(item["publishedAtEpochMillis"]))
    # Use the latest verified source publication/update time for the merged story.
    published = max(int(item["publishedAtEpochMillis"]) for item in group)
    expires = expiry_epoch_millis(published)
    location = primary["location"]
    story_id = cluster_id(primary["title"], published)
    news_id = hashlib.sha256(story_id.encode()).hexdigest()[:32]
    bullets = [clean_text(str(item)) for item in summary["summaryBullets"]]
    return {
        "newsId": news_id,
        "title": clean_text(str(summary["title"])),
        "summary": "\n".join(f"• {item}" for item in bullets),
        "summaryBullets": bullets,
        "category": summary["category"],
        "sourceComparisonNote": clean_text(str(summary.get("sourceComparisonNote", "")))[:1000],
        "verifiedSourceCount": len({item["sourceName"] for item in group}),
        "storyClusterId": story_id,
        "sourceName": primary["sourceName"],
        "authorName": clean_text(str(primary.get("authorName", "")))[:180],
        "sourceUrl": primary["sourceUrl"],
        "countryCode": location.get("countryCode", ""),
        "country": location.get("country", "Küresel"),
        "region": location.get("region", ""),
        "city": location.get("city", ""),
        "publishedAtEpochMillis": published,
        "expiresAtEpochMillis": expires,
        "expiresAt": datetime.fromtimestamp(expires / 1000, tz=timezone.utc),
    }


def build_timeline_documents(group: list[dict[str, Any]], summary: dict[str, Any]) -> tuple[str, dict[str, Any], list[dict[str, Any]]]:
    if not group:
        raise ValueError("A timeline requires at least one source item")
    primary = max(group, key=lambda item: int(item["publishedAtEpochMillis"]))
    latest_published = max(int(item["publishedAtEpochMillis"]) for item in group)
    # Keep the event key identical to the related news article's storyClusterId.
    story_id = cluster_id(primary["title"], latest_published)
    event_expiry = expiry_epoch_millis(latest_published)
    event_document = {
        "storyClusterId": story_id,
        "title": clean_text(str(summary["title"])),
        "publishedAtEpochMillis": latest_published,
        "expiresAtEpochMillis": event_expiry,
        "expiresAt": datetime.fromtimestamp(event_expiry / 1000, tz=timezone.utc),
    }
    timeline_documents = []
    for item in group:
        published = int(item["publishedAtEpochMillis"])
        expires = expiry_epoch_millis(published)
        event_id = hashlib.sha256(str(item["sourceUrl"]).encode()).hexdigest()[:32]
        timeline_documents.append({
            "storyClusterId": story_id,
            "title": clean_text(str(item["title"])),
            "description": clean_text(str(item.get("text", "")))[:1200],
            "sourceName": clean_text(str(item["sourceName"])),
            "authorName": clean_text(str(item.get("authorName", "")))[:180],
            "sourceUrl": str(item["sourceUrl"]),
            "publishedAtEpochMillis": published,
            "expiresAtEpochMillis": expires,
            "expiresAt": datetime.fromtimestamp(expires / 1000, tz=timezone.utc),
        })
    return story_id, event_document, timeline_documents


def validate_document(doc: dict[str, Any], now_ms: int | None = None) -> None:
    required = {"newsId", "title", "summary", "summaryBullets", "category", "verifiedSourceCount",
                "sourceComparisonNote", "storyClusterId", "sourceName", "authorName", "sourceUrl", "countryCode",
                "country", "region", "city", "publishedAtEpochMillis", "expiresAtEpochMillis", "expiresAt"}
    missing = required - doc.keys()
    if missing:
        raise ValueError(f"Missing fields: {sorted(missing)}")
    if not isinstance(doc["summaryBullets"], list) or len(doc["summaryBullets"]) != 3:
        raise ValueError("Exactly three summary bullets required")
    if not isinstance(doc["summary"], str) or not doc["summary"].strip():
        raise ValueError("A non-empty summary is required")
    if not clean_text(str(doc["sourceName"])):
        raise ValueError("An original publisher/source name is required")
    source_url = urlparse(str(doc["sourceUrl"]))
    if source_url.scheme not in ("http", "https") or not source_url.netloc:
        raise ValueError("A valid original source URL is required")
    if int(doc["publishedAtEpochMillis"]) <= 0:
        raise ValueError("A verifiable publication timestamp is required")
    if now_ms is not None and int(doc["publishedAtEpochMillis"]) > now_ms + 300_000:
        raise ValueError("Publication timestamp cannot be in the future")
    if int(doc["expiresAtEpochMillis"]) != expiry_epoch_millis(int(doc["publishedAtEpochMillis"])):
        raise ValueError("Invalid seven-day expiry")
    if now_ms is not None and int(doc["expiresAtEpochMillis"]) <= now_ms:
        raise ValueError("Expired content cannot be stored")

def supabase_request(table: str, *, method: str = "GET", rows: list[dict[str, Any]] | None = None,
                     filters: str = "", conflict: str = "", prefer: str = "return=minimal") -> Any:
    base_url = os.getenv("SUPABASE_URL", "").rstrip("/")
    service_key = os.getenv("SUPABASE_SERVICE_ROLE_KEY", "")
    if not base_url or not service_key:
        raise RuntimeError("SUPABASE_URL and SUPABASE_SERVICE_ROLE_KEY are required.")
    query = filters
    if conflict:
        query = (query + "&" if query else "") + "on_conflict=" + urllib.parse.quote(conflict, safe=",")
    endpoint = f"{base_url}/rest/v1/{table}" + (f"?{query}" if query else "")
    headers = {
        "apikey": service_key,
        "Authorization": f"Bearer {service_key}",
        "Content-Type": "application/json",
        "Accept": "application/json",
        "Prefer": prefer,
    }
    body = json.dumps(rows, ensure_ascii=False, separators=(",", ":")).encode("utf-8") if rows is not None else None
    request = urllib.request.Request(endpoint, data=body, headers=headers, method=method)
    try:
        with urllib.request.urlopen(request, timeout=45) as response:
            raw = response.read().decode("utf-8")
            return json.loads(raw) if raw else None
    except urllib.error.HTTPError as error:
        details = error.read().decode("utf-8", errors="replace")[:800]
        raise RuntimeError(f"Supabase {method} {table} failed ({error.code}): {details}") from error
    except urllib.error.URLError as error:
        raise RuntimeError(f"Supabase connection failed for {table}: {error.reason}") from error


def supabase_upsert(table: str, rows: list[dict[str, Any]], conflict: str) -> None:
    if not rows:
        return
    supabase_request(table, method="POST", rows=rows, conflict=conflict,
                     prefer="resolution=merge-duplicates,return=minimal")


def remove_expired(now_ms: int) -> int:
    removed = 0
    for table in ("news_articles", "events", "event_timeline", "news_comments", "user_reports", "legacy_event_comments"):
        deleted = supabase_request(
            table, method="DELETE", filters=f"expires_at_epoch_millis=lte.{now_ms}",
            prefer="return=representation"
        )
        count = len(deleted or [])
        removed += count
        LOG.info("Expired rows removed from %s: %s", table, count)
    return removed


def news_row(document: dict[str, Any]) -> dict[str, Any]:
    return {
        "id": document["newsId"], "title": document["title"], "summary": document["summary"],
        "summary_bullets": document["summaryBullets"], "category": document["category"],
        "source_comparison_note": document["sourceComparisonNote"],
        "verified_source_count": document["verifiedSourceCount"], "story_cluster_id": document["storyClusterId"],
        "source_name": document["sourceName"], "author_name": document["authorName"],
        "source_url": document["sourceUrl"], "country_code": document["countryCode"],
        "country": document["country"], "region": document["region"], "city": document["city"],
        "published_at_epoch_millis": document["publishedAtEpochMillis"],
        "expires_at_epoch_millis": document["expiresAtEpochMillis"],
    }


def event_row(document: dict[str, Any]) -> dict[str, Any]:
    return {
        "story_cluster_id": document["storyClusterId"], "title": document["title"],
        "published_at_epoch_millis": document["publishedAtEpochMillis"],
        "expires_at_epoch_millis": document["expiresAtEpochMillis"],
    }


def timeline_row(story_id: str, document: dict[str, Any]) -> dict[str, Any]:
    return {
        "id": hashlib.sha256(str(document["sourceUrl"]).encode()).hexdigest()[:32],
        "story_cluster_id": story_id, "title": document["title"],
        "description": document["description"], "source_name": document["sourceName"],
        "author_name": document["authorName"], "source_url": document["sourceUrl"],
        "published_at_epoch_millis": document["publishedAtEpochMillis"],
        "expires_at_epoch_millis": document["expiresAtEpochMillis"],
    }

def run() -> dict[str, int]:
    now_ms = int(datetime.now(timezone.utc).timestamp() * 1000)
    api_key = os.getenv("GEMINI_API_KEY")
    if not api_key:
        raise RuntimeError("GEMINI_API_KEY is missing from GitHub Actions secrets.")
    if not os.getenv("SUPABASE_URL") or not os.getenv("SUPABASE_SERVICE_ROLE_KEY"):
        raise RuntimeError("SUPABASE_URL and SUPABASE_SERVICE_ROLE_KEY are required.")
    feeds = feeds_from_environment()
    entries = collect_entries(feeds, now_ms)
    groups = group_stories(entries)
    deleted = remove_expired(now_ms)
    written = failed = 0
    for group in groups:
        try:
            summary = ai_summary(group, api_key)
            document = build_news_document(group, summary, now_ms)
            if document["expiresAtEpochMillis"] <= now_ms:
                continue
            validate_document(document, now_ms)
            supabase_upsert("news_articles", [news_row(document)], "id")
            story_id, event_document, timeline_documents = build_timeline_documents(group, summary)
            supabase_upsert("events", [event_row(event_document)], "story_cluster_id")
            supabase_upsert("event_timeline", [timeline_row(story_id, item) for item in timeline_documents], "id")
            written += 1
        except Exception:
            failed += 1
            LOG.exception("Story cluster failed: %s", group[0].get("title", "unknown"))
    totals = {"feeds": len(feeds), "entries": len(entries), "clusters": len(groups),
              "written": written, "deleted": deleted, "failed": failed}
    LOG.info("Supabase pipeline totals: %s", json.dumps(totals, ensure_ascii=False))
    return totals

if __name__ == "__main__":
    try:
        totals = run()
        if totals["failed"]:
            raise SystemExit(1)
    except Exception:
        LOG.exception("EŞİK pipeline failed")
        raise
