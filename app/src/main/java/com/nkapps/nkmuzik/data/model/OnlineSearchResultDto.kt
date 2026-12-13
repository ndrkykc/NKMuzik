package com.nkapps.nkmuzik.data.model

data class OnlineSearchResultDto(
    val videoId: String,
    val title: String,
    val uploaderName: String,
    val durationString: String,
    val thumbnailUrl: String,
    val url: String,
    val description: String = ""
)

data class VideoStreamQualityDto(
    val resolution: String, // e.g. "1080p", "720p", "480p", "360p", "240p", "144p"
    val url: String,
    val format: String = "mp4"
)

data class SubtitleTrackDto(
    val languageName: String, // e.g. "Türkçe (Otomatik)", "English"
    val languageCode: String, // e.g. "tr", "en"
    val scriptUrl: String
)

data class AudioStreamInfo(
    val audioUrl: String,
    val format: String = "M4A",
    val container: String = "m4a",
    val quality: String = "128 kbps",
    val bitrate: Int = 128000,
    val title: String = "",
    val uploaderName: String = "",
    val thumbnailUrl: String = "",
    val headers: Map<String, String> = emptyMap(),
    val videoUrl: String = "",
    val availableVideoQualities: List<VideoStreamQualityDto> = emptyList(),
    val availableSubtitles: List<SubtitleTrackDto> = emptyList()
)
