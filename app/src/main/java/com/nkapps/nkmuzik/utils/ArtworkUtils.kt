package com.nkapps.nkmuzik.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Environment
import coil.request.ImageRequest
import coil.size.Size
import coil.transform.Transformation
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * Coil Transformation that crops the exact center square of the image.
 */
class SquareCropTransformation : Transformation {
    override val cacheKey: String = "SquareCropTransformation"

    override suspend fun transform(input: Bitmap, size: Size): Bitmap {
        val isHardware = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O &&
                input.config == Bitmap.Config.HARDWARE
        val softwareBitmap = if (isHardware) {
            try {
                input.copy(Bitmap.Config.ARGB_8888, false)
            } catch (_: Exception) {
                null
            }
        } else {
            input
        }
        val target = softwareBitmap ?: input
        val result = ArtworkUtils.cropCenterSquare(target)
        if (softwareBitmap != null && softwareBitmap != input && softwareBitmap != result) {
            try { softwareBitmap.recycle() } catch (_: Exception) {}
        }
        return result
    }
}

typealias OnlineSquareCropTransformation = SquareCropTransformation

object ArtworkUtils {

    private val missingEmbeddedArtworkKeys: MutableSet<Int> = ConcurrentHashMap.newKeySet()

    /**
     * Helper to verify whether a string is a valid 11-character YouTube video ID.
     */
    fun isYouTubeVideoId(id: String?): Boolean {
        if (id.isNullOrBlank()) return false
        return id.length == 11 && id.matches(Regex("^[a-zA-Z0-9_-]{11}$"))
    }

    /**
     * Crops a bitmap to a 1:1 center square using the smallest dimension.
     */
    fun cropCenterSquare(bitmap: Bitmap): Bitmap {
        if (bitmap.width <= 0 || bitmap.height <= 0) return bitmap

        val cropSize = minOf(bitmap.width, bitmap.height)
        if (cropSize <= 0) return bitmap
        if (bitmap.width == cropSize && bitmap.height == cropSize) return bitmap

        val startX = (bitmap.width - cropSize) / 2
        val startY = (bitmap.height - cropSize) / 2

        return Bitmap.createBitmap(bitmap, startX, startY, cropSize, cropSize)
    }

    fun parseDurationSeconds(durationString: String?): Long {
        if (durationString.isNullOrBlank()) return 0L
        val parts = durationString.trim().split(":")
        return try {
            when (parts.size) {
                3 -> parts[0].toLong() * 3600 + parts[1].toLong() * 60 + parts[2].toLong()
                2 -> parts[0].toLong() * 60 + parts[1].toLong()
                1 -> parts[0].toLong()
                else -> 0L
            }
        } catch (_: Exception) {
            0L
        }
    }

    fun isOnlineMusicTrack(
        title: String?,
        uploaderName: String?,
        durationString: String?,
        url: String? = null
    ): Boolean {
        val rawTitle = (title ?: "").lowercase()
        val rawUploader = (uploaderName ?: "").lowercase()
        val rawUrl = (url ?: "").lowercase()

        // 1. Direct Video Extension Check
        if (rawUrl.endsWith(".mp4") || rawUrl.endsWith(".mkv") || rawUrl.endsWith(".webm") ||
            rawUrl.endsWith(".avi") || rawUrl.endsWith(".3gp") || rawUrl.endsWith(".mov") || rawUrl.endsWith(".flv")) {
            return false
        }

        // 2. Direct Audio Extension Check
        if (rawUrl.endsWith(".mp3") || rawUrl.endsWith(".m4a") || rawUrl.endsWith(".flac") ||
            rawUrl.endsWith(".wav") || rawUrl.endsWith(".aac") || rawUrl.endsWith(".ogg") ||
            rawUrl.endsWith(".opus") || rawUrl.endsWith(".wma")) {
            return true
        }

        // 3. Uploader / Channel Name Check (Highest Confidence for Music)
        if (rawUploader.contains("- topic") || rawUploader.contains("vevo") ||
            rawUploader.contains("records") || rawUploader.contains("müzik") ||
            rawUploader.contains("muzik") || rawUploader.contains("music") ||
            rawUploader.contains("label")) {
            return true
        }

        // 4. Strong Video Keywords in Title or Uploader
        if (rawTitle.contains("vlog") || rawTitle.contains("gameplay") || rawTitle.contains("podcast") ||
            rawTitle.contains("inceleme") || rawTitle.contains("bölüm") || rawTitle.contains("yayın kaydı") ||
            rawTitle.contains("tutorial") || rawTitle.contains("rehber") || rawTitle.contains("canlı yayın") ||
            rawTitle.contains("fragman") || rawTitle.contains("trailer")) {
            return false
        }

        // 5. Strong Music Keywords in Title
        if (rawTitle.contains("official audio") || rawTitle.contains("official video") ||
            rawTitle.contains("lyric video") || rawTitle.contains("sözleri") ||
            rawTitle.contains("remix") || rawTitle.contains("cover") ||
            rawTitle.contains("ft.") || rawTitle.contains("feat") ||
            rawTitle.contains("acoustic") || rawTitle.contains("akustik") ||
            rawTitle.contains(" - ")) {
            return true
        }

        // 6. Duration Check
        val durationSec = parseDurationSeconds(durationString)
        if (durationSec > 0) {
            if (durationSec > 720) return false // > 12 minutes is likely a vlog/podcast/video
            if (durationSec in 40..600) return true // 40s to 10m is standard music duration
        }

        return true
    }

