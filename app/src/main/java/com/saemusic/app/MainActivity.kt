package com.saemusic.app

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.*
import android.text.InputType
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

class MainActivity : Activity() {
    private val bg = Color.rgb(12, 18, 30)
    private val panel = Color.rgb(25, 35, 52)
    private val orange = Color.rgb(255, 153, 42)
    private lateinit var topic: EditText
    private lateinit var output: EditText
    private lateinit var language: Spinner
    private lateinit var provider: Spinner
    private lateinit var model: EditText
    private lateinit var apiKey: EditText
    private lateinit var style: EditText
    private lateinit var status: TextView
    private lateinit var generate: Button
    private val prefs by lazy { getSharedPreferences("sae_music", MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        render()
        output.setText(prefs.getString("draft", ""))
        language.setSelection(prefs.getInt("language", 0))
        provider.setSelection(prefs.getInt("provider", 0))
        model.setText(prefs.getString("model", "gemini-2.5-flash"))
        apiKey.setText(prefs.getString("api_key", ""))
        style.setText(prefs.getString("style", "پاپ مدرن ایرانی، احساسی، حرفه‌ای"))
        updateModelHint()
    }

    private fun render() {
        val scroll = ScrollView(this)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 26, 22, 28)
            setBackgroundColor(bg)
        }
        scroll.addView(root)
        setContentView(scroll)

        root.addView(TextView(this).apply {
            text = "♫  SAE MUSIC"
            textSize = 30f; setTextColor(orange); gravity = Gravity.CENTER
            setPadding(0, 8, 0, 4); typeface = android.graphics.Typeface.DEFAULT_BOLD
        })
        root.addView(label("AI SONGWRITING STUDIO  •  PROFESSIONAL"))
        root.addView(label("ایده‌ات را به ترانه‌ای کامل و خوش‌ساخت تبدیل کن."))

        root.addView(label("زبان ترانه"))
        language = Spinner(this)
        language.adapter = adapter(listOf("فارسی", "English", "فارسی و English"))
        root.addView(language, match())

