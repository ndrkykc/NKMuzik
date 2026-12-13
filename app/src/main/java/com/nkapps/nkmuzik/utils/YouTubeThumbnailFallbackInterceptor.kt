package com.nkapps.nkmuzik.utils

import coil.intercept.Interceptor
import coil.request.ErrorResult
import coil.request.ImageResult
import coil.request.SuccessResult

class YouTubeThumbnailFallbackInterceptor : Interceptor {
    override suspend fun intercept(chain: Interceptor.Chain): ImageResult {
        val request = chain.request
        val result = chain.proceed(request)
        if (result is ErrorResult) {
            val data = request.data
            if (data is String && data.isNotBlank()) {
                val fallbackUrl = ArtworkUtils.getSecondaryFallbackThumbnailUrl(data)
                if (!fallbackUrl.isNullOrBlank() && fallbackUrl != data) {
                    val fallbackRequest = request.newBuilder()
                        .data(fallbackUrl)
                        .build()
                    val fallbackResult = chain.proceed(fallbackRequest)
                    if (fallbackResult is SuccessResult) {
                        return fallbackResult
                    }
                }
            }
        }
        return result
    }
}
