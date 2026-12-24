package dev.littlegrove

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import dev.littlegrove.learn.Language

/** One utterance at a time, owned by Voice's queue. Ignore late callbacks after a stop. */
internal class OfflineGuide(context: Context, private val language: Language) {
    private val main = Handler(Looper.getMainLooper())
    private var serial = 0L
    private var loading = true
    private var ready = false
    private var pending: (() -> Unit)? = null
    private var started: (() -> Unit)? = null
    private var finished: ((Boolean) -> Unit)? = null
    private val timeout = Runnable {
        loading = false
        finish(false)
    }
    private val engine = TextToSpeech(context) { status ->
        main.post { initialize(status) }
    }

    private fun initialize(status: Int) {
        if (!loading) return
        loading = false
        if (status == TextToSpeech.SUCCESS) {
            val voice = engine.voices.orEmpty().filter {
                !it.isNetworkConnectionRequired && TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED !in it.features.orEmpty() &&
                    Language.from(it.locale.language) == language
            }.maxByOrNull { it.quality }
            if (voice != null && engine.setVoice(voice) == TextToSpeech.SUCCESS) {
                engine.setSpeechRate(.9f)
                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(id: String) = dispatch(id) { started?.invoke() }
                    override fun onDone(id: String) = dispatch(id) { finish(true) }
                    @Deprecated("Required by UtteranceProgressListener")
                    override fun onError(id: String) = dispatch(id) { finish(false) }
                })
                ready = true
            }
        }
        val play = pending
        pending = null
        play?.invoke()
    }

    private fun dispatch(id: String, action: () -> Unit) {
        main.post { if (id == serial.toString()) action() }
    }

    fun speak(text: String, onStart: () -> Unit, onFinish: (Boolean) -> Unit) {
        if (loading) {
            pending = { speak(text, onStart, onFinish) }
            finished = onFinish
            main.postDelayed(timeout, 2000)
            return
        }
        main.removeCallbacks(timeout)
        started = onStart
        finished = onFinish
        if (!ready || engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, serial.toString()) != TextToSpeech.SUCCESS) {
            finish(false)
        } else {
            // A disconnected engine may never deliver onDone or onError.
            main.postDelayed(timeout, 15000)
        }
    }

    private fun finish(success: Boolean) {
        val callback = finished
        if (success) finished = null
        stop()
        callback?.invoke(success)
    }

    fun stop() {
        serial++
        main.removeCallbacks(timeout)
        pending = null
        started = null
        if (ready && finished != null) engine.stop()
        finished = null
    }

    fun close() {
        stop()
        loading = false
        engine.shutdown()
    }
}
