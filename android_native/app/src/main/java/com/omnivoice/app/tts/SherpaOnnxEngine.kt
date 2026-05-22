package com.omnivoice.app.tts

import android.content.Context
import android.content.res.AssetManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import com.k2fsa.sherpa.onnx.GeneratedAudio
import com.k2fsa.sherpa.onnx.GenerationConfig
import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.OfflineTtsConfig
import com.k2fsa.sherpa.onnx.OfflineTtsKokoroModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsMatchaModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsModelConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.atomic.AtomicBoolean

/**
 * sherpa-onnx TTS 引擎
 *
 * 使用 Kokoro / Matcha 等高质量 ONNX TTS 模型，支持中文和英文。
 *
 * 模型文件查找顺序：
 *   1. filesDir/sherpa-onnx/kokoro/ (用户下载，优先)
 *   2. assets/sherpa-onnx/kokoro/   (APK 内置)
 *
 * 可用模型：
 *   - Kokoro 多语言 (model.int8.onnx, ~114MB, 中文+英文，8 个中文说话人)
 */
class SherpaOnnxEngine : TtsEngine(TtsEngineType.SHARPA_KOKORO) {

    companion object {
        private const val TAG = "SherpaOnnx"

        // assets 下的模型路径
        private const val KOKORO_ASSET_DIR = "sherpa-onnx/kokoro"
        private const val MATCHA_ASSET_DIR = "sherpa-onnx/matcha-zh"

        // filesDir 下的模型路径（用户下载的优先于此）
        private const val KOKORO_FILES_DIR = "sherpa-onnx/kokoro"
        private const val MATCHA_FILES_DIR = "sherpa-onnx/matcha-zh"

        // Kokoro 支持的语言
        val SUPPORTED_LANGUAGES = listOf(
            TtsLanguage("zh", "中文"),
            TtsLanguage("en", "English"),
            TtsLanguage("ja", "日本語"),
            TtsLanguage("es", "Español"),
            TtsLanguage("fr", "Français"),
        )

        // Kokoro v1.1 中文说话人（sid 3~102，这里列出常用）
        val CHINESE_SPEAKERS = listOf(
            TtsSpeaker(3,  "zf_001", "zh"),
            TtsSpeaker(4,  "zf_002", "zh"),
            TtsSpeaker(5,  "zf_003", "zh"),
            TtsSpeaker(6,  "zf_004", "zh"),
            TtsSpeaker(7,  "zf_005", "zh"),
            TtsSpeaker(20, "zf_020", "zh"),
            TtsSpeaker(30, "zf_030", "zh"),
            TtsSpeaker(45, "zf_xiaobei", "zh"),
            TtsSpeaker(46, "zf_xiaoni", "zh"),
            TtsSpeaker(47, "zf_xiaoxiao", "zh"),
            TtsSpeaker(48, "zf_xiaoyi", "zh"),
            TtsSpeaker(49, "zm_yunjian", "zh"),
            TtsSpeaker(50, "zm_yunxi", "zh"),
            TtsSpeaker(51, "zm_yunxia", "zh"),
            TtsSpeaker(52, "zm_yunyang", "zh"),
            TtsSpeaker(58, "zm_009", "zh"),
            TtsSpeaker(70, "zm_050", "zh"),
            TtsSpeaker(85, "zm_080", "zh"),
            TtsSpeaker(100,"zm_100", "zh"),
        )

        // Kokoro v1.1 英文说话人（sid 0~2）
        val ENGLISH_SPEAKERS = listOf(
            TtsSpeaker(0, "af_maple (en-US F)", "en"),
            TtsSpeaker(1, "af_sol (en-US F)", "en"),
            TtsSpeaker(2, "bf_vale (en-GB F)", "en"),
        )
    }

    // 运行时状态
    private var tts: OfflineTts? = null
    private var audioTrack: AudioTrack? = null
    private var currentSpeed: Float = 1.0f
    private var currentPitch: Float = 1.0f
    private var currentSpeaker: Int = 45  // 默认中文女声 zf_xiaobei
    private var currentLang: String = "zh"
    private var currentSampleRate: Int = 24000
    private var assetManager: AssetManager? = null
    private val stopped = AtomicBoolean(false)

