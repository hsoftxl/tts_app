package com.omnivoice.app.data

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.omnivoice.app.R

data class HistoryItem(
    val id: Long = System.currentTimeMillis(),
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val durationMs: Long = 0,
    val type: HistoryType = HistoryType.NORMAL
) {
    val formattedTime: String
        get() {
            val s = (durationMs / 1000).toInt()
            return if (s >= 60) {
                "${s / 60}:${(s % 60).toString().padStart(2, '0')}"
            } else {
                "${s}s"
            }
        }
}

enum class HistoryType {
    NORMAL,
    AUDIOBOOK,
    SSML
}

data class VoiceConfig(
    val speed: Float = 1.0f,
    val pitch: Float = 1.0f,
    val volume: Float = 1.0f,
    val voiceType: String = "default"
)

data class Template(
    val id: String,
    val name: String,
    @DrawableRes val icon: Int,
    val content: String,
    val category: TemplateCategory = TemplateCategory.GENERAL
)

enum class TemplateCategory(@StringRes val displayName: Int) {
    GENERAL(R.string.category_general),
    GREETING(R.string.category_greeting),
    ANNOUNCEMENT(R.string.category_announcement),
    CUSTOM(R.string.category_custom)
}

data class AudiobookChapter(
    val id: Long,
    val title: String,
    val content: String,
    val startTimeMs: Long = 0,
    val durationMs: Long = 0
)

data class Audiobook(
    val id: Long,
    val title: String,
    val author: String,
    val chapters: List<AudiobookChapter>,
    val coverUrl: String? = null,
    val currentChapter: Int = 0,
    val currentPositionMs: Long = 0,
    val isCompleted: Boolean = false
)

data class ScheduledTask(
    val id: Long,
    val name: String,
    val text: String,
    val triggerTime: Long,
    val isRepeat: Boolean = false,
    val repeatDays: List<Int> = emptyList(),
    val isEnabled: Boolean = true
)

data class VoiceProfile(
    val name: String,
    val refText: String,
    val refRms: Float,
    val audioCodes: IntArray,
    val numFrames: Int
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as VoiceProfile
        return name == other.name &&
            refText == other.refText &&
            refRms == other.refRms &&
            audioCodes.contentEquals(other.audioCodes) &&
            numFrames == other.numFrames
    }

    override fun hashCode(): Int {
        var result = name.hashCode()
        result = 31 * result + refText.hashCode()
        result = 31 * result + refRms.hashCode()
        result = 31 * result + audioCodes.contentHashCode()
        result = 31 * result + numFrames
        return result
    }
}

sealed class TTSError(message: String) : Exception(message) {
    object ModelNotFound : TTSError("Model file not found")
    object InitializationFailed : TTSError("Failed to initialize TTS engine")
    object SynthesisFailed : TTSError("Speech synthesis failed")
    data class UnknownError(val error: String) : TTSError(error)
}
