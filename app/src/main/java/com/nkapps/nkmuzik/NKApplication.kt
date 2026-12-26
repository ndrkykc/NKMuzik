package com.nkapps.nkmuzik

import android.app.Application
import android.util.Log
import coil.ImageLoader
import coil.ImageLoaderFactory
import com.nkapps.nkmuzik.utils.NewPipeDownloader
import com.nkapps.nkmuzik.utils.YouTubeThumbnailFallbackInterceptor
import dagger.hilt.android.HiltAndroidApp
import okhttp3.OkHttpClient
import org.schabi.newpipe.extractor.NewPipe
import javax.inject.Inject

@HiltAndroidApp
class NKApplication : Application(), ImageLoaderFactory {

    @Inject
    lateinit var okHttpClient: OkHttpClient

    override fun onCreate() {
        super.onCreate()
        initNewPipe()
    }

    private fun initNewPipe() {
        try {
            NewPipe.init(NewPipeDownloader(okHttpClient))
            Log.d("NKApplication", "NewPipeExtractor başarıyla başlatıldı.")
        } catch (e: Exception) {
            Log.e("NKApplication", "NewPipe başlatılamadı: ${e.message}", e)
        }
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .components {
                add(YouTubeThumbnailFallbackInterceptor())
            }
            .crossfade(true)
            .build()
    }
}
