package com.nkapps.nkmuzik.utils

import android.content.Context
import android.graphics.drawable.BitmapDrawable
import android.util.LruCache
import androidx.compose.ui.graphics.Color
import androidx.core.graphics.ColorUtils
import androidx.palette.graphics.Palette
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Shared in-memory LRU cache for artwork dominant palette colors.
 * Prevents redundant Coil decodes and Palette.from(bitmap) calculations across screens.
 */
object ArtworkPaletteCache {
    private val colorCache = LruCache<String, Int>(64)

    suspend fun extractColor(
        context: Context,
        model: Any,
        cacheKey: String,
        maxLightness: Float? = null
    ): Color? {
        val fullKey = "$cacheKey|clamp=${maxLightness ?: -1f}"
        synchronized(colorCache) {
            colorCache.get(fullKey)?.let { cached ->
                return Color(cached)
            }
        }

        return withContext(Dispatchers.IO) {
            try {
                val resolvedData = if (model is ImageRequest) model.data else model
                val request = ImageRequest.Builder(context)
                    .data(resolvedData)
                    .size(128)
                    .allowHardware(false)
                    .build()
                val result = context.imageLoader.execute(request)
                if (result is SuccessResult) {
                    val bitmap = (result.drawable as? BitmapDrawable)?.bitmap
                    if (bitmap != null) {
                        val palette = Palette.from(bitmap).generate()
                        val swatch = if (maxLightness != null) {
                            palette.darkVibrantSwatch
                                ?: palette.darkMutedSwatch
                                ?: palette.dominantSwatch
                        } else {
                            palette.darkVibrantSwatch
                                ?: palette.dominantSwatch
                                ?: palette.mutedSwatch
                        }
                        val rawIntColor = swatch?.rgb
                            ?: palette.getDarkVibrantColor(palette.getDominantColor(0))
                        if (rawIntColor != 0) {
                            val finalIntColor = if (maxLightness != null) {
                                val hsl = FloatArray(3)
                                ColorUtils.colorToHSL(rawIntColor, hsl)
                                if (hsl[2] > maxLightness) {
                                    hsl[2] = maxLightness
                                }
                                ColorUtils.HSLToColor(hsl)
                            } else {
                                rawIntColor
                            }
                            synchronized(colorCache) {
                                colorCache.put(fullKey, finalIntColor)
                            }
                            Color(finalIntColor)
                        } else {
                            null
                        }
                    } else {
                        null
                    }
                } else {
                    null
                }
            } catch (_: Exception) {
                null
            }
        }
    }
}
