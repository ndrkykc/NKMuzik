package com.nkapps.nkmuzik.widget

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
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
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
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
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.palette.graphics.Palette
import com.google.common.util.concurrent.ListenableFuture
import coil.imageLoader
import coil.request.ImageRequest
import com.nkapps.nkmuzik.MainActivity
import com.nkapps.nkmuzik.R
import com.nkapps.nkmuzik.data.preferences.LastPlayedTrackInfo
import com.nkapps.nkmuzik.data.preferences.ThemePreferences
import com.nkapps.nkmuzik.player.PlaybackService
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class NKMediaGlanceWidget : GlanceAppWidget() {

    override val stateDefinition: GlanceStateDefinition<Preferences> = PreferencesGlanceStateDefinition

    private fun drawableToBitmap(drawable: android.graphics.drawable.Drawable): Bitmap? {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return drawable.bitmap
        }
        return try {
            val w = if (drawable.intrinsicWidth > 0) drawable.intrinsicWidth else 320
            val h = if (drawable.intrinsicHeight > 0) drawable.intrinsicHeight else 320
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(bmp)
            drawable.setBounds(0, 0, canvas.width, canvas.height)
            drawable.draw(canvas)
            bmp
        } catch (_: Exception) {
            null
        }
    }

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val prefs = ThemePreferences(context)
        val trackInfo = PlaybackService.currentTrackInfo ?: try {
            prefs.lastPlayedTrack.firstOrNull()
        } catch (_: Exception) {
            null
        }

        val artworkBitmap: Bitmap? = if (!trackInfo?.artworkUri.isNullOrBlank()) {
            try {
                val request = ImageRequest.Builder(context)
                    .data(trackInfo?.artworkUri)
                    .size(320, 320)
                    .scale(coil.size.Scale.FILL)
                    .allowHardware(false)
                    .build()
                val drawable = context.imageLoader.execute(request).drawable
                val rawBmp = drawable?.let { drawableToBitmap(it) }
                if (rawBmp != null && rawBmp.width > 0 && rawBmp.height > 0) {
                    val minDim = Math.min(rawBmp.width, rawBmp.height)
                    val x = (rawBmp.width - minDim) / 2
                    val y = (rawBmp.height - minDim) / 2
                    Bitmap.createBitmap(rawBmp, x, y, minDim, minDim)
                } else {
                    rawBmp
                }
            } catch (_: Exception) {
                null
            }
        } else {
            null
        }

        val coverPaletteColorInt: Int? = artworkBitmap?.let { bmp ->
            try {
                val palette = Palette.from(bmp).generate()
                val swatch = palette.darkVibrantSwatch
                    ?: palette.dominantSwatch
                    ?: palette.mutedSwatch
                    ?: palette.vibrantSwatch
                swatch?.rgb ?: palette.getDarkVibrantColor(palette.getDominantColor(0))
            } catch (_: Exception) {
                null
            }
        }

        val isPlaying = if (PlaybackService.isCurrentlyPlaying) {
            true
        } else {
            try {
                prefs.isPlayingState.firstOrNull() ?: false
            } catch (_: Exception) {
                false
            }
        }

        provideContent {
            val glancePrefs = currentState<Preferences>()
            val _rev = glancePrefs[KEY_REVISION] ?: 0

            GlanceTheme {
                WidgetContent(context, trackInfo, artworkBitmap, coverPaletteColorInt, isPlaying)
            }
        }
    }

    @Composable
    private fun WidgetContent(
        context: Context,
        trackInfo: LastPlayedTrackInfo?,
        artworkBitmap: Bitmap?,
        coverPaletteColorInt: Int?,
        isPlaying: Boolean
    ) {
        val title = trackInfo?.title?.ifBlank { "NK Müzik" } ?: "NK Müzik"
        val artist = trackInfo?.artist?.ifBlank { "Müzik Çalar" } ?: "Müzik Çalar"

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
            androidx.glance.color.ColorProvider(day = androidx.compose.ui.graphics.Color.Black, night = androidx.compose.ui.graphics.Color.Black)
        } else {
            androidx.glance.color.ColorProvider(day = androidx.compose.ui.graphics.Color.White, night = androidx.compose.ui.graphics.Color.White)
        }

        val playPauseIconRes = if (isPlaying) R.drawable.ic_widget_pause_flat else R.drawable.ic_widget_play_flat

        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(widgetBgColor)
                .cornerRadius(18.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = GlanceModifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (artworkBitmap != null) {
                    Image(
                        provider = ImageProvider(artworkBitmap),
                        contentDescription = "Cover Artwork",
                        contentScale = ContentScale.Crop,
                        modifier = GlanceModifier
                            .fillMaxHeight()
                            .width(88.dp)
                            .clickable(actionStartActivity<MainActivity>())
                    )
                } else {
                    Box(
                        modifier = GlanceModifier
                            .fillMaxHeight()
                            .width(88.dp)
                            .background(GlanceTheme.colors.primaryContainer)
                            .clickable(actionStartActivity<MainActivity>()),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            provider = ImageProvider(R.mipmap.ic_launcher),
                            contentDescription = "App Icon",
                            modifier = GlanceModifier.size(48.dp)
                        )
                    }
                }

                Column(
                    modifier = GlanceModifier
                        .defaultWeight()
                        .fillMaxHeight()
                        .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = if (artist.isNotBlank() && artist != "Müzik Çalar" && title != "NK Müzik") "$title – $artist" else title,
                        style = TextStyle(
                            color = primaryTextColor,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1,
                        modifier = GlanceModifier.clickable(actionStartActivity<MainActivity>())
                    )

                    Spacer(modifier = GlanceModifier.defaultWeight())

                    Row(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .padding(bottom = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            provider = ImageProvider(R.drawable.ic_widget_previous),
                            contentDescription = "Önceki",
                            modifier = GlanceModifier
                                .size(42.dp)
                                .clickable(
                                    actionRunCallback<MediaWidgetActionCallback>(
                                        actionParametersOf(MediaWidgetActionCallback.KEY_ACTION to PlaybackService.ACTION_PREVIOUS)
                                    )
                                )
                        )

                        Spacer(modifier = GlanceModifier.width(12.dp))

                        Image(
                            provider = ImageProvider(playPauseIconRes),
                            contentDescription = if (isPlaying) "Durdur" else "Oynat",
                            modifier = GlanceModifier
                                .size(42.dp)
                                .clickable(
                                    actionRunCallback<MediaWidgetActionCallback>(
                                        actionParametersOf(MediaWidgetActionCallback.KEY_ACTION to PlaybackService.ACTION_PLAY_PAUSE)
                                    )
                                )
                        )

                        Spacer(modifier = GlanceModifier.width(12.dp))

                        Image(
                            provider = ImageProvider(R.drawable.ic_widget_next),
                            contentDescription = "Sonraki",
                            modifier = GlanceModifier
                                .size(42.dp)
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

    companion object {
        val KEY_REVISION = intPreferencesKey("glance_widget_revision")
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
        try {
            val sessionToken = SessionToken(context, ComponentName(context, PlaybackService::class.java))
            val controller = MediaController.Builder(context, sessionToken).buildAsync().awaitFuture()
            when (action) {
                PlaybackService.ACTION_PLAY_PAUSE -> {
                    val wasPlaying = controller.isPlaying
                    if (wasPlaying) {
                        controller.pause()
                    } else {
                        if (controller.playbackState == Player.STATE_ENDED) {
                            controller.seekTo(0, 0)
                        }
                        controller.play()
                    }
                    // Widget UI gecikmesini engellemek için anlık state'i force et ve revizyon numarasını artırarak redraw zorla
                    PlaybackService.isCurrentlyPlaying = !wasPlaying
                    androidx.glance.appwidget.state.updateAppWidgetState(context, glanceId) { prefs ->
                        prefs[NKMediaGlanceWidget.KEY_REVISION] = (prefs[NKMediaGlanceWidget.KEY_REVISION] ?: 0) + 1
                    }
                    NKMediaGlanceWidget().update(context, glanceId)
                }
                PlaybackService.ACTION_NEXT -> {
                    if (controller.hasNextMediaItem()) {
                        controller.seekToNextMediaItem()
                    }
                    PlaybackService.isCurrentlyPlaying = true
                    androidx.glance.appwidget.state.updateAppWidgetState(context, glanceId) { prefs ->
                        prefs[NKMediaGlanceWidget.KEY_REVISION] = (prefs[NKMediaGlanceWidget.KEY_REVISION] ?: 0) + 1
                    }
                    NKMediaGlanceWidget().update(context, glanceId)
                }
                PlaybackService.ACTION_PREVIOUS -> {
                    if (controller.hasPreviousMediaItem()) {
                        controller.seekToPreviousMediaItem()
                    }
                    PlaybackService.isCurrentlyPlaying = true
                    androidx.glance.appwidget.state.updateAppWidgetState(context, glanceId) { prefs ->
                        prefs[NKMediaGlanceWidget.KEY_REVISION] = (prefs[NKMediaGlanceWidget.KEY_REVISION] ?: 0) + 1
                    }
                    NKMediaGlanceWidget().update(context, glanceId)
                }
            }
            controller.release()
        } catch (_: Exception) {
            val intent = Intent(context, PlaybackService::class.java).apply {
                this.action = action
            }
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            } catch (_: Exception) {}
        }
    }

    companion object {
        val KEY_ACTION = ActionParameters.Key<String>("action")
    }
}

class NKMediaGlanceWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = NKMediaGlanceWidget()

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action ?: return
        if (action == PlaybackService.ACTION_PLAY_PAUSE ||
            action == PlaybackService.ACTION_NEXT ||
            action == PlaybackService.ACTION_PREVIOUS ||
            action == PlaybackService.ACTION_FAVORITE) {
            val serviceIntent = Intent(context, PlaybackService::class.java).apply {
                this.action = action
            }
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    try {
                        context.startForegroundService(serviceIntent)
                    } catch (_: Exception) {
                        context.startService(serviceIntent)
                    }
                } else {
                    context.startService(serviceIntent)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}
