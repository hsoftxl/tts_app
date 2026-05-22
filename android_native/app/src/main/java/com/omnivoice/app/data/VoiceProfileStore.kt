package com.omnivoice.app.data

import android.content.Context
import android.util.Base64
import org.json.JSONObject
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Loads voice profile (.voice) files from assets or external storage.
 */
object VoiceProfileStore {

    /**
     * Load all .voice files from assets/voices/ directory.
     */
    fun loadFromAssets(context: Context): List<VoiceProfile> {
        val profiles = mutableListOf<VoiceProfile>()
        try {
            val files = context.assets.list("voices") ?: emptyArray()
            for (filename in files) {
                if (!filename.endsWith(".voice")) continue
                try {
                    val profile = loadFromAsset(context, "voices/$filename")
                    if (profile != null) profiles.add(profile)
                } catch (_: Exception) {
                    // Skip malformed files
                }
            }
        } catch (_: Exception) {
            // voices/ directory may not exist yet
        }
        return profiles
    }

    /**
     * Load a single voice profile from an asset path.
     */
    fun loadFromAsset(context: Context, assetPath: String): VoiceProfile? {
        return try {
            val inputStream = context.assets.open(assetPath)
            val jsonStr = inputStream.bufferedReader().use { it.readText() }
            parse(jsonStr)
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Parse a voice profile from its JSON representation.
     */
    fun parse(jsonStr: String): VoiceProfile? {
        return try {
            val obj = JSONObject(jsonStr)
            val version = obj.optInt("version", 1)
            val name = obj.getString("name")
            val refText = obj.getString("ref_text")
            val refRms = obj.optDouble("ref_rms", 0.0).toFloat()
            val numCodebooks = obj.getInt("num_codebooks")
            val numFrames = obj.getInt("num_frames")
            val encoded = obj.getString("audio_codes")

            val bytes = Base64.decode(encoded, Base64.DEFAULT)
            val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            val audioCodes = IntArray(numCodebooks * numFrames)
            for (i in audioCodes.indices) {
                audioCodes[i] = buffer.int
            }

            VoiceProfile(
                name = name,
                refText = refText,
                refRms = refRms,
                audioCodes = audioCodes,
                numFrames = numFrames
            )
        } catch (_: Exception) {
            null
        }
    }
}
