package com.nkapps.nkmuzik.ui.search

import com.nkapps.nkmuzik.data.model.OnlineSearchResultDto
import java.util.Locale

/**
 * Pure serialization codec and radio track interleaving helper for SearchViewModel disk caches.
 * Kept stateless so every transformation is directly unit-testable.
 */
internal object SearchCacheCodec {

    fun encodeDto(dto: OnlineSearchResultDto?): String {
        if (dto == null) return ""
        return "${dto.videoId}___PROP___${dto.title}___PROP___${dto.uploaderName}___PROP___${dto.durationString}___PROP___${dto.thumbnailUrl}___PROP___${dto.url}"
    }

    fun decodeDto(str: String): OnlineSearchResultDto? {
        if (str.isBlank()) return null
        val parts = str.split("___PROP___")
        if (parts.size >= 6) {
            return OnlineSearchResultDto(
                videoId = parts[0],
                title = parts[1],
                uploaderName = parts[2],
                durationString = parts[3],
                thumbnailUrl = parts[4],
                url = parts[5]
            )
        }
        return null
    }

    fun encodeMixDetailData(mix: MixDetailData?): String {
        if (mix == null) return ""
        val seedStr = encodeDto(mix.seedTrack)
        val tracksStr = mix.tracks.joinToString(":::TRACK:::") { encodeDto(it) }
        return "${mix.title}===FIELD===${mix.subtitle}===FIELD===${mix.thumbnailUrl}===FIELD===$seedStr===FIELD===$tracksStr"
    }

    fun decodeMixDetailData(raw: String): MixDetailData? {
        if (raw.isBlank()) return null
        val parts = raw.split("===FIELD===")
        if (parts.size >= 5) {
            val title = parts[0]
            val subtitle = parts[1]
            val thumbnailUrl = parts[2]
            val seedTrack = decodeDto(parts[3])
            val tracksRaw = parts[4]
            val tracks = if (tracksRaw.isBlank()) emptyList() else {
                tracksRaw.split(":::TRACK:::").mapNotNull { decodeDto(it) }
            }
            return MixDetailData(
                title = title,
                subtitle = subtitle,
                thumbnailUrl = thumbnailUrl,
                seedTrack = seedTrack,
                tracks = tracks
            )
        }
        return null
    }

    fun encodeYouTubeMixSections(sections: List<YouTubeMixSection>): String {
        return sections.joinToString("###SECTION###") { sec ->
            val seedStr = encodeDto(sec.seedTrack)
            val tracksStr = sec.tracks.joinToString(":::TRACK:::") { encodeDto(it) }
            "${sec.id}===FIELD===${sec.title}===FIELD===${sec.subtitle}===FIELD===${sec.thumbnailUrl}===FIELD===$seedStr===FIELD===$tracksStr"
        }
    }

    fun decodeYouTubeMixSections(raw: String): List<YouTubeMixSection> {
        if (raw.isBlank()) return emptyList()
        return raw.split("###SECTION###").mapNotNull { secStr ->
            val parts = secStr.split("===FIELD===")
            if (parts.size >= 6) {
                val id = parts[0]
                val title = parts[1]
                val subtitle = parts[2]
                val thumbnailUrl = parts[3]
                val seedTrack = decodeDto(parts[4])
                val tracksRaw = parts[5]
                val tracks = if (tracksRaw.isBlank()) emptyList() else {
                    tracksRaw.split(":::TRACK:::").mapNotNull { decodeDto(it) }
                }
                YouTubeMixSection(
                    id = id,
                    title = title,
                    subtitle = subtitle,
                    thumbnailUrl = thumbnailUrl,
                    seedTrack = seedTrack,
                    tracks = tracks
                )
            } else null
        }
    }

    fun encodeArtistMixItems(items: List<ArtistMixItem>): String {
        return items.joinToString("###ARTISTMIX###") { item ->
            val seedStr = encodeDto(item.seedTrack)
            val tracksStr = item.tracks.joinToString(":::TRACK:::") { encodeDto(it) }
            "${item.id}===FIELD===${item.artistName}===FIELD===${item.title}===FIELD===${item.thumbnailUrl}===FIELD===$seedStr===FIELD===$tracksStr"
        }
    }

    fun decodeArtistMixItems(raw: String): List<ArtistMixItem> {
        if (raw.isBlank()) return emptyList()
        return raw.split("###ARTISTMIX###").mapNotNull { itemStr ->
            val parts = itemStr.split("===FIELD===")
            if (parts.size >= 6) {
                val id = parts[0]
                val artistName = parts[1]
                val title = parts[2]
                val thumbnailUrl = parts[3]
                val seedTrack = decodeDto(parts[4]) ?: OnlineSearchResultDto(
                    videoId = "",
                    title = "",
                    uploaderName = "",
                    durationString = "",
                    thumbnailUrl = "",
                    url = ""
                )
                val tracksRaw = parts[5]
                val tracks = if (tracksRaw.isBlank()) emptyList() else {
                    tracksRaw.split(":::TRACK:::").mapNotNull { decodeDto(it) }
                }
                ArtistMixItem(
                    id = id,
                    artistName = artistName,
                    title = title,
                    thumbnailUrl = thumbnailUrl,
                    seedTrack = seedTrack,
                    tracks = tracks
                )
            } else null
        }
    }

    fun encodeMoodSectionsMap(map: Map<String, List<YouTubeMixSection>>): String {
        return map.entries.joinToString("###MOODGROUP###") { (mood, sections) ->
            val encodedSections = encodeYouTubeMixSections(sections)
            "$mood===MOODKEY===$encodedSections"
        }
    }

    fun decodeMoodSectionsMap(raw: String): Map<String, List<YouTubeMixSection>> {
        if (raw.isBlank()) return emptyMap()
        val result = mutableMapOf<String, List<YouTubeMixSection>>()
        raw.split("###MOODGROUP###").forEach { entryStr ->
            val parts = entryStr.split("===MOODKEY===")
            if (parts.size >= 2) {
                val mood = parts[0]
                val sections = decodeYouTubeMixSections(parts[1])
                if (mood.isNotBlank() && sections.isNotEmpty()) {
                    result[mood] = sections
                }
            }
        }
        return result
    }

    fun buildRadioTrackList(seedArtist: String, results: List<OnlineSearchResultDto>): List<OnlineSearchResultDto> {
        if (results.isEmpty()) return emptyList()
        val cleanSeed = seedArtist.trim().lowercase(Locale.ROOT)

        val (seedArtistTracks, otherTracks) = results.partition { track ->
            val uploader = track.uploaderName.trim().lowercase(Locale.ROOT)
            uploader.contains(cleanSeed) || cleanSeed.contains(uploader)
        }

        if (seedArtistTracks.isEmpty() || otherTracks.isEmpty()) {
            return results.distinctBy { it.videoId }.take(20)
        }

        val radioList = mutableListOf<OnlineSearchResultDto>()
        val seedIterator = seedArtistTracks.iterator()
        val otherIterator = otherTracks.iterator()

        while (seedIterator.hasNext() || otherIterator.hasNext()) {
            if (seedIterator.hasNext()) {
                radioList.add(seedIterator.next())
            }
            if (otherIterator.hasNext()) {
                radioList.add(otherIterator.next())
            }
            if (otherIterator.hasNext()) {
                radioList.add(otherIterator.next())
            }
        }

        return radioList.distinctBy { it.videoId }.take(20)
    }
}
