package com.omnivoice.app.tts

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.Locale
import kotlin.coroutines.resume

class SystemTTSEngine : TtsEngine(TtsEngineType.SYSTEM_TTS) {
    
    private var tts: TextToSpeech? = null
    private var currentSpeed: Float = 1.0f
    private var currentPitch: Float = 1.0f

    override val supportsMultiLanguage: Boolean = true

    override suspend fun initialize(context: Context): Boolean {
        updateState(TtsEngineState.Loading)
        
        return suspendCancellableCoroutine { continuation ->
            tts = TextToSpeech(context) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    tts?.language = Locale.getDefault()
                    setupProgressListener()
                    isInitialized = true
                    updateState(TtsEngineState.Ready)
                    continuation.resume(true)
                } else {
                    updateState(TtsEngineState.Error("系统 TTS 初始化失败"))
                    continuation.resume(false)
                }
            }
        }
    }

    private fun setupProgressListener() {
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                updateState(TtsEngineState.Playing)
            }

            override fun onDone(utteranceId: String?) {
                updateState(TtsEngineState.Ready)
            }

            override fun onError(utteranceId: String?) {
                updateState(TtsEngineState.Error("播放出错"))
            }
        })
    }

    override suspend fun synthesize(text: String) {
        if (!isInitialized) {
            updateState(TtsEngineState.Error("引擎未初始化"))
            return
        }

        updateState(TtsEngineState.Synthesizing())
        
        tts?.setSpeechRate(currentSpeed)
        tts?.setPitch(currentPitch)
        
        val params = HashMap<String, String>()
        params[TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID] = "text_${System.currentTimeMillis()}"
        
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, params)
    }

    override fun stop() {
        tts?.stop()
        updateState(TtsEngineState.Ready)
    }

    override fun release() {
        tts?.shutdown()
        tts = null
        isInitialized = false
        updateState(TtsEngineState.Idle)
    }

    override fun getAvailableVoices(): List<String> {
        val voices = tts?.voices ?: return emptyList()
        return voices.map { it.name }.sorted()
    }

    override fun setVoice(voiceName: String) {
        val voices = tts?.voices ?: return
        val voice = voices.find { it.name == voiceName }
        voice?.let {
            tts?.voice = it
        }
    }

    override fun setSpeed(speed: Float) {
        currentSpeed = speed.coerceIn(0.25f, 4.0f)
    }

    override fun setPitch(pitch: Float) {
        currentPitch = pitch.coerceIn(0.25f, 4.0f)
    }
}
