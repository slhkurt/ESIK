import json
import os
import urllib.error
import urllib.request

import firebase_admin
import functions_framework
from firebase_admin import auth

MAX_REQUEST_BYTES = 32_000
GEMINI_API_BASE = "https://generativelanguage.googleapis.com/v1beta/models"


def _json_response(body, status=200):
    return (
        json.dumps(body, ensure_ascii=False),
        status,
        {
            "Content-Type": "application/json; charset=utf-8",
            "Access-Control-Allow-Origin": "*",
            "Access-Control-Allow-Headers": "Authorization, Content-Type",
            "Access-Control-Allow-Methods": "POST, OPTIONS",
            "Cache-Control": "no-store",
        },
    )


def build_gemini_request(payload):
    if not isinstance(payload, dict):
        raise ValueError("JSON nesnesi bekleniyor.")
    system_instruction = payload.get("systemInstruction")
    contents = payload.get("contents")
    if not isinstance(system_instruction, dict) or not isinstance(system_instruction.get("parts"), list):
        raise ValueError("systemInstruction.parts zorunludur.")
    if not isinstance(contents, list) or not contents:
        raise ValueError("En az bir contents öğesi zorunludur.")

    text_parts = []
    for content in contents:
        if not isinstance(content, dict) or not isinstance(content.get("parts"), list):
            raise ValueError("Geçersiz contents öğesi.")
        for part in content["parts"]:
            if isinstance(part, dict) and isinstance(part.get("text"), str):
                text_parts.append(part["text"])
    if not text_parts or sum(len(part) for part in text_parts) > 24_000:
        raise ValueError("İstek metni boş veya izin verilen boyuttan büyük.")

    return {
        "systemInstruction": system_instruction,
        "contents": contents,
        "generationConfig": {"maxOutputTokens": 1400},
    }


def _verify_firebase_bearer(request):
    authorization = request.headers.get("Authorization", "")
    if not authorization.startswith("Bearer "):
        raise PermissionError("Firebase kimlik doğrulama belirteci gerekli.")
    if not firebase_admin._apps:
        firebase_admin.initialize_app()
    token = authorization.removeprefix("Bearer ").strip()
    if not token:
        raise PermissionError("Firebase kimlik doğrulama belirteci boş.")
    return auth.verify_id_token(token, check_revoked=True)


@functions_framework.http
def gemini_proxy(request):
    if request.method == "OPTIONS":
        return _json_response({}, 204)
    if request.method != "POST":
        return _json_response({"error": "Yalnızca POST desteklenir."}, 405)

    raw_body = request.get_data(cache=True)
    if len(raw_body) > MAX_REQUEST_BYTES:
        return _json_response({"error": "İstek boyutu sınırı aşıldı."}, 413)
    try:
        _verify_firebase_bearer(request)
    except Exception:
        return _json_response({"error": "Kimlik doğrulaması başarısız."}, 401)

    try:
        payload = request.get_json(silent=False)
        gemini_payload = build_gemini_request(payload)
    except Exception as error:
        return _json_response({"error": str(error)}, 400)

    api_key = os.environ.get("GEMINI_API_KEY", "").strip()
    model = os.environ.get("GEMINI_MODEL", "gemini-3.5-flash-lite").strip()
    if not api_key:
        return _json_response({"error": "Sunucu Gemini anahtarı yapılandırılmamış."}, 503)

    endpoint = f"{GEMINI_API_BASE}/{model}:generateContent"
    request_data = json.dumps(gemini_payload, ensure_ascii=False).encode("utf-8")
    upstream = urllib.request.Request(
        endpoint,
        data=request_data,
        headers={"Content-Type": "application/json; charset=utf-8", "x-goog-api-key": api_key},
        method="POST",
    )
    try:
        with urllib.request.urlopen(upstream, timeout=30) as response:
            body = response.read().decode("utf-8")
            return body, response.status, {
                "Content-Type": "application/json; charset=utf-8",
                "Access-Control-Allow-Origin": "*",
                "Cache-Control": "no-store",
            }
    except urllib.error.HTTPError as error:
        details = error.read().decode("utf-8", errors="replace")
        return _json_response({"error": "Gemini API isteği başarısız.", "details": details[:2000]}, 502)
    except (urllib.error.URLError, TimeoutError):
        return _json_response({"error": "Gemini API bağlantısı zaman aşımına uğradı."}, 504)