    override val supportsMultiLanguage: Boolean = true
    override val supportsLanguageSwitching: Boolean = true
    override val supportsSpeakerSelection: Boolean = true
    override val currentLanguage: String get() = currentLang
    override val currentSpeakerId: Int get() = currentSpeaker

    override suspend fun initialize(context: Context): Boolean = withContext(Dispatchers.IO) {
        try {
            updateState(TtsEngineState.Loading)
            assetManager = context.assets

            // 1. 尝试 Kokoro 模型（中文+英文，多说话人）
            var loaded = loadKokoroModel(context)
            if (!loaded) {
                // 2. 尝试 Matcha 模型（中文）
                loaded = loadMatchaModel(context)
            }

            if (!loaded) {
                val msg = (
                    "未找到 TTS 模型文件。" +
                    "请将 model.int8.onnx, voices.bin, tokens.txt, lexicon-us-en.txt 放入:\n" +
                    "  1. filesDir/sherpa-onnx/kokoro/ (推荐，通过 adb push)\n" +
                    "  2. assets/sherpa-onnx/kokoro/ (需重新构建 APK)\n\n" +
                    "下载命令: python scripts/download_sherpa_onnx_model.py kokoro"
                )
                updateState(TtsEngineState.Error(msg))
                return@withContext false
            }

            isInitialized = true
            updateState(TtsEngineState.Ready)
            Log.i(TAG, "SherpaOnnx initialized. sampleRate=$currentSampleRate, speakers=${tts?.numSpeakers()}")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Init failed", e)
            updateState(TtsEngineState.Error("SherpaOnnx 初始化失败: ${e.message}"))
            false
        }
    }

