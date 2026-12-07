package com.example.data.model

enum class MediaType {
    VIDEO,
    AUDIO
}

enum class SortOption(val label: String) {
    DATE_DESC("Newest"),
    NAME_ASC("Name A-Z"),
    DURATION_DESC("Longest"),
    SIZE_DESC("Largest")
}

enum class VideoFilter(val label: String) {
    ALL("All"),
    HD_4K("HD / 4K"),
    FAVORITES("Favorites"),
    STREAMS("Streams"),
    RECENT("In Progress")
}

enum class AspectRatioMode(val label: String) {
    FIT("Fit"),
    FILL("Fill"),
    ZOOM("Zoom"),
    RATIO_16_9("16:9"),
    RATIO_4_3("4:3")
}

enum class EqualizerPreset(val label: String, val bandLevelsMb: List<Short>) {
    FLAT("Flat", listOf(0, 0, 0, 0, 0)),
    BASS_BOOST("Bass Boost", listOf(600, 400, 0, 100, 200)),
    CINEMA("Cinema", listOf(300, 150, -100, 200, 400)),
    VOCAL("Vocal", listOf(-200, 100, 450, 350, 100)),
    ELECTRONIC("Electronic", listOf(450, 250, -150, 200, 450))
}

data class CodecCapabilityInfo(
    val mimeType: String,
    val label: String,
    val hasHardwareDecoder: Boolean,
    val hasSoftwareDecoder: Boolean,
    val decoderNames: List<String>
)
