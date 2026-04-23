package com.jianbin.ytdownloader

import android.app.Application
import android.content.ContentValues
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.ReturnCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

sealed class DownloadState {
    object Idle : DownloadState()
    object Extracting : DownloadState()
    data class Downloading(val progress: Float, val title: String) : DownloadState()
    data class Converting(val title: String) : DownloadState()
    data class Success(val title: String, val savedPath: String) : DownloadState()
    data class Error(val message: String) : DownloadState()
}

class DownloadViewModel(app: Application) : AndroidViewModel(app) {

    private val _state = MutableStateFlow<DownloadState>(DownloadState.Idle)
    val state: StateFlow<DownloadState> = _state.asStateFlow()

    private val http = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    init {
        YoutubeExtractor.init()
    }

    fun download(url: String) {
        if (url.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { doDownload(url.trim()) }
                .onFailure { _state.value = DownloadState.Error(it.message ?: "未知錯誤") }
        }
    }

    private fun doDownload(url: String) {
        _state.value = DownloadState.Extracting

        val info = YoutubeExtractor.extract(url)
        val safeTitle = info.title.replace(Regex("[\\\\/:*?\"<>|]"), "").trim()

        _state.value = DownloadState.Downloading(0f, info.title)

        val cacheDir = getApplication<Application>().cacheDir
        val tempAudio = File(cacheDir, "$safeTitle.${info.fileExtension}")
        val tempMp3 = File(cacheDir, "$safeTitle.mp3")

        // --- Download raw audio stream ---
        val response = http.newCall(Request.Builder().url(info.audioUrl).build()).execute()
        val body = response.body ?: throw IllegalStateException("伺服器回應為空")
        val totalBytes = body.contentLength()
        var downloaded = 0L

        FileOutputStream(tempAudio).use { out ->
            body.byteStream().use { input ->
                val buf = ByteArray(16_384)
                var read: Int
                while (input.read(buf).also { read = it } != -1) {
                    out.write(buf, 0, read)
                    downloaded += read
                    if (totalBytes > 0) {
                        _state.value = DownloadState.Downloading(
                            downloaded.toFloat() / totalBytes,
                            info.title,
                        )
                    }
                }
            }
        }

        // --- Convert to MP3 via FFmpeg ---
        _state.value = DownloadState.Converting(info.title)
        val session = FFmpegKit.execute(
            "-i \"${tempAudio.absolutePath}\" -vn -ar 44100 -ac 2 -b:a 192k \"${tempMp3.absolutePath}\" -y"
        )
        tempAudio.delete()

        if (!ReturnCode.isSuccess(session.returnCode)) {
            tempMp3.delete()
            throw IllegalStateException("音訊轉換失敗（FFmpeg code ${session.returnCode}）")
        }

        // --- Save to Music/YTDownloader ---
        val savedPath = saveMp3(tempMp3, safeTitle)
        tempMp3.delete()

        _state.value = DownloadState.Success(info.title, savedPath)
    }

    private fun saveMp3(mp3: File, title: String): String {
        val ctx = getApplication<Application>()
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Audio.Media.DISPLAY_NAME, "$title.mp3")
                put(MediaStore.Audio.Media.MIME_TYPE, "audio/mpeg")
                put(MediaStore.Audio.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MUSIC}/YTDownloader")
            }
            val uri = ctx.contentResolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("無法建立媒體項目")
            ctx.contentResolver.openOutputStream(uri)?.use { mp3.inputStream().copyTo(it) }
            "${Environment.DIRECTORY_MUSIC}/YTDownloader/$title.mp3"
        } else {
            val dir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC),
                "YTDownloader",
            ).also { it.mkdirs() }
            val dest = File(dir, "$title.mp3")
            mp3.copyTo(dest, overwrite = true)
            dest.absolutePath
        }
    }

    fun reset() {
        _state.value = DownloadState.Idle
    }
}