    /**
     * 加载 Kokoro 模型
     *
     * 模型文件结构（在 assets 或 filesDir 下）：
     *   model.int8.onnx（优先）或 model.onnx
     *   voices.bin
     *   tokens.txt
     *   lexicon-us-en.txt
     *   lexicon-zh.txt
     *   (可选) date-zh.fst, number-zh.fst, phone-zh.fst
     *
     * 官方 sherpa-onnx 下载的是 model.int8.onnx。
     */
    private fun loadKokoroModel(context: Context): Boolean {
        val voicesFile = "voices.bin"
        val tokensFile = "tokens.txt"

        // 模型文件名：int8 量化版本优先（官方下载），fallback 到 model.onnx
        val candidateModels = listOf("model.int8.onnx", "model.onnx")

        // 检查 filesDir（用户下载的）是否存在
        val filesDir = File(context.filesDir, KOKORO_FILES_DIR)
        val filesModelFile = candidateModels.firstOrNull { File(filesDir, it).exists() }
            ?.let { File(filesDir, it) }

        // 检查 assets 是否存在
        val assetModelFile = candidateModels.firstOrNull { assetExists(KOKORO_ASSET_DIR, it) }

        if (filesModelFile == null && assetModelFile == null) {
            Log.w(TAG, "Kokoro model not found in filesDir or assets")
            return false
        }

        Log.i(TAG, "Loading Kokoro model (filesDir=${filesModelFile?.name}, asset=$assetModelFile)")

        // 如果在 filesDir，直接用绝对路径；如果在 assets，需要复制出来
        val modelPath: String
        val voicesPath: String
        val tokensPath: String

        if (filesModelFile != null) {
            // filesDir 优先（用户下载的）
            modelPath = filesModelFile.absolutePath
            voicesPath = File(filesDir, voicesFile).absolutePath
            tokensPath = File(filesDir, tokensFile).absolutePath
        } else {
            // 从 assets 复制到 filesDir
            val destDir = File(context.filesDir, KOKORO_FILES_DIR).also { it.mkdirs() }
            val mlFile = assetModelFile!!
            modelPath = copyAssetToFile(KOKORO_ASSET_DIR, mlFile, File(destDir, mlFile))?.absolutePath ?: return false
            voicesPath = copyAssetToFile(KOKORO_ASSET_DIR, voicesFile, File(destDir, voicesFile))?.absolutePath ?: return false
            tokensPath = copyAssetToFile(KOKORO_ASSET_DIR, tokensFile, File(destDir, tokensFile))?.absolutePath ?: return false
            // Kokoro 需要 dict/ 和 espeak-ng-data/
            copyAssetDir(KOKORO_ASSET_DIR, "dict", filesDir)
            copyAssetDir(KOKORO_ASSET_DIR, "espeak-ng-data", filesDir)
            // 中英文 lexicon
            copyAssetToFile(KOKORO_ASSET_DIR, "lexicon-us-en.txt", File(filesDir, "lexicon-us-en.txt"))
            copyAssetToFile(KOKORO_ASSET_DIR, "lexicon-zh.txt", File(filesDir, "lexicon-zh.txt"))
        }

        // 确保所有必需的文件和目录都存在于 filesDir 中
        // 如果 filesDir 中已有模型文件，这些文件或目录可能缺失
        // 1. 确保 dict/ 目录存在
        val dictDir = File(filesDir, "dict")
        if (!dictDir.exists()) {
            Log.i(TAG, "dict/ not found in filesDir, copying from assets")
            copyAssetDir(KOKORO_ASSET_DIR, "dict", filesDir)
        }

        // 2. 确保 espeak-ng-data/ 目录存在
        val espeakDataDir = File(filesDir, "espeak-ng-data")
        if (!espeakDataDir.exists()) {
            Log.i(TAG, "espeak-ng-data/ not found in filesDir, copying from assets")
            copyAssetDir(KOKORO_ASSET_DIR, "espeak-ng-data", filesDir)
        }
        if (!espeakDataDir.isDirectory) {
            Log.e(TAG, "espeak-ng-data is not a valid directory: ${espeakDataDir.absolutePath}")
            return false
        }

        // 3. 确保 lexicon 文件存在
        val lexiconUsEnFile = File(filesDir, "lexicon-us-en.txt")
        val lexiconZhFile = File(filesDir, "lexicon-zh.txt")
        if (!lexiconUsEnFile.exists() && assetExists(KOKORO_ASSET_DIR, "lexicon-us-en.txt")) {
            Log.i(TAG, "Copying lexicon-us-en.txt from assets")
            copyAssetToFile(KOKORO_ASSET_DIR, "lexicon-us-en.txt", lexiconUsEnFile)
        }
        if (!lexiconZhFile.exists() && assetExists(KOKORO_ASSET_DIR, "lexicon-zh.txt")) {
            Log.i(TAG, "Copying lexicon-zh.txt from assets")
            copyAssetToFile(KOKORO_ASSET_DIR, "lexicon-zh.txt", lexiconZhFile)
        }

        // 4. 中英文词典用逗号分隔，只包括实际存在的文件
        val lexiconPaths = mutableListOf<String>()
        if (lexiconUsEnFile.exists()) {
            lexiconPaths.add(lexiconUsEnFile.absolutePath)
            Log.d(TAG, "Using lexicon: ${lexiconUsEnFile.absolutePath}")
        } else {
            Log.w(TAG, "lexicon-us-en.txt not found in $filesDir")
        }
        if (lexiconZhFile.exists()) {
            lexiconPaths.add(lexiconZhFile.absolutePath)
            Log.d(TAG, "Using lexicon: ${lexiconZhFile.absolutePath}")
        } else {
            Log.w(TAG, "lexicon-zh.txt not found in $filesDir")
        }
        val lexiconCombined = lexiconPaths.joinToString(",")
        if (lexiconCombined.isEmpty()) {
            Log.w(TAG, "No lexicon files found, Chinese text may not be processed correctly")
        } else {
            Log.i(TAG, "Using lexicon: $lexiconCombined")
        }

        val kokoroConfig = OfflineTtsKokoroModelConfig().apply {
            this.model = modelPath
            this.voices = voicesPath
            this.tokens = tokensPath
            this.lexicon = lexiconCombined
            this.dataDir = espeakDataDir.absolutePath
            this.lang = currentLang
        }

        val modelConfig = OfflineTtsModelConfig().apply {
            this.kokoro = kokoroConfig
            this.numThreads = Runtime.getRuntime().availableProcessors().coerceIn(1, 4)
            this.debug = Log.isLoggable(TAG, Log.DEBUG)
        }

        // 可选：rule FSTs（用于数字/日期规范化）
        val ruleFsts = buildRuleFsts(filesDir)
        val config = OfflineTtsConfig(modelConfig).apply {
            this.ruleFsts = ruleFsts
            this.silenceScale = 0.2f
        }

        return try {
            // 使用绝对路径加载文件时，AssetManager 必须为 null
            tts = OfflineTts(null, config)
            currentSampleRate = tts?.sampleRate() ?: 24000
            Log.i(TAG, "Kokoro loaded: numSpeakers=${tts?.numSpeakers()}, sampleRate=$currentSampleRate")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to create Kokoro TTS", e)
            false
        }
    }

