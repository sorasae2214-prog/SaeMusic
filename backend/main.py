import os, sqlite3, time, uuid, datetime
from typing import Optional
import httpx
from fastapi import FastAPI, Header, HTTPException
from fastapi.middleware.cors import CORSMiddleware
from pydantic import BaseModel, Field

app = FastAPI(title="SAE MUSIC API", version="1.0.0")
app.add_middleware(CORSMiddleware, allow_origins=["*"], allow_methods=["GET", "POST"], allow_headers=["*"])
DB = os.getenv("QUOTA_DB", "/tmp/sae_music_quota.sqlite3")
MUSIC_JOBS = {}

def db():
    con = sqlite3.connect(DB)
    con.execute("CREATE TABLE IF NOT EXISTS lyric_usage (device TEXT NOT NULL, day TEXT NOT NULL, count INTEGER NOT NULL, PRIMARY KEY(device, day))")
    return con

def device_id(value: Optional[str]):
    value = (value or "").strip()
    if len(value) < 8 or len(value) > 128:
        raise HTTPException(400, "شناسه نصب برنامه معتبر نیست")
    return value

def consume_lyric(device: str):
    day = datetime.datetime.now(datetime.timezone.utc).date().isoformat()
    con = db()
    try:
        con.execute("BEGIN IMMEDIATE")
        row = con.execute("SELECT count FROM lyric_usage WHERE device=? AND day=?", (device, day)).fetchone()
        used = row[0] if row else 0
        if used >= 5:
            raise HTTPException(429, "سهمیه امروز تمام شده است؛ روزانه ۵ ترانه هوشمند مجاز است.")
        if row:
            con.execute("UPDATE lyric_usage SET count=? WHERE device=? AND day=?", (used + 1, device, day))
        else:
            con.execute("INSERT INTO lyric_usage(device,day,count) VALUES(?,?,1)", (device, day))
        con.commit()
        return used + 1
    except Exception:
        con.rollback()
        raise
    finally:
        con.close()

class LyricsRequest(BaseModel):
    subject: str = Field(min_length=2, max_length=1200)
    language: str = "fa"
    style: str = Field(default="پاپ مدرن ایرانی", max_length=500)

class MusicRequest(BaseModel):
    lyrics: str = Field(min_length=2, max_length=5000)
    title: str = Field(default="SAE MUSIC", max_length=80)
    style: str = Field(default="Modern Iranian Pop", max_length=1024)
    gender: str = "male"
    output_format: str = "mp3"

@app.get("/health")
def health():
    return {"ok": True, "service": "SAE MUSIC API"}

@app.get("/v1/usage")
def usage(x_device_id: Optional[str] = Header(default=None)):
    device = device_id(x_device_id)
    day = datetime.datetime.now(datetime.timezone.utc).date().isoformat()
    con = db()
    try:
        row = con.execute("SELECT count FROM lyric_usage WHERE device=? AND day=?", (device, day)).fetchone()
        used = row[0] if row else 0
        return {"used": used, "limit": 5, "remaining": max(0, 5-used), "resets": "00:00 UTC"}
    finally: con.close()

