package com.example.partner

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

class PartnerService : Service(), RecognitionListener, TextToSpeech.OnInitListener {
    private val main = Handler(Looper.getMainLooper())
    private var rec: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    @Volatile private var busy = false
    @Volatile private var alive = true

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        val nm = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(NotificationChannel("partner", "Partner", NotificationManager.IMPORTANCE_LOW))
        }
        val n = Notification.Builder(this, "partner")
            .setContentTitle("Partner sun raha hai")
            .setContentText("\"Partner ...\" bolke command do")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .build()
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
        } else {
            startForeground(1, n)
        }
        tts = TextToSpeech(this, this)
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) {}
            override fun onError(id: String?) { resume() }
            override fun onDone(id: String?) { resume() }
        })
        main.post {
            rec = SpeechRecognizer.createSpeechRecognizer(this)
            rec?.setRecognitionListener(this)
            listen()
        }
    }

    override fun onInit(status: Int) {
        tts?.language = Locale("hi", "IN")
    }

    private fun resume() {
        busy = false
        main.postDelayed({ listen() }, 500)
    }

    private fun listen() {
        if (!alive || busy) return
        val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
        }
        try { rec?.startListening(i) } catch (e: Exception) { main.postDelayed({ listen() }, 1500) }
    }

    override fun onResults(results: Bundle?) {
        val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull() ?: ""
        val low = text.lowercase()
        if (low.contains("partner") || text.contains("पार्टनर")) {
            busy = true
            Thread {
                val reply = try { Brain.run(this, text) } catch (e: Exception) { "Error: ${e.message}" }
                speak(reply)
            }.start()
        } else {
            main.postDelayed({ listen() }, 300)
        }
    }

    private fun speak(t: String) {
        tts?.speak(if (t.isBlank()) "Ho gaya" else t, TextToSpeech.QUEUE_FLUSH, null, "u1")
    }

    override fun onError(error: Int) {
        if (!busy) main.postDelayed({ listen() }, 1000)
    }

    override fun onReadyForSpeech(p: Bundle?) {}
    override fun onBeginningOfSpeech() {}
    override fun onRmsChanged(rmsdB: Float) {}
    override fun onBufferReceived(buffer: ByteArray?) {}
    override fun onEndOfSpeech() {}
    override fun onPartialResults(partialResults: Bundle?) {}
    override fun onEvent(eventType: Int, params: Bundle?) {}

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int) = START_STICKY

    override fun onDestroy() {
        alive = false
        rec?.destroy()
        tts?.shutdown()
        super.onDestroy()
    }
}
