"""EŞİK RSS/AI pipeline. Secrets are read only from the environment."""
from __future__ import annotations
import hashlib, json, logging, os, re, time
from datetime import datetime, timezone
from typing import Any
from urllib.parse import urlparse
import feedparser
import trafilatura
from bs4 import BeautifulSoup

logging.basicConfig(level=os.getenv("LOG_LEVEL","INFO").upper(),format="%(asctime)s %(levelname)s %(message)s")
LOG=logging.getLogger("esik")
RETENTION_MS=604_800_000
AI_SYSTEM_INSTRUCTION="Yalnızca sağlanan güncel haber başlıkları ve özetlerinden tarafsız bilgi aktar; tıbbi, sağlık, hukuki veya yatırım/finansal tavsiye verme; veritabanında olmayan hiçbir bilgiyi uydurma."
CATEGORIES=("Gündem","Dünya","Ekonomi","Teknoloji","Bilim","Spor","Kültür","Diğer")
DEFAULT_FEEDS=[
 {"url":"https://feeds.bbci.co.uk/news/world/rss.xml","country":"Küresel","city":""},
 {"url":"https://www.theguardian.com/world/rss","country":"Küresel","city":""},
 {"url":"https://www.trthaber.com/sondakika.rss","country":"Türkiye","city":""},
]

def expiry_epoch_millis(published_at_epoch_millis:int)->int:
 if published_at_epoch_millis<0: raise ValueError("published timestamp must be non-negative")
 return published_at_epoch_millis+RETENTION_MS

def clean_text(value:str)->str:
 return re.sub(r"\\s+"," ",BeautifulSoup(value or "","html.parser").get_text(" ",strip=True)).strip()

def cluster_id(title:str,published_ms:int)->str:
 normalized=re.sub(r"[^a-z0-9çğıöşü]+"," ",title.lower()).strip()
 return hashlib.sha256(f"{normalized}|{published_ms//86_400_000}".encode()).hexdigest()[:24]

def feeds_from_environment()->list[dict[str,str]]:
 raw=os.getenv("ESIK_RSS_FEEDS_JSON")
 if not raw: return DEFAULT_FEEDS
 data=json.loads(raw)
 if not isinstance(data,list): raise ValueError("ESIK_RSS_FEEDS_JSON must be a JSON array")
 feeds=[]
 for item in data:
  if not isinstance(item,dict) or not item.get("url"): raise ValueError("Every feed requires url")
  parsed=urlparse(str(item["url"]))
  if parsed.scheme not in ("http","https"): raise ValueError("RSS URL must use HTTP or HTTPS")
  feeds.append({"url":str(item["url"]),"country":str(item.get("country","Küresel")),"city":str(item.get("city",""))})
 return feeds

def published_ms(entry:Any,now_ms:int)->int:
 parsed=getattr(entry,"published_parsed",None) or getattr(entry,"updated_parsed",None)
 return int(time.mktime(parsed)*1000) if parsed else now_ms

def article_text(url:str,fallback:str)->str:
 try:
  downloaded=trafilatura.fetch_url(url)
  extracted=trafilatura.extract(downloaded,include_comments=False,include_tables=False) if downloaded else None
  return clean_text(extracted or fallback)[:12000]
 except Exception:
  LOG.exception("Article text extraction failed: %s",url)
  return clean_text(fallback)[:12000]

def collect_entries(feeds:list[dict[str,str]],now_ms:int)->list[dict[str,Any]]:
 rows=[]
 for feed in feeds:
  try:
   parsed=feedparser.parse(feed["url"])
   if getattr(parsed,"bozo",False): LOG.warning("RSS parse warning %s: %s",feed["url"],parsed.get("bozo_exception"))
   source=clean_text(parsed.feed.get("title",urlparse(feed["url"]).netloc))
   for entry in parsed.entries:
    title=clean_text(entry.get("title","")); url=str(entry.get("link","")).strip()
    if not title or urlparse(url).scheme not in ("http","https"): continue
    pub=published_ms(entry,now_ms)
    if pub>now_ms+300_000 or now_ms-pub>RETENTION_MS: continue
    fallback=clean_text(entry.get("summary",entry.get("description","")))
    rows.append({"title":title,"text":article_text(url,fallback),"sourceName":source,"sourceUrl":url,
     "publishedAtEpochMillis":pub,"location":{"country":feed["country"],"city":feed["city"]}})
  except Exception: LOG.exception("Feed failed: %s",feed["url"])
 return rows

def group_stories(entries:list[dict[str,Any]])->list[list[dict[str,Any]]]:
 groups={}
 for row in entries: groups.setdefault(cluster_id(row["title"],row["publishedAtEpochMillis"]),[]).append(row)
 return list(groups.values())

