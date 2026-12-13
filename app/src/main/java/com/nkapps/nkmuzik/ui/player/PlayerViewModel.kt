package com.nkapps.nkmuzik.ui.player

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import com.nkapps.nkmuzik.data.model.LocalTrack
import com.nkapps.nkmuzik.data.model.OnlineSearchResultDto
import com.nkapps.nkmuzik.data.preferences.ThemePreferences
import com.nkapps.nkmuzik.data.repository.OnlineSearchRepository
import com.nkapps.nkmuzik.data.repository.PlaylistRepository
import com.nkapps.nkmuzik.player.AudioFxManager
import com.nkapps.nkmuzik.player.AudioFxState
import com.nkapps.nkmuzik.player.PlaybackService
import com.nkapps.nkmuzik.player.SleepTimerController
import com.nkapps.nkmuzik.player.SleepTimerMode
import com.nkapps.nkmuzik.utils.ArtworkUtils
import com.nkapps.nkmuzik.utils.MediaTitleParser
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

@HiltViewModel
class PlayerViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val playlistRepository: PlaylistRepository,
    private val searchRepository: OnlineSearchRepository,
    private val audioFxManager: AudioFxManager,
    private val sleepTimerController: SleepTimerController,
    private val themePreferences: ThemePreferences
) : ViewModel() {

    private var mediaController: MediaController? = null
    private val controllerFuture: ListenableFuture<MediaController>

    private val _currentPlayingTrack = MutableStateFlow<OnlineSearchResultDto?>(null)
    val currentPlayingTrack: StateFlow<OnlineSearchResultDto?> = _currentPlayingTrack.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _currentPosition = MutableStateFlow(0L)
    val currentPosition: StateFlow<Long> = _currentPosition.asStateFlow()

    private val _duration = MutableStateFlow(0L)
    val duration: StateFlow<Long> = _duration.asStateFlow()

    private val _isShuffleEnabled = MutableStateFlow(false)
    val isShuffleEnabled: StateFlow<Boolean> = _isShuffleEnabled.asStateFlow()

    private val _repeatMode = MutableStateFlow(Player.REPEAT_MODE_OFF)
    val repeatMode: StateFlow<Int> = _repeatMode.asStateFlow()

    private val _queueItems = MutableStateFlow<List<OnlineSearchResultDto>>(emptyList())
    val queueItems: StateFlow<List<OnlineSearchResultDto>> = _queueItems.asStateFlow()

    private val _currentQueueIndex = MutableStateFlow(0)
    val currentQueueIndex: StateFlow<Int> = _currentQueueIndex.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    val favorites: StateFlow<List<OnlineSearchResultDto>> = playlistRepository.getFavoriteTracks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val audioFxState: StateFlow<AudioFxState> = audioFxManager.fxState
    val sleepTimerMode: StateFlow<SleepTimerMode> = sleepTimerController.timerMode
    val sleepTimerFormatted: StateFlow<String?> = sleepTimerController.formattedRemainingTime
    val dynamicColor: StateFlow<Boolean> = themePreferences.dynamicColor
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(playing: Boolean) {
            _isPlaying.value = playing
            if (!playing) {
                saveLastPlayedTrackInfo()
            }
        }

        override fun onTimelineChanged(timeline: Timeline, reason: Int) {
            updateQueueFromController()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            updateQueueFromController()
            mediaItem?.let { item ->
                viewModelScope.launch(kotlinx.coroutines.Dispatchers.Default) {
                    val meta = item.mediaMetadata
                    val videoId = item.mediaId
                    val rawTitle = meta.title?.toString()
                    val rawArtist = meta.artist?.toString()
                    val parsed = MediaTitleParser.parse(rawTitle, rawArtist)
                    val title = parsed.title
                    val artist = parsed.artist
                    val rawArt = meta.artworkUri?.toString()
                    val existingArt = _currentPlayingTrack.value?.thumbnailUrl?.takeIf { it.isNotBlank() }
                    var resolvedArt = if (!rawArt.isNullOrBlank()) {
                        ArtworkUtils.getArtworkModel(context, rawArt, title, videoId).data.toString()
                    } else {
                        existingArt ?: if (videoId.isNotBlank()) ArtworkUtils.getDirectOnlineThumbnailUrl(videoId) else ""
                    }
                    if (resolvedArt.contains("ytimg.com") || resolvedArt.contains("youtube.com")) {
                        resolvedArt = resolvedArt
                            .replace("/hqdefault.", "/mqdefault.")
                            .replace("/sddefault.", "/mqdefault.")
                    }

                    val currentUri = item.localConfiguration?.uri?.toString() ?: ""
                    val dto = OnlineSearchResultDto(
                        videoId = videoId,
                        title = title,
                        uploaderName = artist,
                        durationString = "",
                        thumbnailUrl = resolvedArt,
                        url = currentUri
                    )
                    
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                        _currentPlayingTrack.value = dto
                        saveLastPlayedTrackInfo()
                    }
                }
            }
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            _isShuffleEnabled.value = shuffleModeEnabled
            updateQueueFromController()
        }

        override fun onRepeatModeChanged(mode: Int) {
            _repeatMode.value = mode
            updateQueueFromController()
        }

        override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
            Log.e("PlayerViewModel", "ExoPlayer error: ${error.errorCodeName} (${error.errorCode})", error)
            _toastMessage.value = "Oynatma hatası: ${error.errorCodeName}"
        }
    }

    init {
        val sessionToken = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        controllerFuture = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture.addListener({
            try {
                val controller = controllerFuture.get()
                mediaController = controller
                controller.addListener(playerListener)
                _isShuffleEnabled.value = controller.shuffleModeEnabled
                _repeatMode.value = controller.repeatMode
                updateQueueFromController()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }, MoreExecutors.directExecutor())

        viewModelScope.launch {
            while (true) {
                mediaController?.let { controller ->
                    if (controller.isPlaying) {
                        _currentPosition.value = controller.currentPosition
                        _duration.value = controller.duration.coerceAtLeast(0L)
                        _isPlaying.value = true
                    } else {
                        _isPlaying.value = controller.playbackState == Player.STATE_BUFFERING || controller.isPlaying
                    }
                }
                delay(200)
            }
        }

        viewModelScope.launch {
            themePreferences.lastPlayedTrack.firstOrNull()?.let { restored ->
                if (_currentPlayingTrack.value == null && restored.trackId.isNotBlank()) {
                    val parsed = MediaTitleParser.parse(restored.title, restored.artist)
                    val dto = OnlineSearchResultDto(
                        videoId = restored.trackId,
                        title = parsed.title,
                        uploaderName = parsed.artist,
                        durationString = "",
                        thumbnailUrl = restored.artworkUri,
                        url = restored.contentUri
                    )
                    _currentPlayingTrack.value = dto
                    _currentPosition.value = restored.position
                }
            }
        }
    }

    fun updateQueueFromController() {
        val controller = mediaController ?: return
        val count = controller.mediaItemCount
        
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.Default) {
            val items = mutableListOf<OnlineSearchResultDto>()
            for (i in 0 until count) {
                val item = controller.getMediaItemAt(i)
                val meta = item.mediaMetadata
                val videoId = item.mediaId
                val rawTitle = meta.title?.toString()
                val rawArtist = meta.artist?.toString()
                val parsed = MediaTitleParser.parse(rawTitle, rawArtist)
                val title = parsed.title
                val artist = parsed.artist
                val rawArt = meta.artworkUri?.toString()
                var resolvedArt = ArtworkUtils.getArtworkModel(context, rawArt, title, videoId).data.toString()
                if (resolvedArt.contains("ytimg.com") || resolvedArt.contains("youtube.com")) {
                    resolvedArt = resolvedArt
                        .replace("/hqdefault.", "/mqdefault.")
                        .replace("/sddefault.", "/mqdefault.")
                }

                val dto = OnlineSearchResultDto(
                    videoId = videoId,
                    title = title,
                    uploaderName = artist,
                    durationString = "",
                    thumbnailUrl = resolvedArt,
                    url = item.localConfiguration?.uri?.toString() ?: ""
                )
                items.add(dto)
            }
            
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                _queueItems.value = items
                _currentQueueIndex.value = controller.currentMediaItemIndex
            }
        }
    }

    fun playLocalTrack(localTrack: LocalTrack) {
        val mediaUri = getValidMediaUri(localTrack.uri, localTrack.filePath)
        val mimeType = inferMimeType(localTrack.uri, localTrack.filePath)
        val mediaItem = MediaItem.Builder()
            .setUri(mediaUri)
            .setMediaId(localTrack.id.toString())
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(localTrack.title)
                    .setArtist(localTrack.artist)
                    .setArtworkUri(ArtworkUtils.parseArtworkUri(localTrack.artworkUri))
                    .build()
            ).apply {
                if (mimeType != null) setMimeType(mimeType)
            }
            .build()

        mediaController?.let { controller ->
            controller.setMediaItem(mediaItem)
            controller.prepare()
            controller.play()
        }
    }

    fun playLocalQueue(tracks: List<LocalTrack>, startIndex: Int) {
        if (tracks.isEmpty()) return
        val mediaItems = tracks.map { track ->
            val mediaUri = getValidMediaUri(track.uri, track.filePath)
            val mimeType = inferMimeType(track.uri, track.filePath)
            MediaItem.Builder()
                .setUri(mediaUri)
                .setMediaId(track.id.toString())
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(track.title)
                        .setArtist(track.artist)
                        .setArtworkUri(ArtworkUtils.parseArtworkUri(track.artworkUri))
                        .build()
                ).apply {
                    if (mimeType != null) setMimeType(mimeType)
                }
                .build()
        }
        mediaController?.let { controller ->
            controller.setMediaItems(mediaItems, startIndex.coerceIn(0, tracks.size - 1), 0L)
            controller.prepare()
            controller.play()
        }
    }

    fun playStreamQueue(results: List<OnlineSearchResultDto>, startIndex: Int) {
        if (results.isEmpty()) return
        val targetIndex = startIndex.coerceIn(0, results.size - 1)
        viewModelScope.launch {
            val mediaItems = mutableListOf<MediaItem>()
            for ((idx, track) in results.withIndex()) {
                val isLocal = track.url.startsWith("content://") || track.url.startsWith("file://") || track.url.startsWith("/")
                val audioUrl = if (isLocal) {
                    track.url
                } else if (idx == targetIndex) {
                    val streamRes = searchRepository.getAudioStreamUrl(track.videoId)
                    streamRes.getOrNull()?.audioUrl ?: track.url
                } else {
                    track.url
                }
                mediaItems.add(buildMediaItemForTrackFast(track, audioUrl))
            }
            mediaController?.let { controller ->
                controller.setMediaItems(mediaItems, targetIndex, 0L)
                controller.prepare()
                controller.play()
            }
        }
    }

    private fun buildMediaItemForTrackFast(track: OnlineSearchResultDto, resolvedAudioUrl: String): MediaItem {
        val parsed = MediaTitleParser.parse(track.title, track.uploaderName)
        val validUri = getValidMediaUri(resolvedAudioUrl.ifBlank { track.url }, null)
        val mimeType = inferMimeType(resolvedAudioUrl.ifBlank { track.url }, null)

        val builder = MediaItem.Builder()
            .setUri(validUri)
            .setMediaId(track.videoId)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(parsed.title)
                    .setArtist(parsed.artist)
                    .setArtworkUri(ArtworkUtils.parseArtworkUri(track.thumbnailUrl))
                    .build()
            )
        if (mimeType != null) {
            builder.setMimeType(mimeType)
        }
        return builder.build()
    }

    fun togglePlayPause() {
        mediaController?.let { controller ->
            if (controller.isPlaying) {
                controller.pause()
            } else {
                if (controller.playbackState == Player.STATE_ENDED) {
                    controller.seekTo(0, 0)
                }
                controller.play()
            }
        }
    }

    fun skipToNext() {
        mediaController?.let { controller ->
            if (controller.hasNextMediaItem()) {
                controller.seekToNextMediaItem()
            }
        }
    }

    fun skipToPrevious() {
        mediaController?.let { controller ->
            if (controller.currentPosition > 3000) {
                controller.seekTo(0)
            } else if (controller.hasPreviousMediaItem()) {
                controller.seekToPreviousMediaItem()
            } else {
                controller.seekTo(0)
            }
        }
    }

    fun seekTo(positionMs: Long) {
        mediaController?.seekTo(positionMs)
    }

    fun seekToPercent(percent: Float) {
        val pos = (duration.value * percent).toLong()
        seekTo(pos)
    }

    fun toggleShuffle() {
        mediaController?.let { controller ->
            val nextState = !controller.shuffleModeEnabled
            controller.shuffleModeEnabled = nextState
            _isShuffleEnabled.value = nextState
        }
    }

    fun toggleRepeat() {
        mediaController?.let { controller ->
            val nextMode = (controller.repeatMode + 1) % 3
            controller.repeatMode = nextMode
            _repeatMode.value = nextMode
        }
    }

    fun playTrackFromQueue(index: Int) {
        mediaController?.let { controller ->
            if (index in 0 until controller.mediaItemCount) {
                controller.seekTo(index, 0L)
                controller.prepare()
                controller.play()
            }
        }
    }

    fun removeFromQueue(index: Int) {
        mediaController?.let { controller ->
            if (index in 0 until controller.mediaItemCount) {
                controller.removeMediaItem(index)
                updateQueueFromController()
            }
        }
    }

    fun isFavorite(track: OnlineSearchResultDto): Boolean {
        return favorites.value.any { it.videoId == track.videoId || (it.url.isNotBlank() && it.url == track.url) }
    }

    fun toggleFavorite(track: OnlineSearchResultDto) {
        viewModelScope.launch {
            playlistRepository.toggleFavorite(track)
        }
    }

    fun saveLastPlayedTrackInfo() {
        val track = _currentPlayingTrack.value ?: return
        val pos = mediaController?.currentPosition?.coerceAtLeast(0L) ?: _currentPosition.value
        viewModelScope.launch {
            themePreferences.saveLastPlayedTrack(
                trackId = track.videoId,
                title = track.title,
                artist = track.uploaderName,
                artworkUri = track.thumbnailUrl,
                contentUri = track.url,
                position = pos
            )
        }
    }

    fun startSleepTimer(minutes: Int) {
        sleepTimerController.startTimer(minutes) {
            mediaController?.pause()
            _isPlaying.value = false
            _toastMessage.value = "Uyku Zamanlayıcısı: Müzik durduruldu."
        }
        _toastMessage.value = "$minutes dakika sonra uyku zamanlayıcı çalışacak"
    }

    fun setSleepTimerEndOfTrack() {
        sleepTimerController.setEndOfTrackMode {
            mediaController?.pause()
            _isPlaying.value = false
            _toastMessage.value = "Uyku Zamanlayıcısı: Şarkı sonunda müzik durduruldu."
        }
        _toastMessage.value = "Şarkı sonunda müzik durdurulacak"
    }

    fun cancelSleepTimer() {
        sleepTimerController.cancelTimer()
        _toastMessage.value = "Uyku zamanlayıcı iptal edildi"
    }

    fun setEqualizerEnabled(enabled: Boolean) = audioFxManager.setEqualizerEnabled(enabled)
    fun selectEqualizerPreset(presetIndex: Int) = audioFxManager.selectPreset(presetIndex)
    fun setEqualizerBandLevel(bandIndex: Short, levelMilliBel: Short) = audioFxManager.setBandLevel(bandIndex, levelMilliBel)
    fun setBassBoostEnabled(enabled: Boolean) = audioFxManager.setBassBoostEnabled(enabled)
    fun setBassBoostStrength(strength: Short) = audioFxManager.setBassBoostStrength(strength)

    fun clearToastMessage() {
        _toastMessage.value = null
    }

    private fun getValidMediaUri(uriString: String, filePath: String? = null): Uri {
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

    private fun inferMimeType(uriString: String, filePath: String? = null): String? {
        val target = (filePath ?: uriString).lowercase()
        val lowerUrl = uriString.lowercase()

        return when {
            lowerUrl.contains("mime=audio%2fwebm") || lowerUrl.contains("mime=audio/webm") || target.endsWith(".webm") -> MimeTypes.AUDIO_WEBM
            lowerUrl.contains("mime=audio%2fmpeg") || lowerUrl.contains("mime=audio/mp3") || target.endsWith(".mp3") -> MimeTypes.AUDIO_MPEG
            lowerUrl.contains("mime=audio%2fmp4") || lowerUrl.contains("mime=audio/mp4") || target.endsWith(".m4a") || target.endsWith(".mp4") -> MimeTypes.AUDIO_MP4
            target.endsWith(".ogg") || target.endsWith(".opus") -> MimeTypes.AUDIO_OGG
            target.endsWith(".aac") -> MimeTypes.AUDIO_AAC
            target.endsWith(".flac") -> MimeTypes.AUDIO_FLAC
            target.endsWith(".wav") -> MimeTypes.AUDIO_WAV
            uriString.startsWith("http://") || uriString.startsWith("https://") -> MimeTypes.AUDIO_MP4
            else -> null
        }
    }
}

