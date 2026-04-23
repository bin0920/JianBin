package com.jianbin.ytdownloader

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.jianbin.ytdownloader.ui.DownloadScreen
import com.jianbin.ytdownloader.ui.theme.YTDownloaderTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Support "Share" from YouTube / YouTube Music
        val sharedUrl = when (intent?.action) {
            Intent.ACTION_SEND -> intent.getStringExtra(Intent.EXTRA_TEXT) ?: ""
            else -> ""
        }

        setContent {
            YTDownloaderTheme {
                DownloadScreen(initialUrl = sharedUrl)
            }
        }
    }
}
