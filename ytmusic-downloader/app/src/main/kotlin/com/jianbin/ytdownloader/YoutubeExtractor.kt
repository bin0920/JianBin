package com.jianbin.ytdownloader

import okhttp3.OkHttpClient
import okhttp3.Request as OkRequest
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import java.util.concurrent.TimeUnit

data class AudioInfo(
    val title: String,
    val uploader: String,
    val audioUrl: String,
    val fileExtension: String,
    val durationSeconds: Long,
)

object YoutubeExtractor {

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    fun init() {
        NewPipe.init(object : Downloader() {
            override fun execute(request: Request): Response {
                val builder = OkRequest.Builder().url(request.url())
                request.headers().forEach { (key, values) ->
                    values.forEach { builder.addHeader(key, it) }
                }
                val okRequest = when (request.httpMethod()) {
                    "POST" -> builder.post(
                        okhttp3.RequestBody.create(null, request.dataToSend() ?: ByteArray(0))
                    ).build()
                    else -> builder.get().build()
                }
                val okResponse = httpClient.newCall(okRequest).execute()
                return Response(
                    okResponse.code,
                    okResponse.message,
                    okResponse.headers.toMultimap(),
                    okResponse.body?.string(),
                    okResponse.request.url.toString(),
                )
            }
        })
    }

    fun extract(url: String): AudioInfo {
        val extractor = ServiceList.YouTube.getStreamExtractor(url)
        extractor.fetchPage()

        val best = extractor.audioStreams
            .maxByOrNull { it.averageBitrate }
            ?: throw IllegalStateException("找不到音訊串流，請確認連結是否正確")

        val ext = best.format?.suffix?.takeIf { it.isNotBlank() } ?: "webm"

        return AudioInfo(
            title = extractor.name,
            uploader = extractor.uploaderName ?: "",
            audioUrl = best.content,
            fileExtension = ext,
            durationSeconds = extractor.length,
        )
    }
}
