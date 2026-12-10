from datetime import datetime,timezone
import pytest
from scraper_ai import RETENTION_MS,AI_SYSTEM_INSTRUCTION,expiry_epoch_millis,published_ms,author_name,collect_entries,cluster_id,build_news_document,build_timeline_documents,validate_document,run

def doc():
 pub=1_800_000_000_000; exp=pub+RETENTION_MS
 return {"newsId":"abc","title":"Örnek","summary":"• A\n• B\n• C","summaryBullets":["A","B","C"],"category":"Dünya",
 "countryCode":"TR","country":"Türkiye","region":"İstanbul","city":"İstanbul","verifiedSourceCount":2,"sourceComparisonNote":"İki kaynak",
 "storyClusterId":"cluster","sourceName":"Kaynak","authorName":"","sourceUrl":"https://example.org/a",
 "publishedAtEpochMillis":pub,"expiresAtEpochMillis":exp,
 "expiresAt":datetime.fromtimestamp(exp/1000,tz=timezone.utc)}

def test_lifecycle_exactly_seven_days():
 assert RETENTION_MS==604_800_000
 assert expiry_epoch_millis(1000)==1000+604_800_000
 assert expiry_epoch_millis(1000)-1000==168*60*60*1000

def test_negative_publish_time_rejected():
 with pytest.raises(ValueError): expiry_epoch_millis(-1)

def test_pipeline_requires_gemini_secret(monkeypatch):
 from scraper_ai import run
 monkeypatch.delenv("GEMINI_API_KEY", raising=False)
 with pytest.raises(RuntimeError, match="GEMINI_API_KEY"):
  run()

def test_supabase_request_requires_server_credentials(monkeypatch):
 from scraper_ai import supabase_request
 monkeypatch.delenv("SUPABASE_URL", raising=False)
 monkeypatch.delenv("SUPABASE_SERVICE_ROLE_KEY", raising=False)
 with pytest.raises(RuntimeError, match="SUPABASE_URL"):
  supabase_request("news_articles")


def test_supabase_news_row_maps_backend_contract_to_postgres_columns():
 from scraper_ai import news_row
 item = doc()
 row = news_row(item)
 assert row["id"] == item["newsId"]
 assert row["summary_bullets"] == item["summaryBullets"]
 assert row["published_at_epoch_millis"] == item["publishedAtEpochMillis"]
 assert "expiresAt" not in row

def test_missing_rss_publication_date_is_not_fabricated():
 from types import SimpleNamespace
 assert published_ms(SimpleNamespace(published_parsed=None, updated_parsed=None)) == 0

def test_rss_item_without_publication_date_is_skipped(monkeypatch):
 import feedparser
 entry = feedparser.FeedParserDict({"title":"Tarihsiz haber","link":"https://example.org/news","summary":"İçerik"})
 entry.published_parsed = None
 entry.updated_parsed = None
 parsed = type("Parsed", (), {"bozo":False,"feed":feedparser.FeedParserDict({"title":"Örnek Yayıncı"}),"entries":[entry]})()
 monkeypatch.setattr("scraper_ai.feedparser.parse", lambda _: parsed)
 assert collect_entries([{"url":"https://example.org/rss","scope":"GLOBAL","countryCode":"","country":"Küresel","region":"","city":""}], 1_800_000_000_000) == []

def test_rss_author_metadata_is_extracted():
 import feedparser
 entry = feedparser.FeedParserDict({"author":"Ayşe Yılmaz"})
 assert author_name(entry) == "Ayşe Yılmaz"

def test_valid_json_document_schema():
 validate_document(doc())

def test_three_bullets_required():
 item=doc(); item["summaryBullets"]=["one"]
 with pytest.raises(ValueError): validate_document(item)

def test_expiry_is_exact():
 item=doc(); item["expiresAtEpochMillis"]+=1
 with pytest.raises(ValueError): validate_document(item)

def test_expired_content_rejected():
 item=doc()
 with pytest.raises(ValueError): validate_document(item,item["expiresAtEpochMillis"])

