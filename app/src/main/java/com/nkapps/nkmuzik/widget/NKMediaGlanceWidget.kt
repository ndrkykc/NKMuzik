package com.nkapps.nkmuzik.widget

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.palette.graphics.Palette
import coil.imageLoader
import coil.request.ImageRequest
import com.google.common.util.concurrent.ListenableFuture
import com.nkapps.nkmuzik.MainActivity
import com.nkapps.nkmuzik.R
import com.nkapps.nkmuzik.data.preferences.ThemePreferences
import com.nkapps.nkmuzik.player.PlaybackService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class NKMediaGlanceWidget : GlanceAppWidget() {

    override val stateDefinition: GlanceStateDefinition<Preferences> = PreferencesGlanceStateDefinition

    data class CachedWidgetArtwork(
        val bitmap: Bitmap,
        val paletteColorInt: Int?
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val prefs = ThemePreferences(context)
        val fallbackTrack = PlaybackService.currentTrackInfo ?: try {
            prefs.lastPlayedTrack.firstOrNull()
        } catch (_: Exception) {
            null
        }
        val fallbackIsPlaying = PlaybackService.isCurrentlyPlaying

        // Ensure initial artwork is decoded and cached before first composition
        preloadArtwork(context, fallbackTrack?.artworkUri)

        provideContent {
            val glancePrefs = currentState<Preferences>()
            // Observe revision so every explicit update forces recomposition even while Glance session is alive
            @Suppress("UNUSED_VARIABLE")
            val rev = glancePrefs[KEY_REVISION] ?: 0

            val title = glancePrefs[KEY_TITLE]?.ifBlank { null }
                ?: fallbackTrack?.title?.ifBlank { null }
                ?: context.getString(R.string.app_name)
            val artist = glancePrefs[KEY_ARTIST]?.ifBlank { null }
                ?: fallbackTrack?.artist?.ifBlank { null }
                ?: ""
            val artworkUri = glancePrefs[KEY_ARTWORK_URI]?.ifBlank { null }
                ?: fallbackTrack?.artworkUri?.ifBlank { null }
            val isPlaying = glancePrefs[KEY_IS_PLAYING] ?: fallbackIsPlaying

            val cachedArt = artworkUri?.let { getCachedArtwork(it) }

            GlanceTheme {
                WidgetContent(
                    context = context,
                    title = title,
                    artist = artist,
                    artworkBitmap = cachedArt?.bitmap,
                    coverPaletteColorInt = cachedArt?.paletteColorInt,
                    isPlaying = isPlaying
                )
            }
        }
    }

    @Composable
    private fun WidgetContent(
        context: Context,
        title: String,
        artist: String,
        artworkBitmap: Bitmap?,
        coverPaletteColorInt: Int?,
        isPlaying: Boolean
    ) {
        val appName = context.getString(R.string.app_name)
        val widgetBgColor = if (coverPaletteColorInt != null && coverPaletteColorInt != 0) {
            androidx.compose.ui.graphics.Color(coverPaletteColorInt)
        } else {
            androidx.compose.ui.graphics.Color(0xFF231B18)
        }

        val isLightBg = if (coverPaletteColorInt != null && coverPaletteColorInt != 0) {
            ColorUtils.calculateLuminance(coverPaletteColorInt) > 0.55
        } else {
            false
        }

        val primaryTextColor = if (isLightBg) {
            androidx.glance.color.ColorProvider(
                day = androidx.compose.ui.graphics.Color.Black,
                night = androidx.compose.ui.graphics.Color.Black
            )
        } else {
            androidx.glance.color.ColorProvider(
                day = androidx.compose.ui.graphics.Color.White,
                night = androidx.compose.ui.graphics.Color.White
            )
        }

        val iconTint = ColorFilter.tint(primaryTextColor)
        val playPauseIconRes = if (isPlaying) R.drawable.ic_widget_pause_flat else R.drawable.ic_widget_play_flat
        val displayHeader = if (artist.isNotBlank() && title != appName) {
            "$title – $artist"
        } else {
            title
        }

        val barHeight = 80.dp

        Box(
            modifier = GlanceModifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .height(barHeight)
                    .appWidgetBackground()
                    .background(widgetBgColor)
                    .cornerRadius(20.dp)
                    .padding(0.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .padding(0.dp),
                    horizontalAlignment = Alignment.Start,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (artworkBitmap != null) {
                        Image(
                            provider = ImageProvider(artworkBitmap),
                            contentDescription = title,
                            contentScale = ContentScale.Crop,
                            modifier = GlanceModifier
                                .size(barHeight)
                                .padding(0.dp)
                                .clickable(actionStartActivity<MainActivity>())
                        )
                    } else {
                        Box(
                            modifier = GlanceModifier
                                .size(barHeight)
                                .padding(0.dp)
                                .background(GlanceTheme.colors.primaryContainer)
                                .clickable(actionStartActivity<MainActivity>()),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                provider = ImageProvider(R.mipmap.ic_launcher),
                                contentDescription = appName,
                                modifier = GlanceModifier.size(44.dp)
                            )
                        }
                    }

                    Column(
                        modifier = GlanceModifier
                            .defaultWeight()
                            .fillMaxHeight()
                            .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = displayHeader,
                            style = TextStyle(
                                color = primaryTextColor,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            maxLines = 1,
                            modifier = GlanceModifier.clickable(actionStartActivity<MainActivity>())
                        )

                        Spacer(modifier = GlanceModifier.defaultWeight())

                        Row(
                            modifier = GlanceModifier
                                .fillMaxWidth()
                                .padding(bottom = 0.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Image(
                                provider = ImageProvider(R.drawable.ic_widget_previous),
                                contentDescription = context.getString(R.string.widget_previous),
                                colorFilter = iconTint,
                                modifier = GlanceModifier
                                    .size(36.dp)
                                    .clickable(
                                        actionRunCallback<MediaWidgetActionCallback>(
                                            actionParametersOf(MediaWidgetActionCallback.KEY_ACTION to PlaybackService.ACTION_PREVIOUS)
                                        )
                                    )
                            )

                            Spacer(modifier = GlanceModifier.width(18.dp))

                            Image(
                                provider = ImageProvider(playPauseIconRes),
                                contentDescription = context.getString(R.string.widget_play_pause),
                                colorFilter = iconTint,
                                modifier = GlanceModifier
                                    .size(38.dp)
                                    .clickable(
                                        actionRunCallback<MediaWidgetActionCallback>(
                                            actionParametersOf(MediaWidgetActionCallback.KEY_ACTION to PlaybackService.ACTION_PLAY_PAUSE)
                                        )
                                    )
                            )

                            Spacer(modifier = GlanceModifier.width(18.dp))

                            Image(
                                provider = ImageProvider(R.drawable.ic_widget_next),
                                contentDescription = context.getString(R.string.widget_next),
                                colorFilter = iconTint,
                                modifier = GlanceModifier
                                    .size(36.dp)
                                    .clickable(
                                        actionRunCallback<MediaWidgetActionCallback>(
                                            actionParametersOf(MediaWidgetActionCallback.KEY_ACTION to PlaybackService.ACTION_NEXT)
                                        )
                                    )
                            )
                        }
                    }
                }
            }
        }
    }

    companion object {
        val KEY_REVISION = intPreferencesKey("glance_widget_revision")
        val KEY_TITLE = stringPreferencesKey("glance_widget_title")
        val KEY_ARTIST = stringPreferencesKey("glance_widget_artist")
        val KEY_ARTWORK_URI = stringPreferencesKey("glance_widget_artwork_uri")
        val KEY_IS_PLAYING = booleanPreferencesKey("glance_widget_is_playing")

        private val artworkCache = LruCache<String, CachedWidgetArtwork>(8)

        fun getCachedArtwork(artworkUri: String): CachedWidgetArtwork? {
            return synchronized(artworkCache) { artworkCache.get(artworkUri) }
        }

        private fun drawableToBitmap(drawable: android.graphics.drawable.Drawable): Bitmap? {
            if (drawable is BitmapDrawable && drawable.bitmap != null) {
                return drawable.bitmap
            }
            return try {
                val w = if (drawable.intrinsicWidth > 0) drawable.intrinsicWidth.coerceAtMost(256) else 256
                val h = if (drawable.intrinsicHeight > 0) drawable.intrinsicHeight.coerceAtMost(256) else 256
                val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                val canvas = android.graphics.Canvas(bmp)
                drawable.setBounds(0, 0, canvas.width, canvas.height)
                drawable.draw(canvas)
                bmp
            } catch (_: Exception) {
                null
            }
        }

        /**
         * Decodes and caches a downsampled 256x256 square bitmap + dominant palette color
         * so RemoteViews memory stays small and live Glance sessions update instantly.
         */
        suspend fun preloadArtwork(context: Context, artworkUri: String?): CachedWidgetArtwork? {
            val cleanUri = artworkUri?.trim()
            if (cleanUri.isNullOrBlank()) return null

            getCachedArtwork(cleanUri)?.let { return it }

            return withContext(Dispatchers.IO) {
                try {
                    val request = ImageRequest.Builder(context)
                        .data(cleanUri)
                        .size(256, 256)
                        .scale(coil.size.Scale.FILL)
                        .allowHardware(false)
                        .build()
                    val drawable = context.imageLoader.execute(request).drawable
                    val rawBmp = drawable?.let { drawableToBitmap(it) } ?: return@withContext null
                    val squareBmp = if (rawBmp.width > 0 && rawBmp.height > 0 && rawBmp.width != rawBmp.height) {
                        val minDim = minOf(rawBmp.width, rawBmp.height)
                        val x = (rawBmp.width - minDim) / 2
                        val y = (rawBmp.height - minDim) / 2
                        Bitmap.createBitmap(rawBmp, x, y, minDim, minDim)
                    } else {
                        rawBmp
                    }

                    val paletteColorInt: Int? = try {
                        val palette = Palette.from(squareBmp).generate()
                        val swatch = palette.darkVibrantSwatch
                            ?: palette.dominantSwatch
                            ?: palette.mutedSwatch
                            ?: palette.vibrantSwatch
                        val rgb = swatch?.rgb ?: palette.getDarkVibrantColor(palette.getDominantColor(0))
                        if (rgb != 0) rgb else null
                    } catch (_: Exception) {
                        null
                    }

                    val cached = CachedWidgetArtwork(squareBmp, paletteColorInt)
                    synchronized(artworkCache) {
                        artworkCache.put(cleanUri, cached)
                    }
                    cached
                } catch (_: Exception) {
                    null
                }
            }
        }
    }
}

