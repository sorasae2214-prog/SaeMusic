# سرور SAE MUSIC برای Render

این پوشه یک API واسط است؛ کلیدهای ارائه‌دهندگان فقط در Environment Variables سرور Render ذخیره می‌شوند و داخل APK قرار نمی‌گیرند.

## متغیرهای لازم در Render
- `GEMINI_API_KEY` برای ترانه‌سرایی با Gemini (Secret)
- `FAL_KEY` برای تولید آهنگ کامل با Mureka از طریق fal.ai (Secret)
- `LYRICS_PROVIDER` برابر `gemini` یا `openrouter`
- در حالت OpenRouter: `OPENROUTER_API_KEY` و در صورت نیاز `OPENROUTER_MODEL`

سهمیه ترانه‌سرایی در API پنج درخواست روزانه به‌ازای شناسه نصب برنامه است. توجه: نسخه فعلی از SQLite روی دیسک موقت Render Free استفاده می‌کند؛ با راه‌اندازی مجدد یا deploy، شمارنده ممکن است پاک شود. برای سهمیه دائمی باید دیتابیس پایدار/اشتراکی متصل شود. این سهمیه یک محدودیت پایه است، نه سامانه ضدتقلب قوی.

## Deploy
در Render گزینه New + Web Service را بزنید و مخزن GitHub را انتخاب کنید. Root Directory=`backend`، Build Command=`pip install -r requirements.txt` و Start Command=`uvicorn main:app --host 0.0.0.0 --port $PORT` باشد. Health Check Path=`/health`.