def test_ai_instruction_has_no_advice_and_no_fabrication():
 assert "tıbbi" in AI_SYSTEM_INSTRUCTION
 assert "yatırım/finansal tavsiye verme" in AI_SYSTEM_INSTRUCTION
 assert "uydurma" in AI_SYSTEM_INSTRUCTION

def test_story_cluster_is_stable():
 assert cluster_id("Başlık",1_800_000_000_000)==cluster_id("Başlık",1_800_000_000_000)


def test_build_news_document_matches_android_postgres_contract():
 group = [
  {"title":"Eski başlık","sourceName":"Kaynak A","authorName":"Yazar A","sourceUrl":"https://example.org/a","publishedAtEpochMillis":1_800_000_000_000,
   "location":{"scope":"COUNTRY","countryCode":"TR","country":"Türkiye","region":"İstanbul","city":""}},
  {"title":"Yeni başlık","sourceName":"Kaynak B","authorName":"Yazar B","sourceUrl":"https://example.org/b","publishedAtEpochMillis":1_800_000_100_000,
   "location":{"scope":"COUNTRY","countryCode":"TR","country":"Türkiye","region":"İstanbul","city":""}},
 ]
 summary = {"title":"Birleştirilmiş haber","summaryBullets":["Birinci bilgi","İkinci bilgi","Üçüncü bilgi"],
            "category":"Gündem","sourceComparisonNote":"İki kaynak aynı olayı doğruluyor."}
 document = build_news_document(group, summary, 1_800_000_200_000)
 validate_document(document, 1_800_000_200_000)
 timeline_story_id, event_document, timeline = build_timeline_documents(group, summary)
 assert timeline_story_id == document["storyClusterId"]
 assert event_document["storyClusterId"] == document["storyClusterId"]
 assert all(item["storyClusterId"] == document["storyClusterId"] for item in timeline)
 assert document["summary"] == "• Birinci bilgi\n• İkinci bilgi\n• Üçüncü bilgi"
 assert document["countryCode"] == "TR"
 assert document["country"] == "Türkiye"
 assert document["region"] == "İstanbul"
 assert document["city"] == ""
 assert document["sourceName"] == "Kaynak B"
 assert document["authorName"] == "Yazar B"
 assert document["sourceUrl"] == "https://example.org/b"
 assert document["verifiedSourceCount"] == 2
 assert document["publishedAtEpochMillis"] == 1_800_000_100_000
 assert document["expiresAtEpochMillis"] == 1_800_000_100_000 + RETENTION_MS


def test_document_rejects_missing_publisher_or_invalid_source_url():
 item=doc(); item["sourceName"]=""
 with pytest.raises(ValueError): validate_document(item)
 item=doc(); item["sourceUrl"]="javascript:alert(1)"
 with pytest.raises(ValueError): validate_document(item)

def test_document_rejects_future_publication_date():
 item=doc()
 with pytest.raises(ValueError): validate_document(item, item["publishedAtEpochMillis"] - 1_000_000)

def test_timeline_documents_follow_seven_day_retention():
 group = [
  {"title":"İlk gelişme","sourceName":"Kaynak A","sourceUrl":"https://example.org/a","text":"İlk gelişmenin ayrıntıları","publishedAtEpochMillis":1_800_000_000_000},
  {"title":"İkinci gelişme","sourceName":"Kaynak B","sourceUrl":"https://example.org/b","text":"İkinci gelişmenin ayrıntıları","publishedAtEpochMillis":1_800_000_100_000},
 ]
 story_id, event_document, timeline = build_timeline_documents(group, {"title":"Birleştirilmiş olay"})
 assert story_id
 assert event_document["storyClusterId"] == story_id
 assert event_document["expiresAtEpochMillis"] == event_document["publishedAtEpochMillis"] + RETENTION_MS
 assert len(timeline) == 2
 for item in timeline:
  assert item["storyClusterId"] == story_id
  assert item["expiresAtEpochMillis"] == item["publishedAtEpochMillis"] + RETENTION_MS
  assert item["sourceUrl"].startswith("https://")
