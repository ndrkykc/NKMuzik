package com.nkapps.nkmuzik.ui.search

import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import com.nkapps.nkmuzik.data.model.LocalTrack
import com.nkapps.nkmuzik.data.model.OnlineSearchResultDto
import com.nkapps.nkmuzik.utils.ArtworkUtils
import com.nkapps.nkmuzik.utils.MediaTitleParser
import java.io.File

/**
 * Pure media conversion, URI validation, MIME inference, and MediaItem construction helpers
 * extracted from SearchViewModel for modularity and direct unit testing.
 */
internal object SearchMediaHelper {

    fun dtoToLocalTrack(dto: OnlineSearchResultDto): LocalTrack {
        return LocalTrack(
            id = dto.videoId.hashCode().toLong(),
            title = dto.title,
            artist = dto.uploaderName,
            album = "Çevrimiçi Yayın",
            duration = dto.durationString,
            uri = dto.url,
            artworkUri = dto.thumbnailUrl.ifBlank { null },
            filePath = null,
            videoId = dto.videoId,
            isOnlineStream = true
        )
    }

    fun localTrackToDto(localTrack: LocalTrack): OnlineSearchResultDto {
        val parsed = MediaTitleParser.parse(localTrack.title, localTrack.artist)
        return OnlineSearchResultDto(
            videoId = if (!localTrack.videoId.isNullOrBlank()) localTrack.videoId else localTrack.id.toString(),
            title = parsed.title,
            uploaderName = parsed.artist,
            durationString = localTrack.duration,
            thumbnailUrl = localTrack.artworkUri ?: "",
            url = localTrack.uri
        )
    }

    fun getValidMediaUri(uriString: String, filePath: String? = null): Uri {
        if (uriString.startsWith("content://") || uriString.startsWith("file://") || uriString.startsWith("http://") || uriString.startsWith("https://")) {
            return Uri.parse(uriString)
        }
        if (!filePath.isNullOrBlank()) {
            val file = File(filePath)
            if (file.exists()) {
                return Uri.fromFile(file)
            }
        }
        if (uriString.startsWith("/")) {
            val file = File(uriString)
            if (file.exists()) {
                return Uri.fromFile(file)
            }
        }
        return Uri.parse(uriString)
    }

    fun inferMimeType(
        uriString: String,
        filePath: String? = null,
        format: String? = null
    ): String? {
        val target = (filePath ?: uriString).lowercase()
        val lowerUrl = uriString.lowercase()
        val lowerFormat = format?.lowercase().orEmpty()

        return when {
            lowerFormat.contains("webm") || lowerFormat.contains("opus") ||
                lowerUrl.contains("mime=audio%2fwebm") || lowerUrl.contains("mime=audio/webm") ||
                target.endsWith(".webm") -> MimeTypes.AUDIO_WEBM

            lowerFormat.contains("mp3") || lowerFormat.contains("mpeg") ||
                lowerUrl.contains("mime=audio%2fmpeg") || lowerUrl.contains("mime=audio/mp3") ||
                target.endsWith(".mp3") -> MimeTypes.AUDIO_MPEG

            lowerFormat.contains("m4a") || lowerFormat.contains("mp4") ||
                lowerUrl.contains("mime=audio%2fmp4") || lowerUrl.contains("mime=audio/mp4") ||
                target.endsWith(".m4a") || target.endsWith(".mp4") -> MimeTypes.AUDIO_MP4

            target.endsWith(".ogg") || target.endsWith(".opus") -> MimeTypes.AUDIO_OGG
            target.endsWith(".aac") -> MimeTypes.AUDIO_AAC
            target.endsWith(".flac") -> MimeTypes.AUDIO_FLAC
            target.endsWith(".wav") -> MimeTypes.AUDIO_WAV

            uriString.startsWith("http://") || uriString.startsWith("https://") -> MimeTypes.AUDIO_MP4
            else -> null
        }
    }

    fun buildMediaItemForTrackFast(
        context: Context,
        track: OnlineSearchResultDto,
        resolvedAudioUrl: String? = null
    ): MediaItem {
        val rawArt = ArtworkUtils.getRawArtworkModel(
            context,
            track.thumbnailUrl,
            track.title,
            track.videoId,
            track.durationString,
            track.uploaderName
        )?.toString()
        val resolvedArt = rawArt ?: ArtworkUtils.getDirectOnlineThumbnailUrl(track.videoId)

        val isLocal = track.url.startsWith("content://") || track.url.startsWith("file://") || track.url.startsWith("/")
        val audioUrl = when {
            isLocal -> track.url
            !resolvedAudioUrl.isNullOrBlank() -> resolvedAudioUrl
            else -> track.url
        }

        val validUri = if (isLocal) {
            val actualPath = if (audioUrl.startsWith("file://")) Uri.parse(audioUrl).path else if (audioUrl.startsWith("/")) audioUrl else null
            getValidMediaUri(audioUrl, actualPath)
        } else {
            getValidMediaUri(audioUrl, null)
        }
        val mimeType = if (isLocal) inferMimeType(audioUrl, track.url, null) else null

        val builder = MediaItem.Builder()
            .setUri(validUri)
            .setMediaId(track.videoId)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(track.title)
                    .setArtist(track.uploaderName)
                    .setArtworkUri(ArtworkUtils.parseArtworkUri(resolvedArt))
                    .build()
            )
        if (mimeType != null) {
            builder.setMimeType(mimeType)
        }
        return builder.build()
    }
}