def ai_summary(group:list[dict[str,Any]],api_key:str)->dict[str,Any]:
 if not api_key: raise RuntimeError("GEMINI_API_KEY is missing")
 from google import genai
 source_text="\n\n".join(f"Kaynak: {x['sourceName']}\nBaşlık: {x['title']}\nMetin: {x['text'][:4500]}" for x in group[:8])
 prompt=(AI_SYSTEM_INSTRUCTION+" Türkçe ve tarafsız yanıt ver. Clickbait ifadelerini çıkar. Yalnızca kaynaklarda doğrulanan bilgileri kullan. "
 "JSON nesnesi döndür: title, summaryBullets (tam 3 kısa madde), category, sourceComparisonNote. "
 f"Kategori seçenekleri: {', '.join(CATEGORIES)}.\nKaynaklar:\n{source_text}")
 client=genai.Client(api_key=api_key)
 response=client.models.generate_content(model=os.getenv("GEMINI_MODEL","gemini-2.5-flash"),contents=prompt,
  config={"system_instruction":AI_SYSTEM_INSTRUCTION,"response_mime_type":"application/json"})
 result=json.loads(response.text or "{}")
 title=clean_text(str(result.get("title",""))); bullets=result.get("summaryBullets")
 if not title or not isinstance(bullets,list) or len(bullets)!=3 or any(not clean_text(str(x)) for x in bullets):
  raise ValueError("AI response must have title and exactly three non-empty bullets")
 category=str(result.get("category","Diğer"))
 if category not in CATEGORIES: category="Diğer"
 return {"title":title,"summaryBullets":[clean_text(str(x)) for x in bullets],"category":category,
  "sourceComparisonNote":clean_text(str(result.get("sourceComparisonNote","")))[:1000]}

def validate_document(doc:dict[str,Any],now_ms:int|None=None)->None:
 required={"newsId","title","summaryBullets","category","location","verifiedSourceCount","sourceComparisonNote",
 "storyClusterId","sourceName","sourceUrl","publishedAtEpochMillis","expiresAtEpochMillis","expiresAt"}
 missing=required-doc.keys()
 if missing: raise ValueError(f"Missing fields: {sorted(missing)}")
 if not isinstance(doc["summaryBullets"],list) or len(doc["summaryBullets"])!=3: raise ValueError("Exactly three summary bullets required")
 expected=expiry_epoch_millis(int(doc["publishedAtEpochMillis"]))
 if int(doc["expiresAtEpochMillis"])!=expected: raise ValueError("Invalid seven-day expiry")
 if now_ms is not None and int(doc["expiresAtEpochMillis"])<=now_ms: raise ValueError("Expired content cannot be stored")

def firestore_client():
 import firebase_admin
 from firebase_admin import credentials,firestore
 if not firebase_admin._apps:
  raw=os.getenv("FIREBASE_SERVICE_ACCOUNT_JSON")
  if raw: firebase_admin.initialize_app(credentials.Certificate(json.loads(raw)))
  else: firebase_admin.initialize_app()
 return firestore.client()

def remove_expired(db:Any,now_ms:int)->int:
 count=0
 for collection in ("news","events","comments","timeline"):
  for snap in db.collection(collection).where("expiresAtEpochMillis","<=",now_ms).stream():
   snap.reference.delete(); count+=1
 return count

def run()->dict[str,int]:
 now=int(datetime.now(timezone.utc).timestamp()*1000)
 feeds=feeds_from_environment(); entries=collect_entries(feeds,now); groups=group_stories(entries)
 db=firestore_client(); deleted=remove_expired(db,now); written=failed=0
 api_key=os.getenv("GEMINI_API_KEY")
 for group in groups:
  try:
   summary=ai_summary(group,api_key)
   primary=group[0]; pub=min(int(x["publishedAtEpochMillis"]) for x in group); expires=expiry_epoch_millis(pub)
   if expires<=now: continue
   cid=cluster_id(primary["title"],pub); news_id=hashlib.sha256(cid.encode()).hexdigest()[:32]
   doc={"newsId":news_id,**summary,"location":primary["location"],"verifiedSourceCount":len({x["sourceName"] for x in group}),
    "storyClusterId":cid,"sourceName":primary["sourceName"],"sourceUrl":primary["sourceUrl"],
    "publishedAtEpochMillis":pub,"expiresAtEpochMillis":expires,
    "expiresAt":datetime.fromtimestamp(expires/1000,tz=timezone.utc)}
   validate_document(doc,now); db.collection("news").document(news_id).set(doc,merge=True); written+=1
  except Exception: failed+=1; LOG.exception("Cluster failed: %s",group[0].get("title","unknown"))
 result={"feeds":len(feeds),"entries":len(entries),"clusters":len(groups),"written":written,"deleted":deleted,"failed":failed}
 LOG.info("Pipeline totals: %s",json.dumps(result,ensure_ascii=False))
 return result

if __name__=="__main__":
 try:
  result=run()
  if result["failed"]: raise SystemExit(1)
 except Exception:
  LOG.exception("EŞİK pipeline failed"); raise
