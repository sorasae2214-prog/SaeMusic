package com.saemusic.app

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.content.ContentValues
import android.provider.MediaStore
import android.view.Gravity
import android.view.View
import android.widget.*
import android.media.MediaPlayer
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.io.File
import java.io.FileOutputStream
import kotlin.concurrent.thread

class MainActivity : Activity() {
    private val bg = Color.rgb(10,15,27)
    private val panel = Color.rgb(23,32,49)
    private val panel2 = Color.rgb(31,43,64)
    private val orange = Color.rgb(255,153,42)
    private val white = Color.rgb(242,245,250)
    private val muted = Color.rgb(166,178,197)
    private val prefs by lazy { getSharedPreferences("sae_music", MODE_PRIVATE) }
    private lateinit var root: LinearLayout
    private lateinit var body: LinearLayout
    private lateinit var status: TextView
    private lateinit var idea: EditText
    private lateinit var lyrics: EditText
    private lateinit var lyricStyle: EditText
    private lateinit var lyricLanguage: Spinner
    private lateinit var lyricProvider: Spinner
    private lateinit var lyricModel: EditText
    private lateinit var lyricKey: EditText
    private lateinit var musicKey: EditText
    private lateinit var musicStyle: EditText
    private lateinit var musicMood: Spinner
    private lateinit var styleTemplate: Spinner
    private lateinit var instruments: EditText
    private var selectedBpm = 112
    private lateinit var vocalGender: Spinner
    private lateinit var outputFormat: Spinner
    private lateinit var trackTitle: EditText
    private lateinit var trackLabel: TextView
    private var player: MediaPlayer? = null
    private var currentFile: File? = null
    private var busy = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        val scroll = ScrollView(this)
        root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(18,18,18,28); setBackgroundColor(bg) }
        scroll.addView(root)
        setContentView(scroll)
        root.addView(TextView(this).apply {
            text = "♫  SAE MUSIC"; textSize = 29f; setTextColor(orange); gravity = Gravity.CENTER
            typeface = Typeface.DEFAULT_BOLD; setPadding(0,8,0,2)
        })
        root.addView(TextView(this).apply { text = "AI MUSIC PRODUCTION STUDIO"; textSize = 11f; letterSpacing = 2f; gravity = Gravity.CENTER; setTextColor(muted); setPadding(0,0,0,16) })
        val nav = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(3,3,3,3); setBackgroundColor(panel) }
        listOf("خانه" to ::home, "ترانه" to ::lyricsPage, "ساخت آهنگ" to ::musicPage, "کتابخانه" to ::library, "راهنما" to ::settings).forEach { (name, action) ->
            val b = Button(this).apply { text = name; isAllCaps = false; textSize = 10f; setTextColor(white); setBackgroundColor(panel2); setPadding(1,3,1,3) }
            nav.addView(b, LinearLayout.LayoutParams(0, dp(44), 1f)); b.setOnClickListener { action() }
        }
        root.addView(nav)
        body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0,12,0,0) }
        root.addView(body)
        status = label("آماده‌به‌کار", muted); root.addView(status)
        home()
    }

    private fun reset(title: String, subtitle: String) {
        body.removeAllViews()
        body.addView(TextView(this).apply { text = title; textSize = 22f; setTextColor(white); typeface = Typeface.DEFAULT_BOLD; setPadding(0,8,0,4) })
        body.addView(label(subtitle, muted))
    }

    private fun home() {
        reset("استودیوی موسیقی هوشمند", "از ایده و ترانه تا آهنگ کامل با خواننده و خروجی صوتی")
        card("۱. ترانه‌سرای حرفه‌ای", "ساخت ترانه فارسی، انگلیسی یا دوزبانه با ساختار استاندارد آهنگ")
        card("۲. تولید آهنگ با خواننده", "تبدیل متن ترانه به اجرای آوازی و موسیقی کامل با موتور Mureka v9")
        card("۳. کنترل تنظیمات موسیقی", "سبک، حس، سازبندی، جنس صدای خواننده و فرمت خروجی")
        card("۴. کتابخانه و خروجی", "پخش، ذخیره محلی و انتقال آهنگ به پوشه Music گوشی")
        body.addView(button("شروع ترانه‌سرایی", orange) { lyricsPage() })
        body.addView(button("ساخت آهنگ از متن ترانه", panel2) { musicPage() })
        body.addView(label("برای تولید آنلاین آهنگ باید کلید API سرویس fal.ai و اعتبار کافی داشته باشی. هزینه هر تولید طبق تعرفه ارائه‌دهنده است.", muted))
    }

    private fun lyricsPage() {
        reset("ترانه‌سرای حرفه‌ای", "Professional • فارسی، انگلیسی و دوزبانه")
        idea = edit("موضوع، داستان یا احساس ترانه را بنویس…", 3)
        idea.setText(prefs.getString("idea","") ?: "")
        body.addView(label("ایده یا موضوع")); body.addView(idea)
        lyricLanguage = spinner(listOf("فارسی","English","فارسی + English"), prefs.getInt("language",0))
        body.addView(label("زبان ترانه")); body.addView(lyricLanguage)
        lyricStyle = edit("پاپ مدرن ایرانی، احساسی، سینمایی",2)
        lyricStyle.setText(prefs.getString("lyric_style","پاپ مدرن ایرانی، احساسی، سینمایی") ?: "")
        body.addView(label("سبک و حال‌وهوا")); body.addView(lyricStyle)
        lyricProvider = spinner(listOf("Gemini","OpenRouter","پیش‌نویس آفلاین"),prefs.getInt("provider",0))
        body.addView(label("موتور ترانه‌سرایی")); body.addView(lyricProvider)
        lyricModel = edit("gemini-2.5-flash",1); lyricModel.setText(prefs.getString("lyric_model","gemini-2.5-flash"))
        body.addView(label("نام مدل")); body.addView(lyricModel)
        lyricKey = edit("کلید API Gemini یا OpenRouter",1).apply { inputType = 129 }
        lyricKey.setText(prefs.getString("lyric_key",""))
        body.addView(label("کلید API ترانه‌سرایی")); body.addView(lyricKey)
        body.addView(button("✦ تولید ترانه حرفه‌ای",orange) { generateLyrics() })
        lyrics = edit("متن ترانه قابل ویرایش…",12); lyrics.setText(prefs.getString("lyrics",""))
        body.addView(label("متن ترانه")); body.addView(lyrics)
        body.addView(button("ذخیره ترانه",panel2) { saveLyrics(); toast("ترانه ذخیره شد") })
        body.addView(button("ارسال ترانه به استودیوی ساخت آهنگ",panel2) { saveLyrics(); musicPage() })
    }

    private fun generateLyrics() {
        val subject = idea.text.toString().trim()
        val key = lyricKey.text.toString().trim()
        val p = lyricProvider.selectedItemPosition
        if (subject.isBlank()) { toast("ابتدا موضوع ترانه را بنویس"); return }
        if (p != 2 && key.isBlank()) { toast("کلید API را وارد کن"); return }
        val prompt = lyricPrompt(subject,lyricLanguage.selectedItemPosition,lyricStyle.text.toString())
        val model = lyricModel.text.toString().trim().ifBlank { "gemini-2.5-flash" }
        saveLyrics(); setBusy(true,"در حال نوشتن ترانه حرفه‌ای…")
        thread {
            try {
                val result = when(p) {
                    0 -> gemini(key,model,prompt)
                    1 -> openRouter(key,model,prompt)
                    else -> offline(subject,lyricLanguage.selectedItemPosition)
                }
                runOnUiThread { lyrics.setText(result); saveLyrics(); setBusy(false,"ترانه آماده شد؛ می‌توانی ویرایش کنی یا آهنگ بسازی.") }
            } catch(e:Exception) { runOnUiThread { setBusy(false,"خطا: ${e.message}") } }
        }
    }

    private fun musicPage() {
        reset("استودیوی ساخت آهنگ", "ساخت قطعه کامل با خواننده • Mureka v9 • خروجی MP3/WAV/FLAC")
        trackTitle = edit("نام پروژه",1); trackTitle.setText(prefs.getString("track_title","آهنگ جدید"))
        body.addView(label("نام پروژه")); body.addView(trackTitle)
        lyrics = edit("متن ترانه برای خوانندگی (حداکثر ۵۰۰۰ نویسه)",10); lyrics.setText(prefs.getString("lyrics",""))
        body.addView(label("متن ترانه")); body.addView(lyrics)
        val templates = listOf(
            "پاپ مدرن ایرانی • Modern Iranian Pop",
            "پاپ احساسی و عاشقانه • Emotional Pop",
            "پاپ الکترونیک و دنس • Electro Dance Pop",
            "بندری و جنوبی • Southern Bandari",
            "رپ و هیپ‌هاپ • Rap / Hip-Hop",
            "سنتی ایرانی • Persian Traditional",
            "عربی خلیجی • Gulf Arabic",
            "راک • Rock",
            "موسیقی سینمایی • Cinematic"
        )
        styleTemplate = spinner(templates,0)
        body.addView(label("انتخاب قالب و سبک موسیقی")); body.addView(styleTemplate)
        musicMood = spinner(listOf("احساسی و غمگین","شاد و پرانرژی","عاشقانه و لطیف","حماسی و قدرتمند","آرام و مینیمال","تاریک و دراماتیک"),0)
        body.addView(label("حال‌وهوای قطعه")); body.addView(musicMood)
        val bpmLabel = label("سرعت آهنگ: 112 BPM",orange)
        body.addView(bpmLabel)
        val bpm = SeekBar(this).apply { max=120; progress=52 }
        bpm.setOnSeekBarChangeListener(object: SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar:SeekBar?, progress:Int, fromUser:Boolean) {
                selectedBpm=60+progress
                bpmLabel.text="سرعت آهنگ: $selectedBpm BPM"
            }
            override fun onStartTrackingTouch(seekBar:SeekBar?) {}
            override fun onStopTrackingTouch(seekBar:SeekBar?) {}
        })
        body.addView(bpm)
        instruments = edit("سازبندی دلخواه: پیانو، ویولن، گیتار، درام الکترونیک…",2)
        instruments.setText("پیانو، ویولن، بیس گرم، درام الکترونیک عمیق")
        body.addView(label("سازبندی و تنظیم")); body.addView(instruments)
        musicStyle = edit("توضیحات تکمیلی سبک و صدادهی",2)
        musicStyle.setText(prefs.getString("music_style","صدای خواننده گرم و واضح، میکس استریو حرفه‌ای، ترجیع‌بند قدرتمند"))
        body.addView(label("توضیحات تکمیلی تنظیم")); body.addView(musicStyle)
        vocalGender = spinner(listOf("صدای مرد","صدای زن"),prefs.getInt("gender",0))
        body.addView(label("جنس صدای خواننده")); body.addView(vocalGender)
        outputFormat = spinner(listOf("MP3","WAV","FLAC"),prefs.getInt("format",0))
        body.addView(label("فرمت خروجی")); body.addView(outputFormat)
        musicKey = edit("کلید API سرویس fal.ai (FAL_KEY)",1).apply { inputType = 129 }
        musicKey.setText(prefs.getString("fal_key",""))
        body.addView(label("کلید API ساخت موسیقی")); body.addView(musicKey)
        body.addView(label("Mureka v9 متن ترانه را با خواننده و موسیقی کامل اجرا می‌کند. هزینه تولید از اعتبار fal.ai کسر می‌شود.",muted))
        body.addView(button("♫ ساخت آهنگ کامل",orange) { generateMusic() })
        trackLabel = label("هنوز آهنگی تولید نشده است.",muted); body.addView(trackLabel)
        body.addView(button("▶ پخش / توقف",panel2) { playback() })
        body.addView(button("ذخیره فایل در پوشه Music گوشی",panel2) { exportAudio() })
        body.addView(button("ذخیره تنظیمات پروژه",panel2) { saveMusic(); toast("تنظیمات ذخیره شد") })
    }

    private fun generateMusic() {
        val text = lyrics.text.toString().trim()
        val key = musicKey.text.toString().trim()
        if (text.isBlank()) { toast("متن ترانه را وارد کن"); return }
        if (text.length > 5000) { toast("حداکثر طول ترانه ۵۰۰۰ نویسه است"); return }
        if (key.isBlank()) { toast("کلید fal.ai لازم است"); return }
        saveLyrics(); saveMusic()
        val title = trackTitle.text.toString().ifBlank { "SAE_MUSIC" }
        val style = ("${styleTemplate.selectedItem}; حال‌وهوا: ${musicMood.selectedItem}; سرعت: ${selectedBpm} BPM; سازبندی: ${instruments.text}; " + musicStyle.text.toString()).trim().take(1024)
        val gender = if (vocalGender.selectedItemPosition == 0) "male" else "female"
        val format = listOf("mp3","wav","flac")[outputFormat.selectedItemPosition]
        setBusy(true,"درخواست ساخت آهنگ ارسال شد…")
        thread {
            try {
                val endpoint = "mureka/v9/generate/song"
                val payload = JSONObject().put("lyrics",text).put("prompt",style).put("gender",gender)
                    .put("num_outputs",1).put("output_format",format).put("enable_safety_checker",true)
                val queued = jsonRequest(URL("https://queue.fal.run/$endpoint"),"POST",key,payload.toString())
                val statusUrl = queued.optString("status_url")
                val responseUrl = queued.optString("response_url")
                if (queued.optString("request_id").isBlank() || statusUrl.isBlank() || responseUrl.isBlank()) throw Exception("پاسخ صف سرویس ناقص است")
                var completed = false
                for (i in 1..90) {
                    Thread.sleep(5000)
                    val state = jsonRequest(URL(statusUrl),"GET",key,null)
                    val statusText = state.optString("status")
                    runOnUiThread { status.text = "در حال ساخت آهنگ… وضعیت $statusText • ${i*5} ثانیه" }
                    if (statusText == "COMPLETED") { completed = true; break }
                    if (statusText == "FAILED") throw Exception(state.optString("error","ساخت آهنگ ناموفق بود"))
                }
                if (!completed) throw Exception("زمان انتظار تمام شد؛ دوباره تلاش کن")
                val result = jsonRequest(URL(responseUrl),"GET",key,null)
                val audioUrl = result.optJSONObject("audio")?.optString("url").orEmpty()
                if (audioUrl.isBlank()) throw Exception("لینک فایل صوتی دریافت نشد")
                val file = downloadAudio(audioUrl,title,format)
                runOnUiThread {
                    currentFile = file
                    trackLabel.text = "آهنگ آماده شد: ${file.name}\nحجم: ${file.length()/1024} KB"
                    saveTrack(file,title,result.optString("song_id"))
                    setBusy(false,"ساخت آهنگ موفق بود؛ فایل در کتابخانه داخلی ذخیره شد.")
                }
            } catch(e:Exception) { runOnUiThread { setBusy(false,"خطا در ساخت آهنگ: ${e.message}") } }
        }
    }

    private fun library() {
        reset("کتابخانه پروژه‌ها","فایل‌های صوتی ذخیره‌شده روی گوشی")
        val list = try { JSONArray(prefs.getString("tracks","[]")) } catch(_:Exception) { JSONArray() }
        if (list.length()==0) body.addView(label("هنوز آهنگی ساخته نشده است.",muted))
        for (i in list.length()-1 downTo 0) {
            val item = list.optJSONObject(i) ?: continue
            card(item.optString("title","SAE MUSIC"),item.optString("created","")+" • "+item.optString("size",""))
            body.addView(button("پخش این آهنگ",panel2) {
                val f = File(item.optString("path"))
                if (f.exists()) { currentFile=f; playFile(f) } else toast("فایل پیدا نشد")
            })
        }
        body.addView(button("ساخت آهنگ جدید",orange) { musicPage() })
    }

    private fun settings() {
        reset("راهنما و تنظیمات","اطلاعات سرویس‌ها و امنیت")
        card("ترانه‌سرایی","Gemini و OpenRouter برای تولید و بازنویسی متن ترانه استفاده می‌شوند.")
        card("ساخت آهنگ","Mureka v9 روی fal.ai متن ترانه را به آهنگ کامل با خواننده تبدیل می‌کند.")
        card("هزینه","تولید موسیقی آنلاین نیازمند اعتبار fal.ai است؛ قیمت جاری را در حساب ارائه‌دهنده بررسی کن.")
        card("امنیت","کلیدها فقط در فضای خصوصی برنامه ذخیره می‌شوند. برای انتشار عمومی باید کلیدها پشت سرور واسط امن قرار بگیرند.")
        body.addView(button("پاک کردن کلیدهای API از گوشی",panel2) {
            prefs.edit().remove("lyric_key").remove("fal_key").apply(); toast("کلیدها پاک شدند")
        })
    }

    private fun lyricPrompt(subject:String, language:Int, style:String):String {
        val lang = when(language) { 1 -> "Write in natural idiomatic English."; 2 -> "Write a natural bilingual Persian-English song with purposeful musical code-switching."; else -> "تمام ترانه را به فارسی معیار و طبیعی بنویس." }
        return """You are a senior songwriter, topliner and lyric editor in a professional Iranian music studio.
Create a complete original song about: $subject
Language: $lang
Style: $style
Requirements: memorable title and emotional hook; [Intro], [Verse 1], [Pre-Chorus], [Chorus], [Verse 2], [Pre-Chorus], [Chorus], [Bridge], [Final Chorus], [Outro]. Natural prosody and singable balanced lines, coherent emotional story, strong repeatable chorus, no clichés, filler or forced rhymes. Do not imitate any named artist or existing song. End with a compact [Production Brief] containing BPM, key suggestion, groove, vocal character and arrangement. Output only the finished song.""".trimIndent()
    }

    private fun gemini(key:String,model:String,prompt:String):String {
        val url=URL("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$key")
        val body=JSONObject().put("contents",JSONArray().put(JSONObject().put("parts",JSONArray().put(JSONObject().put("text",prompt)))))
            .put("generationConfig",JSONObject().put("temperature",0.85).put("maxOutputTokens",6000))
        val json=jsonRequest(url,"POST",null,body.toString())
        val parts=json.optJSONArray("candidates")?.optJSONObject(0)?.optJSONObject("content")?.optJSONArray("parts")
            ?: throw Exception(json.optJSONObject("error")?.optString("message") ?: "پاسخ Gemini خالی است")
        return buildString { for(i in 0 until parts.length()) append(parts.optJSONObject(i)?.optString("text").orEmpty()) }.trim().ifBlank { throw Exception("پاسخ خالی بود") }
    }

    private fun openRouter(key:String,model:String,prompt:String):String {
        val body=JSONObject().put("model",model).put("temperature",0.85).put("max_tokens",6000)
            .put("messages",JSONArray().put(JSONObject().put("role","system").put("content","You are a world-class professional songwriter."))
                .put(JSONObject().put("role","user").put("content",prompt)))
        val json=jsonRequest(URL("https://openrouter.ai/api/v1/chat/completions"),"POST",key,body.toString())
        return json.optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("message")?.optString("content")?.trim()
            ?.takeIf { it.isNotBlank() } ?: throw Exception(json.optJSONObject("error")?.optString("message") ?: "پاسخ OpenRouter خالی است")
    }

    private fun jsonRequest(url:URL,method:String,bearer:String?,body:String?):JSONObject {
        val c=(url.openConnection() as HttpURLConnection).apply {
            requestMethod=method; connectTimeout=30000; readTimeout=90000
            setRequestProperty("Accept","application/json")
            if(bearer!=null) setRequestProperty("Authorization","Key $bearer")
            if(body!=null) { doOutput=true; setRequestProperty("Content-Type","application/json; charset=utf-8") }
        }
        try {
            if(body!=null) c.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code=c.responseCode
            val stream=if(code in 200..299) c.inputStream else c.errorStream
            val raw=stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if(code !in 200..299) throw Exception("HTTP $code: ${raw.take(300)}")
            return JSONObject(raw)
        } finally { c.disconnect() }
    }

    private fun downloadAudio(url:String,title:String,format:String):File {
        val safe=title.replace(Regex("[^A-Za-z0-9_\\-آ-ی]"),"_").take(40).ifBlank { "SAE_MUSIC" }
        val dir=File(filesDir,"tracks").apply { mkdirs() }
        val file=File(dir,"${safe}_${System.currentTimeMillis()}.$format")
        URL(url).openConnection().apply { connectTimeout=30000; readTimeout=120000 }.getInputStream().use { input ->
            FileOutputStream(file).use { output -> input.copyTo(output) }
        }
        return file
    }

    private fun playback() {
        val f=currentFile
        if(f==null || !f.exists()) { toast("ابتدا آهنگ بساز یا از کتابخانه انتخاب کن"); return }
        if(player?.isPlaying==true) { player?.pause(); status.text="پخش متوقف شد" } else playFile(f)
    }

    private fun playFile(file:File) {
        try {
            player?.release()
            player=MediaPlayer().apply {
                setDataSource(file.absolutePath)
                setOnPreparedListener { it.start(); status.text="در حال پخش: ${file.name}" }
                setOnCompletionListener { status.text="پخش تمام شد" }
                setOnErrorListener { _,_,_ -> status.text="خطا در پخش فایل"; true }
                prepareAsync()
            }
        } catch(e:Exception) { status.text="خطا در پخش: ${e.message}" }
    }

    private fun exportAudio() {
        val f=currentFile
        if(f==null || !f.exists()) { toast("فایلی برای خروجی گرفتن وجود ندارد"); return }
        try {
            val values=ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME,f.name)
                put(MediaStore.MediaColumns.MIME_TYPE,when(f.extension) { "wav"->"audio/wav"; "flac"->"audio/flac"; else->"audio/mpeg" })
                if(android.os.Build.VERSION.SDK_INT>=29) put(MediaStore.MediaColumns.RELATIVE_PATH,"Music/SAE MUSIC")
            }
            val uri=contentResolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,values) ?: throw Exception("ساخت فایل ناموفق بود")
            contentResolver.openOutputStream(uri)?.use { out -> f.inputStream().use { it.copyTo(out) } }
            toast("آهنگ در پوشه Music/SAE MUSIC ذخیره شد")
        } catch(e:Exception) { toast("خطا: ${e.message}") }
    }

    private fun saveLyrics() {
        prefs.edit().putString("lyrics",lyrics.text.toString()).putString("idea",idea.text.toString())
            .putString("lyric_style",lyricStyle.text.toString()).putString("lyric_model",lyricModel.text.toString())
            .putString("lyric_key",lyricKey.text.toString()).putInt("provider",lyricProvider.selectedItemPosition)
            .putInt("language",lyricLanguage.selectedItemPosition).apply()
    }
    private fun saveMusic() {
        prefs.edit().putString("track_title",trackTitle.text.toString()).putString("music_style",musicStyle.text.toString())
            .putString("fal_key",musicKey.text.toString()).putInt("gender",vocalGender.selectedItemPosition)
            .putInt("format",outputFormat.selectedItemPosition).apply()
    }
    private fun saveTrack(file:File,title:String,id:String) {
        val arr=try { JSONArray(prefs.getString("tracks","[]")) } catch(_:Exception) { JSONArray() }
        arr.put(JSONObject().put("title",title).put("path",file.absolutePath).put("song_id",id)
            .put("created",java.text.SimpleDateFormat("yyyy-MM-dd HH:mm",java.util.Locale.US).format(java.util.Date()))
            .put("size","${file.length()/1024} KB"))
        prefs.edit().putString("tracks",arr.toString()).apply()
    }

    private fun offline(subject:String,lang:Int):String = if(lang==1) """TITLE: $subject
[Verse 1]
The quiet night is calling out your name
I trace the memories like a fading flame
[Pre-Chorus]
Every road still leads me back to you
[Chorus]
$subject, you're the echo in my heart
Even miles apart, we're never worlds apart
[Verse 2]
I keep a little hope beneath the rain
A melody that carries through the pain
[Bridge]
If tomorrow gives us one more chance
I'll meet you in the middle of this dance
[Final Chorus]
$subject, you're the echo in my heart""" else """عنوان: $subject
[بند اول]
شب از راه رسید و سکوت خانه سنگین است
هنوز رد خاطرات تو در این خانه شیرین است
به هر سو رو کنم تصویر تو پیداست
دلم در جست‌وجوی لحظه‌ای با تو همین‌جاست
[پیش‌ترجیع]
هرچه از این فاصله گفتم دلم باور نکرد
هیچ‌کس جای تو را در قلب من پر نکرد
[ترجیع‌بند]
$subject، ای صدای مانده در جانم
ای چراغ روشن شب‌های بارانم
تا نفس در سینه دارم قصه‌ات با من می‌ماند
عشق اگر دور است، قلبم باز به یادت می‌خواند
[بند دوم]
از کنار پنجره آرام خاطراتت می‌گذرند
ثانیه‌ها بی‌تو انگار از نفس افتاده‌اند
[پل]
اگر یک بار دیگر فرصت دیدار باشد
تمام بغض این سال‌ها آماده گفتار باشد
[ترجیع‌بند پایانی]
$subject، هنوز در قلب من جاریست"""

    private fun setBusy(value:Boolean,message:String) { busy=value; status.text=message }
    private fun card(title:String,description:String) {
        val box=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(15,13,15,13); setBackgroundColor(panel) }
        box.addView(TextView(this).apply { text=title; textSize=16f; setTextColor(orange); typeface=Typeface.DEFAULT_BOLD })
        box.addView(label(description,white))
        body.addView(box,LinearLayout.LayoutParams(-1,-2).apply { bottomMargin=dp(9) })
    }
    private fun label(text:String,color:Int=white)=TextView(this).apply { this.text=text; textSize=13f; setTextColor(color); setPadding(2,7,2,7) }
    private fun edit(hintText:String,lines:Int)=EditText(this).apply {
        hint=hintText; setTextColor(white); setHintTextColor(muted); setBackgroundColor(panel2); setPadding(13,11,13,11)
        minLines=lines; gravity=if(lines>1) Gravity.TOP else Gravity.CENTER_VERTICAL
        inputType=if(lines>1) android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE or android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES else android.text.InputType.TYPE_CLASS_TEXT
        layoutParams=LinearLayout.LayoutParams(-1,if(lines>1) dp((lines*26).coerceAtLeast(70)) else dp(48)).apply { bottomMargin=dp(8) }
    }
    private fun spinner(items:List<String>,selected:Int)=Spinner(this).apply {
        adapter=ArrayAdapter(this@MainActivity,android.R.layout.simple_spinner_dropdown_item,items)
        setSelection(selected.coerceIn(items.indices)); setBackgroundColor(panel2)
        layoutParams=LinearLayout.LayoutParams(-1,dp(48)).apply { bottomMargin=dp(8) }
    }
    private fun button(text:String,color:Int,action:()->Unit)=Button(this).apply {
        this.text=text; isAllCaps=false; textSize=13f; setTextColor(if(color==orange) Color.BLACK else white); setBackgroundColor(color)
        layoutParams=LinearLayout.LayoutParams(-1,dp(48)).apply { bottomMargin=dp(8) }
        setOnClickListener { if(!busy) action() }
    }
    private fun dp(value:Int)=(value*resources.displayMetrics.density).toInt()
    private fun toast(text:String)=Toast.makeText(this,text,Toast.LENGTH_LONG).show()
    override fun onDestroy() { player?.release(); player=null; super.onDestroy() }
}