private suspend fun <T> ListenableFuture<T>.awaitFuture(): T {
    return suspendCancellableCoroutine { continuation ->
        addListener({
            try {
                continuation.resume(get())
            } catch (e: Exception) {
                continuation.resumeWithException(e)
            }
        }, Runnable::run)
    }
}

class MediaWidgetActionCallback : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val action = parameters[KEY_ACTION] ?: return
        var controller: MediaController? = null
        try {
            val sessionToken = SessionToken(context, ComponentName(context, PlaybackService::class.java))
            controller = withTimeoutOrNull(4000L) {
                MediaController.Builder(context, sessionToken).buildAsync().awaitFuture()
            }

            if (controller == null) {
                launchMainActivityFallback(context)
                return
            }

            when (action) {
                PlaybackService.ACTION_PLAY_PAUSE -> {
                    val wasPlaying = controller.isPlaying
                    if (wasPlaying) {
                        controller.pause()
                        PlaybackService.isCurrentlyPlaying = false
                        pushImmediatePlayingState(context, glanceId, isPlaying = false)
                    } else {
                        if (controller.mediaItemCount == 0) {
                            val restored = tryRestoreLastPlayedTrack(context, controller)
                            if (!restored) {
                                launchMainActivityFallback(context)
                                return
                            }
                        } else if (controller.playbackState == Player.STATE_ENDED) {
                            controller.seekTo(0, 0)
                        }
                        controller.play()
                        PlaybackService.isCurrentlyPlaying = true
                        pushImmediatePlayingState(context, glanceId, isPlaying = true)
                    }
                }
                PlaybackService.ACTION_NEXT -> {
                    if (controller.hasNextMediaItem()) {
                        controller.seekToNextMediaItem()
                        controller.play()
                        PlaybackService.isCurrentlyPlaying = true
                        pushImmediatePlayingState(context, glanceId, isPlaying = true)
                    } else if (controller.mediaItemCount == 0) {
                        launchMainActivityFallback(context)
                    }
                }
                PlaybackService.ACTION_PREVIOUS -> {
                    if (controller.hasPreviousMediaItem()) {
                        controller.seekToPreviousMediaItem()
                        controller.play()
                        PlaybackService.isCurrentlyPlaying = true
                        pushImmediatePlayingState(context, glanceId, isPlaying = true)
                    } else if (controller.mediaItemCount == 0) {
                        launchMainActivityFallback(context)
                    }
                }
            }
        } catch (_: Exception) {
            launchMainActivityFallback(context)
        } finally {
            try {
                controller?.release()
            } catch (_: Exception) {}
        }
    }

    private suspend fun tryRestoreLastPlayedTrack(
        context: Context,
        controller: MediaController
    ): Boolean {
        val lastTrack = try {
            ThemePreferences(context).lastPlayedTrack.firstOrNull()
        } catch (_: Exception) {
            null
        } ?: return false

        val contentUri = lastTrack.contentUri.trim()
        val isDirectlyPlayableLocal = contentUri.startsWith("content://") ||
            contentUri.startsWith("file://") ||
            contentUri.startsWith("/")
        if (!isDirectlyPlayableLocal) {
            return false
        }

        val mediaUri = if (contentUri.startsWith("/")) Uri.fromFile(java.io.File(contentUri)) else Uri.parse(contentUri)
        val metadata = MediaMetadata.Builder()
            .setTitle(lastTrack.title)
            .setArtist(lastTrack.artist)
            .apply {
                if (lastTrack.artworkUri.isNotBlank()) {
                    setArtworkUri(Uri.parse(lastTrack.artworkUri))
                }
            }
            .build()
        val mediaItem = MediaItem.Builder()
            .setMediaId(lastTrack.trackId)
            .setUri(mediaUri)
            .setMediaMetadata(metadata)
            .build()

        controller.setMediaItem(mediaItem, lastTrack.position.coerceAtLeast(0L))
        controller.prepare()
        return true
    }

    private suspend fun pushImmediatePlayingState(
        context: Context,
        glanceId: GlanceId,
        isPlaying: Boolean
    ) {
        updateAppWidgetState(context, glanceId) { prefs ->
            prefs[NKMediaGlanceWidget.KEY_IS_PLAYING] = isPlaying
            prefs[NKMediaGlanceWidget.KEY_REVISION] = (prefs[NKMediaGlanceWidget.KEY_REVISION] ?: 0) + 1
        }
        NKMediaGlanceWidget().update(context, glanceId)
    }

    private fun launchMainActivityFallback(context: Context) {
        try {
            val launchIntent = Intent(context, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            context.startActivity(launchIntent)
        } catch (_: Exception) {}
    }

    companion object {
        val KEY_ACTION = ActionParameters.Key<String>("action")
    }
}

class NKMediaGlanceWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = NKMediaGlanceWidget()
}
