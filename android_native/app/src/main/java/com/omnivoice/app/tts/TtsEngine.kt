package com.omnivoice.app.tts

import android.content.Context
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

// 语言信息（代码 + 显示名）
data class TtsLanguage(val code: String, val displayName: String)

// 说话人/音色信息（ID + 名称 + 所属语言）
data class TtsSpeaker(val id: Int, val name: String, val languageCode: String)

// TTS 引擎的状态
sealed class TtsEngineState {
    object Idle : TtsEngineState()
    object Loading : TtsEngineState()
    object Ready : TtsEngineState()
    data class Synthesizing(val progress: Float = 0f, val message: String = "合成中...") : TtsEngineState()
    object Playing : TtsEngineState()
    data class Error(val message: String) : TtsEngineState()
}

// 引擎类型
enum class TtsEngineType(val displayName: String, val description: String) {
    SYSTEM_TTS("系统 TTS", "使用 Android 自带的 Text-to-Speech 引擎（稳定，依赖系统语音包）"),
    SHARPA_KOKORO("Sherpa Kokoro", "高质量中文/英文 TTS，k2-fsa 官方 ONNX 模型（推荐）")
}

// 引擎基类
abstract class TtsEngine(val type: TtsEngineType) {
    private val _state = MutableStateFlow<TtsEngineState>(TtsEngineState.Idle)
    val state: Flow<TtsEngineState> = _state

    protected var isInitialized = false

    /** 最近一次错误的详细信息（同步读取） */
    val lastErrorMessage: String?
        get() {
            val s = _state.value
            return if (s is TtsEngineState.Error) s.message else null
    }

    // 当前语言代码（如 "zh", "en"）
    open val currentLanguage: String = "zh"

    // 当前说话人 ID（引擎相关，系统 TTS 忽略）
    open val currentSpeakerId: Int = 0

    // 是否支持多语言切换
    open val supportsLanguageSwitching: Boolean = false

    // 是否支持多音色/说话人选择
    open val supportsSpeakerSelection: Boolean = false

    // 初始化引擎
    abstract suspend fun initialize(context: Context): Boolean

    // 合成并播放文本
    abstract suspend fun synthesize(text: String)

    // 使用声音克隆合成（需要参考音频编码）
    open suspend fun synthesizeWithVoiceClone(text: String, voiceProfile: com.omnivoice.app.data.VoiceProfile) {
        synthesize(text)
    }

    // 停止播放
    abstract fun stop()

    // 释放资源
    abstract fun release()

    // 是否支持多语言
    open val supportsMultiLanguage: Boolean = false

    // 获取可用的声音列表
    open fun getAvailableVoices(): List<String> = emptyList()

    // 设置当前声音
    open fun setVoice(voiceName: String) {}

    // 设置语速 (0.5-2.0)
    open fun setSpeed(speed: Float) {}

    // 设置音调 (0.5-2.0)
    open fun setPitch(pitch: Float) {}

    // 设置语言（如 "zh", "en"）
    open fun setLanguage(lang: String) {}

    // 设置说话人 ID
    open fun setSpeaker(speakerId: Int) {}

    // 获取支持的语言列表
    open fun getSupportedLanguages(): List<TtsLanguage> = emptyList()

    // 获取可用的说话人列表
    open fun getAvailableSpeakers(): List<TtsSpeaker> = emptyList()

    protected fun updateState(newState: TtsEngineState) {
        _state.value = newState
    }
}