    /**
     * 加载 Matcha 中文模型
     *
     * 模型文件结构：
     *   model-steps-3.onnx   （声学模型）
     *   vocos-22khz-univ.onnx （声码器）
     *   tokens.txt
     *   lexicon.txt
     *   phone.fst, date.fst, number.fst
     */
    private fun loadMatchaModel(context: Context): Boolean {
        val filesDir = File(context.filesDir, MATCHA_FILES_DIR)
        val hasAsset = assetExists(MATCHA_ASSET_DIR, "model-steps-3.onnx")

        if (!File(filesDir, "model-steps-3.onnx").exists() && !hasAsset) {
            Log.w(TAG, "Matcha model not found in filesDir or assets")
            return false
        }

        Log.i(TAG, "Loading Matcha model")

        val acousticFile: String
        val vocoderFile: String
        val tokensFile: String
        val lexiconFile: String

        if (File(filesDir, "model-steps-3.onnx").exists()) {
            acousticFile = File(filesDir, "model-steps-3.onnx").absolutePath
            vocoderFile = File(filesDir, "vocos-22khz-univ.onnx").absolutePath
            tokensFile = File(filesDir, "tokens.txt").absolutePath
            lexiconFile = File(filesDir, "lexicon.txt").absolutePath
        } else {
            val destDir = File(context.filesDir, MATCHA_FILES_DIR).also { it.mkdirs() }
            acousticFile = copyAssetToFile(MATCHA_ASSET_DIR, "model-steps-3.onnx", File(destDir, "model-steps-3.onnx"))?.absolutePath ?: return false
            vocoderFile = copyAssetToFile(MATCHA_ASSET_DIR, "vocos-22khz-univ.onnx", File(destDir, "vocos-22khz-univ.onnx"))?.absolutePath ?: return false
            tokensFile = copyAssetToFile(MATCHA_ASSET_DIR, "tokens.txt", File(destDir, "tokens.txt"))?.absolutePath ?: return false
            lexiconFile = copyAssetToFile(MATCHA_ASSET_DIR, "lexicon.txt", File(destDir, "lexicon.txt"))?.absolutePath ?: return false
        }

        val matchaConfig = OfflineTtsMatchaModelConfig().apply {
            acousticModel = acousticFile
            vocoder = vocoderFile
            tokens = tokensFile
            lexicon = lexiconFile
            lengthScale = 1.0f
            noiseScale = 1.0f
        }

        val modelConfig = OfflineTtsModelConfig().apply {
            matcha = matchaConfig
            numThreads = Runtime.getRuntime().availableProcessors().coerceIn(1, 4)
            debug = Log.isLoggable(TAG, Log.DEBUG)
        }

        val ruleFsts = buildRuleFsts(filesDir)
        val config = OfflineTtsConfig(modelConfig).apply {
            this.ruleFsts = ruleFsts
            this.silenceScale = 0.2f
        }

        return try {
            tts = OfflineTts(null, config)
            currentSampleRate = tts?.sampleRate() ?: 22050
            Log.i(TAG, "Matcha loaded: sampleRate=$currentSampleRate")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to create Matcha TTS", e)
            false
        }
    }