@app.post("/v1/lyrics")
async def lyrics(req: LyricsRequest, x_device_id: Optional[str] = Header(default=None)):
    device = device_id(x_device_id)
    used = consume_lyric(device)
    provider = os.getenv("LYRICS_PROVIDER", "gemini").lower()
    lang = {"fa":"تمام ترانه را به فارسی معیار و طبیعی بنویس.", "en":"Write in natural idiomatic English.", "both":"Write a natural bilingual Persian-English song."}.get(req.language, "تمام ترانه را به فارسی معیار و طبیعی بنویس.")
    prompt = f"You are a senior professional songwriter. Create a complete original song about: {req.subject}. Language: {lang} Style: {req.style}. Include [Intro], [Verse 1], [Pre-Chorus], [Chorus], [Verse 2], [Bridge], [Final Chorus], [Outro]. Natural singable lines, memorable hook, coherent story. No imitation of named artists or existing songs. End with a short [Production Brief]. Output only the song."
    if provider == "openrouter":
        key = os.getenv("OPENROUTER_API_KEY")
        if not key: raise HTTPException(503, "کلید OpenRouter در سرور تنظیم نشده است")
        url = "https://openrouter.ai/api/v1/chat/completions"
        headers = {"Authorization": f"Bearer {key}", "Content-Type":"application/json"}
        payload = {"model":os.getenv("OPENROUTER_MODEL","openrouter/auto"),"messages":[{"role":"user","content":prompt}],"temperature":0.85,"max_tokens":6000}
    else:
        key = os.getenv("GEMINI_API_KEY")
        if not key: raise HTTPException(503, "کلید Gemini در سرور تنظیم نشده است")
        model = os.getenv("GEMINI_MODEL", "gemini-2.5-flash")
        url = f"https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent?key={key}"
        headers = {"Content-Type":"application/json"}
        payload = {"contents":[{"parts":[{"text":prompt}]}],"generationConfig":{"temperature":0.85,"maxOutputTokens":6000}}
    async with httpx.AsyncClient(timeout=90) as client:
        response = await client.post(url, headers=headers, json=payload)
    if response.status_code >= 400:
        raise HTTPException(502, "ارائه‌دهنده ترانه‌سرایی خطا داد: " + response.text[:300])
    data = response.json()
    if provider == "openrouter":
        result = (((data.get("choices") or [{}])[0].get("message") or {}).get("content") or "").strip()
    else:
        result = "".join(p.get("text", "") for p in (((data.get("candidates") or [{}])[0].get("content") or {}).get("parts") or [])).strip()
    if not result: raise HTTPException(502, "پاسخ خالی از سرویس ترانه‌سرایی")
    return {"lyrics": result, "used": used, "limit": 5, "remaining": 5-used}

@app.post("/v1/music/start")
async def music_start(req: MusicRequest):
    key = os.getenv("FAL_KEY")
    if not key: raise HTTPException(503, "کلید FAL در تنظیمات سرور ثبت نشده است")
    if req.output_format not in ("mp3", "wav", "flac"): raise HTTPException(400, "فرمت خروجی نامعتبر است")
    if req.gender not in ("male", "female"): raise HTTPException(400, "جنس صدای خواننده نامعتبر است")
    payload = {"lyrics":req.lyrics,"prompt":req.style,"gender":req.gender,"num_outputs":1,"output_format":req.output_format,"enable_safety_checker":True}
    async with httpx.AsyncClient(timeout=45) as client:
        response = await client.post("https://queue.fal.run/mureka/v9/generate/song", headers={"Authorization":f"Key {key}","Content-Type":"application/json"}, json=payload)
    if response.status_code >= 400: raise HTTPException(502, "سرویس ساخت موسیقی خطا داد: " + response.text[:300])
    data=response.json(); rid=data.get("request_id")
    if not rid or not data.get("status_url") or not data.get("response_url"): raise HTTPException(502,"پاسخ صف ساخت موسیقی ناقص است")
    MUSIC_JOBS[rid]={"status_url":data["status_url"],"response_url":data["response_url"],"created":time.time()}
    return {"request_id":rid}

@app.get("/v1/music/{request_id}/status")
async def music_status(request_id: str):
    job=MUSIC_JOBS.get(request_id)
    if not job: raise HTTPException(404,"درخواست پیدا نشد؛ ممکن است سرور دوباره راه‌اندازی شده باشد")
    async with httpx.AsyncClient(timeout=30) as client:
        response=await client.get(job["status_url"],headers={"Authorization":f"Key {os.getenv('FAL_KEY','')}"})
    if response.status_code >= 400: raise HTTPException(502,"خطا در بررسی وضعیت ساخت موسیقی")
    data=response.json(); return {"status":data.get("status","IN_PROGRESS"),"error":data.get("error")}

@app.get("/v1/music/{request_id}/result")
async def music_result(request_id: str):
    job=MUSIC_JOBS.get(request_id)
    if not job: raise HTTPException(404,"درخواست پیدا نشد")
    async with httpx.AsyncClient(timeout=45) as client:
        response=await client.get(job["response_url"],headers={"Authorization":f"Key {os.getenv('FAL_KEY','')}"})
    if response.status_code >= 400: raise HTTPException(502,"نتیجه آهنگ هنوز آماده نیست")
    data=response.json(); audio=(data.get("audio") or {}).get("url")
    if not audio: raise HTTPException(502,"آدرس فایل صوتی در پاسخ وجود ندارد")
    return {"audio_url":audio,"song_id":data.get("song_id",request_id)}
