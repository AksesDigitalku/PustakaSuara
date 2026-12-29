package com.aksesdigitalku.pustaka

import android.content.Context
import android.content.Intent
import android.media.*
import android.os.*
import android.speech.tts.*
import org.json.JSONArray
import java.util.Locale

object Player {
    lateinit var app: Context
    private var tts: TextToSpeech? = null
    private var ready = false
    private var book = listOf<List<String>>()
    @Volatile var c = 0
    @Volatile var i = 0
    @Volatile var playing = false
    private var lang = "id"
    private var voice = ""
    private var rate = 1f
    private var token = 0
    var onChange: () -> Unit = {}
    val main = Handler(Looper.getMainLooper())
    private val attrs = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()
    private val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
        .setAudioAttributes(attrs).setWillPauseWhenDucked(true)
        .setOnAudioFocusChangeListener({ if (it < 0) pause() }, main).build()

    fun init(context: Context) {
        if (tts != null) return
        app = context.applicationContext
        tts = TextToSpeech(app) { status ->
            ready = status == TextToSpeech.SUCCESS
            tts?.setAudioAttributes(attrs)
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String) {}
                override fun onDone(id: String) { main.post { if (id == "$token") advance() } }
                @Deprecated("Deprecated in Java")
                override fun onError(id: String) { main.post { if (id == "$token") pause() } }
            })
        }
    }

    fun voices(l: String): String {
        val list = if (ready) tts?.voices.orEmpty().filter {
            val code = it.locale.language
            if (l == "id") code == "id" || code == "in" else code == "en"
        }.sortedWith(compareBy({ it.isNetworkConnectionRequired }, { -it.quality })).map { it.name } else emptyList()
        return JSONArray(list).toString()
    }

    fun setBook(json: String) {
        val a = JSONArray(json)
        book = List(a.length()) { x -> a.getJSONArray(x).let { s -> List(s.length()) { s.getString(it) } } }
    }

    fun play(chapter: Int, index: Int, l: String, v: String, r: Float) {
        c = chapter; i = index; lang = l; voice = v; rate = r
        resume()
    }

    fun resume() {
        if (book.isEmpty()) return
        app.getSystemService(AudioManager::class.java).requestAudioFocus(focus)
        playing = true
        app.startForegroundService(Intent(app, PlayerService::class.java))
        speak()
    }

    fun pause() {
        playing = false; token++
        tts?.stop(); onChange()
    }

    fun step(d: Int) {
        i = (i + d).coerceIn(0, maxOf((book.getOrNull(c)?.size ?: 1) - 1, 0))
        if (playing) speak() else onChange()
    }

    private fun advance() {
        if (i < book[c].size - 1) i++
        else if (c < book.size - 1) { c++; i = 0 }
        else return pause()
        speak()
    }

    private fun speak() {
        val text = book.getOrNull(c)?.getOrNull(i) ?: return advance()
        val t = tts ?: return
        t.language = Locale.forLanguageTag(if (lang == "id") "id-ID" else "en-US")
        t.voices?.firstOrNull { it.name == voice }?.let { t.voice = it }
        t.setSpeechRate(rate)
        t.speak(text, TextToSpeech.QUEUE_FLUSH, null, "${++token}")
        onChange()
    }
}
