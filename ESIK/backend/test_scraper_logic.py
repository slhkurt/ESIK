from datetime import datetime,timezone
import pytest
from scraper_ai import RETENTION_MS,AI_SYSTEM_INSTRUCTION,expiry_epoch_millis,cluster_id,validate_document

def doc():
 pub=1_800_000_000_000; exp=pub+RETENTION_MS
 return {"newsId":"abc","title":"Örnek","summaryBullets":["A","B","C"],"category":"Dünya",
 "location":{"country":"Küresel","city":""},"verifiedSourceCount":2,"sourceComparisonNote":"İki kaynak",
 "storyClusterId":"cluster","sourceName":"Kaynak","sourceUrl":"https://example.org/a",
 "publishedAtEpochMillis":pub,"expiresAtEpochMillis":exp,
 "expiresAt":datetime.fromtimestamp(exp/1000,tz=timezone.utc)}

def test_lifecycle_exactly_seven_days():
 assert RETENTION_MS==604_800_000
 assert expiry_epoch_millis(1000)==1000+604_800_000
 assert expiry_epoch_millis(1000)-1000==168*60*60*1000

def test_negative_publish_time_rejected():
 with pytest.raises(ValueError): expiry_epoch_millis(-1)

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