    private fun buildRuleFsts(modelDir: File): String {
        val fsts = mutableListOf<String>()
        for (fst in listOf("date-zh.fst", "number-zh.fst", "phone-zh.fst")) {
            val f = File(modelDir, fst)
            if (f.exists()) fsts.add(f.absolutePath)
        }
        return fsts.joinToString(",")
    }

    private fun assetExists(assetDir: String, fileName: String): Boolean {
        return try {
            assetManager?.open("$assetDir/$fileName")?.close()
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun copyAssetToFile(assetDir: String, fileName: String, destFile: File): File? {
        return try {
            if (destFile.exists()) return destFile
            assetManager?.open("$assetDir/$fileName")?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            }
            Log.d(TAG, "Copied $assetDir/$fileName -> ${destFile.absolutePath}")
            destFile
        } catch (e: Exception) {
            Log.e(TAG, "Failed to copy asset $assetDir/$fileName", e)
            null
        }
    }

    /** 从 assets 复制整个子目录到 filesDir */
    private fun copyAssetDir(assetDir: String, relativePath: String, destBase: File): Boolean {
        return try {
            val files = assetManager?.list("$assetDir/$relativePath") ?: return true
            val destDir = File(destBase, relativePath).also { it.mkdirs() }
            for (name in files) {
                val assetPath = "$relativePath/$name"
                val dest = File(destDir, name)
                // 递归复制子目录
                val subFiles = assetManager?.list("$assetDir/$assetPath")
                if (subFiles != null && subFiles.isNotEmpty()) {
                    copyAssetDir(assetDir, assetPath, destBase)
                } else {
                    if (!dest.exists()) {
                        copyAssetToFile(assetDir, assetPath, dest) ?: return false
                    }
                }
            }
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to copy asset dir $assetDir/$relativePath", e)
            false
        }
    }

    override suspend fun synthesize(text: String) {
        val ttsEngine = tts ?: run {
            updateState(TtsEngineState.Error("引擎未初始化"))
            return
        }

        if (text.isBlank()) {
            updateState(TtsEngineState.Error("文本不能为空"))
            return
        }

        stopped.set(false)
        try {
            updateState(TtsEngineState.Synthesizing(0.1f, "正在合成..."))

            val audio: GeneratedAudio
            withContext(Dispatchers.Default) {
                val lengthScale = (1.0f / currentSpeed).coerceIn(0.5f, 2.0f)
                // 使用 generateWithConfig 以支持 extra["lang"] 动态切换语言
                val config = GenerationConfig(
                    speed = 1.0f / lengthScale,
                    sid = currentSpeaker,
                    extra = mapOf("lang" to currentLang)
                )
                audio = ttsEngine.generateWithConfig(text, config)
            }

            if (stopped.get()) return

            val samples = audio.samples
            val sampleRate = audio.sampleRate

            if (sampleRate <= 0) {
                Log.e(TAG, "Invalid sample rate: $sampleRate")
                updateState(TtsEngineState.Error("无效的采样率: $sampleRate"))
                return
            }

            if (samples.isEmpty()) {
                Log.w(TAG, "Generated audio is empty")
                updateState(TtsEngineState.Error("生成音频为空"))
                return
            }

            Log.i(TAG, "Generated ${samples.size} samples (${samples.size / sampleRate}s)")

            updateState(TtsEngineState.Playing)
            withContext(Dispatchers.Default) {
                playWaveform(samples, audio.sampleRate)
            }

            updateState(TtsEngineState.Ready)
        } catch (e: Exception) {
            Log.e(TAG, "Synthesis failed", e)
            updateState(TtsEngineState.Error("合成失败: ${e.message}"))
        }
    }

    private fun playWaveform(waveform: FloatArray, sampleRate: Int) {
        val channelConfig = AudioFormat.CHANNEL_OUT_MONO
        val audioFormat = AudioFormat.ENCODING_PCM_16BIT
        val bufferSize = AudioTrack.getMinBufferSize(sampleRate, channelConfig, audioFormat)
            .coerceAtLeast(4096)

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(sampleRate)
                    .setChannelMask(channelConfig)
                    .setEncoding(audioFormat)
                    .build()
            )
            .setBufferSizeInBytes(bufferSize)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        audioTrack = track

        // 转换为 PCM 16bit
        val pcm = ShortArray(waveform.size) { i ->
            (waveform[i].coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }

        try {
            track.play()
            var written = 0
            while (written < pcm.size && !stopped.get()) {
                val chunk = minOf(pcm.size - written, bufferSize / 2)
                track.write(pcm, written, chunk)
                written += chunk
            }
        } finally {
            try { track.stop() } catch (_: Exception) { }
            try { track.release() } catch (_: Exception) { }
            audioTrack = null
        }
    }

    override fun stop() {
        stopped.set(true)
        audioTrack?.let {
            try { it.stop(); it.release() } catch (_: Exception) { }
        }
        audioTrack = null
    }

    override fun release() {
        stop()
        tts = null
        assetManager = null
        isInitialized = false
        updateState(TtsEngineState.Idle)
    }

    override fun getAvailableVoices(): List<String> {
        val ttsEngine = tts ?: return emptyList()
        return (0 until ttsEngine.numSpeakers()).map { it.toString() }
    }

    override fun setVoice(voiceName: String) {
        // 在所有说话人中查找名字匹配的
        val allSpeakers = CHINESE_SPEAKERS + ENGLISH_SPEAKERS
        val found = allSpeakers.find { it.name == voiceName }
        if (found != null) {
            currentSpeaker = found.id
            Log.i(TAG, "Set speaker: ${found.name} (ID: ${found.id}, lang: ${found.languageCode})")
        } else {
            // 尝试按 ID 解析
            val id = voiceName.toIntOrNull()
            if (id != null && id in 0 until (tts?.numSpeakers() ?: 0)) {
                currentSpeaker = id
                Log.i(TAG, "Set speaker ID: $id")
            }
        }
    }

    override fun setSpeed(speed: Float) {
        currentSpeed = speed.coerceIn(0.5f, 2.0f)
    }

    override fun setPitch(pitch: Float) {
        currentPitch = pitch.coerceIn(0.5f, 2.0f)
        // 注意：sherpa-onnx Kokoro 原生不支持 pitch 调节
        Log.d(TAG, "Pitch adjustment is not natively supported by Kokoro")
    }

    // ─── 语言 & 音色切换 ───────────────────────────────────

    override fun setLanguage(lang: String) {
        val supported = SUPPORTED_LANGUAGES.any { it.code == lang }
        if (supported) {
            currentLang = lang
            Log.i(TAG, "Language set to: $lang")
        } else {
            Log.w(TAG, "Unsupported language: $lang, keeping $currentLang")
        }
    }

    override fun setSpeaker(speakerId: Int) {
        val maxSpeakers = tts?.numSpeakers() ?: 0
        if (speakerId in 0 until maxSpeakers) {
            currentSpeaker = speakerId
            Log.i(TAG, "Speaker set to: $speakerId")
        } else {
            Log.w(TAG, "Invalid speaker ID: $speakerId (max=$maxSpeakers)")
        }
    }

    override fun getSupportedLanguages(): List<TtsLanguage> {
        return SUPPORTED_LANGUAGES
    }

    override fun getAvailableSpeakers(): List<TtsSpeaker> {
        val speakers = mutableListOf<TtsSpeaker>()
        speakers.addAll(CHINESE_SPEAKERS)
        speakers.addAll(ENGLISH_SPEAKERS)
        // 过滤当前语言的说话人（可选，也可以显示全部）
        return speakers
    }
}
