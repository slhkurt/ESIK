import { createClient } from "https://esm.sh/@supabase/supabase-js@2.57.0";

const cors = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, apikey, content-type, x-client-info",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
  "Cache-Control": "no-store",
};
function json(body: unknown, status = 200) {
  return new Response(JSON.stringify(body), { status, headers: { ...cors, "Content-Type": "application/json; charset=utf-8" } });
}
Deno.serve(async (request: Request) => {
  if (request.method === "OPTIONS") return new Response(null, { status: 204, headers: cors });
  if (request.method !== "POST") return json({ error: "Yalnızca POST desteklenir." }, 405);
  const authorization = request.headers.get("Authorization") ?? "";
  if (!authorization.startsWith("Bearer ")) return json({ error: "Supabase oturumu gerekli." }, 401);
  const url = Deno.env.get("SUPABASE_URL") ?? "";
  const anonKey = Deno.env.get("SUPABASE_ANON_KEY") ?? Deno.env.get("SUPABASE_PUBLISHABLE_KEY") ?? "";
  const supabase = createClient(url, anonKey, { global: { headers: { Authorization: authorization } }, auth: { persistSession: false, autoRefreshToken: false } });
  const { data: { user }, error: authError } = await supabase.auth.getUser();
  if (authError || !user) return json({ error: "Kimlik doğrulaması başarısız." }, 401);
  const raw = await request.text();
  if (new TextEncoder().encode(raw).length > 32000) return json({ error: "İstek boyutu sınırı aşıldı." }, 413);
  let payload: Record<string, unknown>;
  try {
    payload = JSON.parse(raw);
    const instruction = payload.systemInstruction as { parts?: unknown[] } | undefined;
    const contents = payload.contents;
    if (!instruction || !Array.isArray(instruction.parts) || !Array.isArray(contents) || contents.length === 0) return json({ error: "Geçersiz Gemini isteği." }, 400);
    const textParts = contents.flatMap((item: any) => Array.isArray(item?.parts) ? item.parts : []).filter((part: any) => typeof part?.text === "string");
    if (textParts.length === 0 || textParts.reduce((n: number, part: any) => n + part.text.length, 0) > 24000) return json({ error: "İstek metni boş veya izin verilen boyuttan büyük." }, 400);
  } catch {
    return json({ error: "Geçersiz JSON." }, 400);
  }
  const apiKey = Deno.env.get("GEMINI_API_KEY") ?? "";
  const model = Deno.env.get("GEMINI_MODEL") ?? "gemini-2.5-flash";
  if (!apiKey) return json({ error: "Sunucu Gemini anahtarı yapılandırılmamış." }, 503);
  const endpoint = `https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(model)}:generateContent`;
  const upstream = await fetch(endpoint, {
    method: "POST",
    headers: { "Content-Type": "application/json", "x-goog-api-key": apiKey },
    body: JSON.stringify({ systemInstruction: payload.systemInstruction, contents: payload.contents, generationConfig: { maxOutputTokens: 1400 } }),
  }).catch(() => null);
  if (!upstream) return json({ error: "Gemini API bağlantısı zaman aşımına uğradı." }, 504);
  if (!upstream.ok) return json({ error: "Gemini API isteği başarısız.", details: (await upstream.text()).slice(0, 2000) }, 502);
  return new Response(await upstream.text(), { status: 200, headers: { ...cors, "Content-Type": "application/json; charset=utf-8" } });
});