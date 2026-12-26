package com.nkapps.nkmuzik.ui.search

import com.nkapps.nkmuzik.data.db.entity.PlaylistTrackEntity
import com.nkapps.nkmuzik.data.model.LocalTrack
import com.nkapps.nkmuzik.data.model.OnlineSearchResultDto
import java.util.Locale

fun String.toTurkishLowercase(): String {
    return this.lowercase(Locale.forLanguageTag("tr-TR"))
}

fun String.toNormalizedSearchQuery(): String {
    return this.toTurkishLowercase()
        .replace('ı', 'i')
        .replace('ç', 'c')
        .replace('ş', 's')
        .replace('ğ', 'g')
        .replace('ü', 'u')
        .replace('ö', 'o')
}

fun sanitizeIndividualTrackTitle(rawTitle: String, artistName: String): String {
    if (rawTitle.isBlank()) return "$artistName Popüler Şarkısı"
    var clean = rawTitle.trim()

    val noiseRegexes = listOf(
        Regex("(?i)\\[official\\s*(video|audio|music\\s*video)\\]"),
        Regex("(?i)\\(official\\s*(video|audio|music\\s*video)\\)"),
        Regex("(?i)official\\s*(video|audio|music\\s*video)"),
        Regex("(?i)\\bhd\\b"),
        Regex("(?i)\\b4k\\b"),
        Regex("(?i)\\blyric\\s*video\\b"),
        Regex("(?i)\\bsözleriyle\\b"),
        Regex("(?i)\\bklip\\b"),
        Regex("(?i)\\borijinal\\s*klip\\b")
    )

    noiseRegexes.forEach { regex ->
        clean = clean.replace(regex, "").trim()
    }

    clean = clean.removePrefix("-").removeSuffix("-").trim()

    val isCompilation = clean.endsWith(" Mix", ignoreCase = true) ||
            clean.endsWith("- Mix", ignoreCase = true) ||
            clean.contains("Full Album", ignoreCase = true)

    if (isCompilation) {
        val stripped = clean
            .replace(Regex("(?i)\\b$artistName\\b"), "")
            .replace(Regex("(?i)\\bmix\\b"), "")
            .replace(Regex("(?i)\\bhitleri\\b"), "")
            .replace(Regex("(?i)\\ben\\s*iyi\\b"), "")
            .replace(Regex("(?i)\\bseçmeler\\b"), "")
            .removePrefix("-").removeSuffix("-").trim()

        if (stripped.isNotBlank()) {
            clean = stripped
        }
    }

    if (clean.isBlank()) {
        clean = "$artistName Popüler Şarkısı"
    }

    return clean
}

fun String.matchesSearchQuery(query: String): Boolean {
    if (query.isBlank()) return true
    val trLowerSelf = this.toTurkishLowercase()
    val trLowerQuery = query.toTurkishLowercase()
    if (trLowerSelf.contains(trLowerQuery)) return true

    val normSelf = this.toNormalizedSearchQuery()
    val normQuery = query.toNormalizedSearchQuery()
    return normSelf.contains(normQuery)
}

fun isFieldMatch(field: String?, query: String): Boolean {
    if (field.isNullOrBlank() || query.isBlank()) return false
    return field.matchesSearchQuery(query)
}

fun calculateLocalTrackSearchScore(track: LocalTrack, query: String): Int {
    if (query.isBlank()) return 0
    var score = 0
    if (isFieldMatch(track.title, query)) score += 100
    if (isFieldMatch(track.artist, query)) score += 60
    if (isFieldMatch(track.album, query)) score += 30
    val path = track.filePath ?: track.uri
    if (isFieldMatch(path, query)) score += 10
    return score
}

fun calculateOnlineTrackSearchScore(
    track: OnlineSearchResultDto,
    query: String,
    localTracks: List<LocalTrack> = emptyList()
): Int {
    if (query.isBlank()) return 0
    var score = 0
    val matchingLocal = localTracks.find {
        it.id.toString() == track.videoId ||
        it.uri == track.url ||
        (it.videoId != null && it.videoId == track.videoId)
    }

    val songTitle = track.title
    val artistName = track.uploaderName.ifBlank { matchingLocal?.artist ?: "" }
    val albumName = matchingLocal?.album ?: track.description
    val folderPath = matchingLocal?.filePath ?: track.url

    if (isFieldMatch(songTitle, query)) score += 100
    if (isFieldMatch(artistName, query)) score += 60
    if (isFieldMatch(albumName, query)) score += 30
    if (isFieldMatch(folderPath, query)) score += 10
    return score
}

fun calculatePlaylistTrackSearchScore(
    track: PlaylistTrackEntity,
    query: String,
    localTracks: List<LocalTrack> = emptyList()
): Int {
    if (query.isBlank()) return 0
    var score = 0
    val matchingLocal = localTracks.find {
        it.id.toString() == track.trackId ||
        it.uri == track.mediaUri ||
        (it.videoId != null && it.videoId == track.trackId)
    }

    val songTitle = track.title
    val artistName = track.artist.ifBlank { matchingLocal?.artist ?: "" }
    val albumName = matchingLocal?.album ?: ""
    val folderPath = matchingLocal?.filePath ?: track.mediaUri

    if (isFieldMatch(songTitle, query)) score += 100
    if (isFieldMatch(artistName, query)) score += 60
    if (isFieldMatch(albumName, query)) score += 30
    if (isFieldMatch(folderPath, query)) score += 10
    return score
}