    /**
     * Decodes a byte array, applies 1:1 center-square cropping, and re-encodes as a JPEG byte array.
     */
    fun cropCenterSquareBytes(imageBytes: ByteArray, quality: Int = 90): ByteArray? {
        if (imageBytes.isEmpty()) return null
        val original = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size) ?: return null
        val cropped = cropCenterSquare(original)
        val stream = ByteArrayOutputStream()
        val success = cropped.compress(Bitmap.CompressFormat.JPEG, quality, stream)
        if (cropped != original) {
            cropped.recycle()
        }
        original.recycle()
        return if (success) stream.toByteArray() else null
    }

    fun upgradeToHighResThumbnail(url: String): String = upgradeToMaxResThumbnail(url)

    fun upgradeToMaxResThumbnail(url: String): String {
        if (url.isBlank()) return url
        
        var cleanUrl = url

        // YouTube URLs -> maxresdefault (1280x720 Full HD priority)
        if (cleanUrl.contains("ytimg.com") || cleanUrl.contains("youtube.com")) {
            cleanUrl = cleanUrl
                .replace("/hqdefault.", "/maxresdefault.")
                .replace("/mqdefault.", "/maxresdefault.")
                .replace("/sddefault.", "/maxresdefault.")
                .replace("/default.", "/maxresdefault.")
        }

        // Google User Content / YouTube Music Artwork URLs -> w720-h720
        if (cleanUrl.contains("googleusercontent.com") || cleanUrl.contains("ggpht.com")) {
            cleanUrl = cleanUrl
                .replace(Regex("=w\\d+-h\\d+[^\\s]*"), "=w720-h720-l90-rj")
                .replace(Regex("=s\\d+[^\\s]*"), "=s720-c-l90-rj")
                .replace(Regex("=w\\d+[^\\s]*"), "=w720-h720-l90-rj")
        }

        return cleanUrl
    }

    fun getSecondaryFallbackThumbnailUrl(url: String, videoId: String? = null): String? {
        val cleanVid = when {
            isYouTubeVideoId(videoId) -> videoId
            else -> {
                val extracted = url.substringAfter("vi/", "").substringBefore("/", "").substringAfter("v=").substringBefore("&")
                if (isYouTubeVideoId(extracted)) extracted else null
            }
        }
        if (!cleanVid.isNullOrBlank()) {
            return "https://i.ytimg.com/vi/$cleanVid/hqdefault.jpg"
        }
        if (url.contains("googleusercontent.com") || url.contains("ggpht.com")) {
            return url
                .replace(Regex("=w\\d+-h\\d+[^\\s]*"), "=w512-h512-l90-rj")
                .replace(Regex("=s\\d+[^\\s]*"), "=s512-c-l90-rj")
                .replace(Regex("=w\\d+[^\\s]*"), "=w512-h512-l90-rj")
        }
        return null
    }

    fun getDirectOnlineThumbnailUrl(videoId: String): String {
        if (!isYouTubeVideoId(videoId)) return ""
        return "https://i.ytimg.com/vi/$videoId/maxresdefault.jpg"
    }

    fun getDirectStreamThumbnailUrl(videoId: String): String {
        if (!isYouTubeVideoId(videoId)) return ""
        return "https://i.ytimg.com/vi/$videoId/maxresdefault.jpg"
    }

    /**
     * Extracts cover artwork directly from embedded media metadata using MediaMetadataRetriever.embeddedPicture.
     * Caches the image bytes to a temporary cache file in context.cacheDir and returns its Uri.
     */
    fun extractEmbeddedArtwork(context: Context, filePath: String?, contentUri: Uri? = null): Uri? {
        if (filePath.isNullOrBlank() && contentUri == null) return null
        return try {
            val file = if (!filePath.isNullOrBlank()) File(filePath) else null
            val lastModified = if (file != null && file.exists()) file.lastModified() else 0L
            val key = "${filePath ?: contentUri.toString()}_$lastModified".hashCode()

            if (missingEmbeddedArtworkKeys.contains(key)) {
                return null
            }

            val cacheFile = File(context.cacheDir, "embedded_art_${key}.jpg")
            if (cacheFile.exists() && cacheFile.length() > 0) {
                return Uri.fromFile(cacheFile)
            }

            val retriever = MediaMetadataRetriever()
            try {
                var setSuccess = false
                if (contentUri != null) {
                    try {
                        retriever.setDataSource(context, contentUri)
                        setSuccess = true
                    } catch (_: Exception) {}
                }
                if (!setSuccess && file != null && file.exists() && file.canRead()) {
                    try {
                        retriever.setDataSource(filePath)
                        setSuccess = true
                    } catch (_: Exception) {}
                }
                if (!setSuccess) return null

                val pictureBytes = retriever.embeddedPicture
                if (pictureBytes != null && pictureBytes.isNotEmpty()) {
                    if (!cacheFile.exists() || cacheFile.length() != pictureBytes.size.toLong()) {
                        cacheFile.writeBytes(pictureBytes)
                    }
                    Uri.fromFile(cacheFile)
                } else {
                    missingEmbeddedArtworkKeys.add(key)
                    null
                }
            } finally {
                try { retriever.release() } catch (_: Exception) {}
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Resolves raw image model (Uri, File, or String URL) for a track.
     * Checks embedded media artwork or local downloaded artwork files first before falling back to remote thumbnail URLs.
     */
    fun getRawArtworkModel(
        context: Context,
        uriOrUrl: String?,
        title: String? = null,
        videoId: String? = null,
        durationString: String? = null,
        uploaderName: String? = null
    ): Any? {
        // If uriOrUrl is provided, check if it points to a local file or content Uri containing embedded picture
        if (!uriOrUrl.isNullOrBlank()) {
            val rawPath = when {
                uriOrUrl.startsWith("file://") -> uriOrUrl.removePrefix("file://")
                uriOrUrl.startsWith("/") -> uriOrUrl
                else -> null
            }

            if (rawPath != null) {
                val file = File(rawPath)
                if (file.exists() && file.length() > 0) {
                    val ext = file.extension.lowercase()
                    if (ext == "jpg" || ext == "jpeg" || ext == "png" || ext == "webp") {
                        return Uri.fromFile(file)
                    }
                    val embedded = extractEmbeddedArtwork(context, rawPath)
                    if (embedded != null) {
                        return embedded
                    }
                    // Audio files without embedded artwork must not fall through to pass .mp3 path to Coil
                }
            } else if (uriOrUrl.startsWith("content://")) {
                val parsed = try { Uri.parse(uriOrUrl) } catch (_: Exception) { null }
                if (parsed != null) {
                    val embedded = extractEmbeddedArtwork(context, null, parsed)
                    if (embedded != null) {
                        return embedded
                    }
                    if (!uriOrUrl.contains("albumart")) {
                        return parsed
                    }
                }
            } else if (uriOrUrl.startsWith("http://") || uriOrUrl.startsWith("https://")) {
                return upgradeToMaxResThumbnail(uriOrUrl)
            }
        }

        // Check if a local downloaded artwork file exists on disk
        val localArtUri = findArtworkForTrack(context, title, videoId)
        if (localArtUri != null) {
            return localArtUri
        }

        // Fallback to direct online thumbnail if valid videoId exists
        if (isYouTubeVideoId(videoId)) {
            return getDirectOnlineThumbnailUrl(videoId!!)
        }

        return null
    }

    /**
     * Resolves the Coil ImageRequest for a track, applying SquareCropTransformation
     * so that all Coil image requests automatically strip side and top/bottom bars.
     * If no artwork is found or image fails to load, falls back to standard default cover image.
     */
    fun getArtworkModel(
        context: Context,
        uriOrUrl: String?,
        title: String? = null,
        videoId: String? = null,
        durationString: String? = null,
        uploaderName: String? = null,
        fallbackDrawableRes: Int = com.nkapps.nkmuzik.ui.player.DefaultArtworkConfig.getFallbackDrawableRes(title, videoId),
        cropSquare: Boolean = true
    ): ImageRequest {
        val rawModel = getRawArtworkModel(context, uriOrUrl, title, videoId, durationString, uploaderName) ?: fallbackDrawableRes

        val primaryModel: Any = if (rawModel is String) upgradeToMaxResThumbnail(rawModel) else rawModel

        val builder = ImageRequest.Builder(context)
            .data(primaryModel)
            .allowHardware(false)
            .error(fallbackDrawableRes)
            .crossfade(true)

        if (cropSquare) {
            builder.transformations(SquareCropTransformation())
        }

        return builder.build()
    }

    fun parseArtworkModel(uriOrUrl: String?): Any? {
        if (uriOrUrl.isNullOrBlank()) return null
        return when {
            uriOrUrl.startsWith("http://") || uriOrUrl.startsWith("https://") -> uriOrUrl
            uriOrUrl.startsWith("content://") || uriOrUrl.startsWith("file://") -> {
                try { Uri.parse(uriOrUrl) } catch (_: Exception) { uriOrUrl }
            }
            uriOrUrl.startsWith("/") -> {
                val f = File(uriOrUrl)
                if (f.exists() && f.length() > 0) Uri.fromFile(f) else uriOrUrl
            }
            else -> uriOrUrl
        }
    }

    fun parseArtworkUri(uriOrUrl: String?): Uri? {
        if (uriOrUrl.isNullOrBlank()) return null
        return when {
            uriOrUrl.startsWith("http://") || uriOrUrl.startsWith("https://") ||
            uriOrUrl.startsWith("content://") || uriOrUrl.startsWith("file://") -> {
                try { Uri.parse(uriOrUrl) } catch (_: Exception) { null }
            }
            uriOrUrl.startsWith("/") -> {
                try {
                    val f = File(uriOrUrl)
                    if (f.exists()) Uri.fromFile(f) else null
                } catch (_: Exception) { null }
            }
            else -> try { Uri.parse(uriOrUrl) } catch (_: Exception) { null }
        }
    }

    fun findArtworkForTrack(context: Context, title: String?, videoId: String? = null): Uri? {
        val candidates = mutableListOf<String>()
        if (isYouTubeVideoId(videoId)) {
            candidates.add("art_$videoId.jpg")
            candidates.add("art_$videoId.png")
            candidates.add("$videoId.jpg")
        }
        if (!title.isNullOrBlank()) {
            val sanitized = title.replace(Regex("[\\\\/:*?\"<>|]"), "_")
            candidates.add("$sanitized.jpg")
            candidates.add("$sanitized.png")
            candidates.add("$title.jpg")
            candidates.add("$title.png")
        }

        if (candidates.isEmpty()) return null

        val musicDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC)
        val dirs = listOfNotNull(
            File(musicDir, "NK Müzik"),
            File(musicDir, "NK Muzik")
        )

        for (dir in dirs) {
            if (!dir.exists() || !dir.isDirectory) continue
            for (candidate in candidates) {
                val file = File(dir, candidate)
                if (file.exists() && file.length() > 0) {
                    return Uri.fromFile(file)
                }
            }
        }
        return null
    }
}
