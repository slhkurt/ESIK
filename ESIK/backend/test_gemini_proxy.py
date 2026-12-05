import pytest

from gemini_proxy import build_gemini_request


def valid_payload():
    return {
        "systemInstruction": {"parts": [{"text": "Yalnızca sağlanan haberlerden yanıt ver."}]},
        "contents": [
            {
                "role": "user",
                "parts": [{"text": "Bugün ne oldu? [NEWS_ID=sample-1]"}],
            }
        ],
    }


def test_build_gemini_request_preserves_system_instruction_and_news_context():
    request = build_gemini_request(valid_payload())
    assert request["systemInstruction"]["parts"][0]["text"].startswith("Yalnızca")
    assert "NEWS_ID=sample-1" in request["contents"][0]["parts"][0]["text"]
    assert request["generationConfig"]["maxOutputTokens"] == 1400
    assert "temperature" not in request["generationConfig"]
    assert "topP" not in request["generationConfig"]


def test_build_gemini_request_rejects_missing_contents():
    payload = valid_payload()
    payload["contents"] = []
    with pytest.raises(ValueError):
        build_gemini_request(payload)


def test_build_gemini_request_rejects_large_prompt():
    payload = valid_payload()
    payload["contents"][0]["parts"][0]["text"] = "x" * 24_001
    with pytest.raises(ValueError):
        build_gemini_request(payload)


def test_build_gemini_request_rejects_non_object():
    with pytest.raises(ValueError):
        build_gemini_request("not-json-object")