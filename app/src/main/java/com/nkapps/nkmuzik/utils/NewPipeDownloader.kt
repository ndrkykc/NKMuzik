package com.nkapps.nkmuzik.utils

import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import okhttp3.OkHttpClient
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

class NewPipeDownloader(
    baseOkHttpClient: OkHttpClient = OkHttpClient()
) : Downloader() {

    private val client = baseOkHttpClient.newBuilder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    override fun execute(request: Request): Response {
        val httpMethod = request.httpMethod()
        val url = request.url()
        val headers = request.headers()
        val dataToSend = request.dataToSend()

        val reqBody = dataToSend?.toRequestBody(null)

        val reqBuilder = okhttp3.Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/122.0.0.0 Safari/537.36")
            .header("Accept-Language", "tr-TR,tr;q=0.9,en-US;q=0.8,en;q=0.7")
            
        if (httpMethod == "GET") {
            // GET metodu parametresiz çağrılır
            reqBuilder.method("GET", null)
        } else if (reqBody != null) {
            reqBuilder.method(httpMethod, reqBody)
        }

        headers.forEach { (key, valueList) ->
            (valueList as? List<String>)?.forEach { value ->
                reqBuilder.addHeader(key, value)
            }
        }

        return client.newCall(reqBuilder.build()).execute().use { okResponse ->
            val responseHeaders = mutableMapOf<String, List<String>>()
            okResponse.headers.names().forEach { name ->
                responseHeaders[name] = okResponse.headers.values(name)
            }

            val body = okResponse.body?.string() ?: ""

            Response(
                okResponse.code,
                okResponse.message,
                responseHeaders,
                body,
                request.url()
            )
        }
    }
}