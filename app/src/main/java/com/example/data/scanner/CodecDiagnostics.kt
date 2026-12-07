package com.example.data.scanner

import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.os.Build
import com.example.data.model.CodecCapabilityInfo

object CodecDiagnostics {

    private val inspectedCodecs = listOf(
        "video/avc" to "H.264 / AVC",
        "video/hevc" to "H.265 / HEVC",
        "video/x-vnd.on2.vp9" to "VP9",
        "video/av01" to "AV1",
        "video/mp4v-es" to "MPEG-4 / AVI",
        "audio/mp4a-latm" to "AAC",
        "audio/opus" to "Opus",
        "audio/flac" to "FLAC",
        "audio/ac3" to "Dolby AC-3",
        "audio/eac3" to "Dolby E-AC-3"
    )

    fun probeDeviceCodecs(): List<CodecCapabilityInfo> {
        val codecList = MediaCodecList(MediaCodecList.ALL_CODECS).codecInfos
        return inspectedCodecs.map { (mime, label) ->
            val matching = codecList.filter { info ->
                !info.isEncoder && info.supportedTypes.any { it.equals(mime, ignoreCase = true) }
            }
            val hasHw = matching.any { !isSoftwareCodec(it) }
            val hasSw = matching.any { isSoftwareCodec(it) }
            CodecCapabilityInfo(
                mimeType = mime,
                label = label,
                hasHardwareDecoder = hasHw,
                hasSoftwareDecoder = hasSw,
                decoderNames = matching.map { it.name }.take(3)
            )
        }
    }

    private fun isSoftwareCodec(info: MediaCodecInfo): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return info.isSoftwareOnly
        }
        val name = info.name.lowercase()
        return name.startsWith("omx.google.") ||
            name.startsWith("c2.android.") ||
            name.contains("sw")
    }
}