        root.addView(label("موتور هوش مصنوعی"))
        provider = Spinner(this)
        provider.adapter = adapter(listOf("Gemini", "OpenRouter", "آفلاین — پیش‌نویس پایه"))
        root.addView(provider, match())
        provider.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                updateModelHint()
            }
        }

        root.addView(label("مدل (قابل تغییر)"))
        model = edit("gemini-2.5-flash", false)
        root.addView(model, match())

        root.addView(label("کلید API"))
        apiKey = edit("کلید API سرویس انتخاب‌شده را وارد کنید", true)
        apiKey.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        root.addView(apiKey, match())
        root.addView(label("کلید API فقط روی همین گوشی ذخیره می‌شود. برای امنیت بیشتر، از کلید اختصاصی با محدودیت مصرف استفاده کنید."))

        root.addView(label("موضوع یا ایده ترانه"))
        topic = edit("مثلاً انتظار، عشق، دلتنگی، امید، داستان یک جدایی...", false)
        topic.minLines = 3
        root.addView(topic, match())

        root.addView(label("سبک و حال‌وهوای موسیقی"))
        style = edit("پاپ مدرن ایرانی، احساسی، حرفه‌ای", false)
        root.addView(style, match())

        generate = button("✦  ساخت ترانه حرفه‌ای")
        root.addView(generate, match())
        generate.setOnClickListener { generateSong() }

        root.addView(label("متن ترانه"))
        output = edit("ترانه ساخته‌شده اینجا نمایش داده می‌شود...", false)
        output.minLines = 12
        output.gravity = Gravity.TOP
        output.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        root.addView(output, match())

        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val save = button("ذخیره")
        val copy = button("کپی متن")
        row.addView(save, LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(copy, LinearLayout.LayoutParams(0, -2, 1f))
        root.addView(row)
        save.setOnClickListener {
            persist()
            status.text = "ترانه و تنظیمات روی گوشی ذخیره شد."
        }
        copy.setOnClickListener {
            val cm = getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager
            cm.setPrimaryClip(android.content.ClipData.newPlainText("SAE MUSIC", output.text))
            status.text = "متن ترانه کپی شد."
        }

        val clear = button("پاک‌کردن متن")
        root.addView(clear)
        clear.setOnClickListener { output.setText("") }

        status = label("آماده به کار — برای تولید آنلاین، موتور و کلید API معتبر انتخاب کنید.")
        root.addView(status)
    }

    private fun updateModelHint() {
        if (!::model.isInitialized) return
        val default = when (provider.selectedItemPosition) {
            0 -> "gemini-2.5-flash"
            1 -> "openrouter/auto"
            else -> "offline"
        }
        if (model.text.isNullOrBlank() || model.text.toString() == "offline") model.setText(default)
        model.hint = if (provider.selectedItemPosition == 0) "مثلاً gemini-2.5-flash"
                     else if (provider.selectedItemPosition == 1) "مثلاً openrouter/auto یا نام مدل دلخواه"
                     else "حالت آفلاین"
    }

    private fun generateSong() {
        val idea = topic.text.toString().trim()
        if (idea.isEmpty()) {
            Toast.makeText(this, "ابتدا موضوع ترانه را بنویسید.", Toast.LENGTH_SHORT).show()
            return
        }
        persist()
        if (provider.selectedItemPosition == 2) {
            output.setText(offlineDraft(idea))
            status.text = "پیش‌نویس پایه آفلاین ساخته شد؛ برای کیفیت حرفه‌ای از Gemini یا OpenRouter استفاده کنید."
            return
        }
        val key = apiKey.text.toString().trim()
        if (key.isEmpty()) {
            status.text = "کلید API وارد نشده است."
            Toast.makeText(this, "برای تولید آنلاین، کلید API لازم است.", Toast.LENGTH_LONG).show()
            return
        }

        val selectedProvider = provider.selectedItemPosition
        val selectedModel = model.text.toString().trim().ifBlank {
            if (selectedProvider == 0) "gemini-2.5-flash" else "openrouter/auto"
        }
        val prompt = buildProfessionalPrompt(
            idea,
            language.selectedItemPosition,
            style.text.toString().trim()
        )
        generate.isEnabled = false
        status.text = "در حال ساخت ترانه با هوش مصنوعی…"
        thread {
            try {
                val result = if (selectedProvider == 0) {
                    callGemini(key, selectedModel, prompt)
                } else {
                    callOpenRouter(key, selectedModel, prompt)
                }
                runOnUiThread {
                    output.setText(result)
                    status.text = "ترانه با موفقیت دریافت شد. برای نگهداری، ذخیره را بزنید."
                    generate.isEnabled = true
                    persist()
                }
            } catch (e: Exception) {
                runOnUiThread {
                    status.text = "خطا: ${e.message ?: "ارتباط برقرار نشد"}"
                    generate.isEnabled = true
                }
            }
        }
    }

    private fun buildProfessionalPrompt(idea: String, lang: Int, musicStyle: String): String {
        val languageRule = when (lang) {
            1 -> "Write the complete song in natural, idiomatic English."
            2 -> "Write a natural bilingual Persian-English song. Keep language switches intentional and musical; do not translate every line mechanically."
            else -> "تمام ترانه را به فارسی معیار و روان بنویس؛ از عبارت‌های مصنوعی و ترجمه‌زده دوری کن."
        }
        return """
You are the lead songwriter and lyric editor of a top-tier contemporary music studio.
Create an original, emotionally convincing, commercially polished song based on this idea:
$idea

Language: $languageRule
Musical direction: $musicStyle

PROFESSIONAL WRITING REQUIREMENTS:
- Deliver a complete song, not an outline or advice.
- Give it a memorable, concise title and a strong central emotional hook.
- Use a clear structure: [Verse 1], [Pre-Chorus], [Chorus], [Verse 2], [Pre-Chorus], [Chorus], [Bridge], [Final Chorus].
- Make the chorus memorable, singable, emotionally powerful, and easy to repeat.
- Maintain natural rhythm, balanced line lengths, coherent rhyme where it serves the song, and vivid but believable imagery.
- Avoid clichés, filler lines, forced rhymes, awkward syntax, repeated ideas, and unnatural word choices.
- Develop the story and emotional intensity from verse to verse.
- Keep the lyric performable by a human singer; do not add production commentary inside the lyric.
- Do not imitate any named singer or copyrighted song. Create an original voice and phrasing.
- After the lyric, add a short separate section titled [Songwriter Notes] with suggested tempo (BPM), mood, vocal delivery, and arrangement direction.
- Output only the finished song and the concise songwriter notes.
""".trimIndent()
    }

    private fun callGemini(key: String, modelName: String, prompt: String): String {
        val url = URL("https://generativelanguage.googleapis.com/v1beta/models/$modelName:generateContent?key=$key")
        val body = JSONObject().put("contents", JSONArray().put(
            JSONObject().put("parts", JSONArray().put(JSONObject().put("text", prompt)))
        )).put("generationConfig", JSONObject().put("temperature", 0.9).put("maxOutputTokens", 5000))
        val response = request(url, body.toString(), null)
        val json = JSONObject(response)
        val candidates = json.optJSONArray("candidates") ?: throw Exception(json.optJSONObject("error")?.optString("message") ?: "پاسخ Gemini خالی است")
        val parts = candidates.optJSONObject(0)?.optJSONObject("content")?.optJSONArray("parts")
            ?: throw Exception("متن ترانه در پاسخ Gemini پیدا نشد")
        val out = StringBuilder()
        for (i in 0 until parts.length()) out.append(parts.optJSONObject(i)?.optString("text").orEmpty())
        return out.toString().trim().ifBlank { throw Exception("پاسخ Gemini خالی بود") }
    }

    private fun callOpenRouter(key: String, modelName: String, prompt: String): String {
        val url = URL("https://openrouter.ai/api/v1/chat/completions")
        val messages = JSONArray()
            .put(JSONObject().put("role", "system").put("content", "You are an expert professional songwriter and lyric editor."))
            .put(JSONObject().put("role", "user").put("content", prompt))
        val body = JSONObject().put("model", modelName)
            .put("messages", messages)
            .put("temperature", 0.9)
            .put("max_tokens", 5000)
        val response = request(url, body.toString(), key)
        val json = JSONObject(response)
        val choices = json.optJSONArray("choices") ?: throw Exception(json.optJSONObject("error")?.optString("message") ?: "پاسخ OpenRouter خالی است")
        return choices.optJSONObject(0)?.optJSONObject("message")?.optString("content")
            ?.trim()?.takeIf { it.isNotBlank() } ?: throw Exception("متن ترانه در پاسخ OpenRouter پیدا نشد")
    }

    private fun request(url: URL, body: String, bearer: String?): String {
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 25000
            readTimeout = 90000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            if (bearer != null) setRequestProperty("Authorization", "Bearer $bearer")
            if (url.host.contains("openrouter")) {
                setRequestProperty("HTTP-Referer", "https://saemusic.app")
                setRequestProperty("X-Title", "SAE MUSIC")
            }
        }
        try {
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                val message = try { JSONObject(text).optJSONObject("error")?.optString("message") } catch (_: Exception) { null }
                throw Exception(message?.takeIf { it.isNotBlank() } ?: "خطای سرور ($code): ${text.take(300)}")
            }
            return text
        } finally {
            conn.disconnect()
        }
    }

    private fun offlineDraft(idea: String): String {
        return """عنوان: $idea

[بند اول]
باز شب از راه رسید و سکوت خانه سنگین است
رد پای خاطراتت هنوز اینجا و شیرین است
به هر سو رو کنم تصویر تو پیداست
دلم در جست‌وجوی لحظه‌ای با تو، همین‌جاست

[پیش‌ترجیع]
هرچه از این فاصله گفتم، دلم باور نکرد
هیچ‌کس جای تو را در دل من پر نکرد

[ترجیع‌بند]
$idea، ای صدای مانده در جانم
ای چراغ روشن شب‌های بارانم
تا نفس در سینه دارم، قصه‌ات با من می‌ماند
عشق اگر دور است، باز از قلب من چیزی نمی‌کاهد

[بند دوم]
از کنار پنجره آرام، خاطراتت می‌گذرند
ثانیه‌ها بی‌تو انگار از نفس افتاده‌اند
شاید این راه بلند آخرش نوری شود
شاید این دل خسته با فردا صبوری کند

[پل]
اگر یک بار دیگر فرصت دیدار باشد
تمام بغض این سال‌ها آماده گفتار باشد

[یادداشت ترانه‌سرا]
این نسخه پیش‌نویس آفلاین است؛ برای پرداخت حرفه‌ای، وزن و قافیه را متناسب با ملودی بازنویسی کنید."""
    }

    private fun persist() {
        prefs.edit()
            .putString("draft", output.text.toString())
            .putString("model", model.text.toString())
            .putString("api_key", apiKey.text.toString())
            .putString("style", style.text.toString())
            .putInt("language", language.selectedItemPosition)
            .putInt("provider", provider.selectedItemPosition)
            .apply()
    }

    private fun edit(hintText: String, single: Boolean) = EditText(this).apply {
        hint = hintText
        setTextColor(Color.WHITE); setHintTextColor(Color.LTGRAY)
        setBackgroundColor(panel); setPadding(14, 12, 14, 12)
        if (single) inputType = InputType.TYPE_CLASS_TEXT
    }
    private fun label(s: String) = TextView(this).apply {
        text = s; textSize = 14f; setTextColor(Color.rgb(225, 231, 240))
        setPadding(2, 12, 2, 7)
    }
    private fun button(s: String) = Button(this).apply {
        text = s; setTextColor(Color.WHITE); setBackgroundColor(orange); textSize = 14f
    }
    private fun adapter(items: List<String>) =
        ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, items)
    private fun match() = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 9 }
}
