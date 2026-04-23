package com.jianbin.ytdownloader.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jianbin.ytdownloader.DownloadState
import com.jianbin.ytdownloader.DownloadViewModel

@Composable
fun DownloadScreen(
    initialUrl: String = "",
    vm: DownloadViewModel = viewModel(),
) {
    val state by vm.state.collectAsState()
    var url by remember { mutableStateOf(initialUrl) }
    val clipboard = LocalClipboardManager.current
    val isIdle = state is DownloadState.Idle
            || state is DownloadState.Success
            || state is DownloadState.Error

    LaunchedEffect(initialUrl) { if (initialUrl.isNotBlank()) url = initialUrl }

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 24.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Spacer(Modifier.height(32.dp))

            Text(
                text = "YT Music\nDownloader",
                style = MaterialTheme.typography.headlineLarge,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.primary,
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = "貼上 YouTube / YouTube Music 連結，一鍵下載 MP3",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(Modifier.height(32.dp))

            OutlinedTextField(
                value = url,
                onValueChange = { url = it },
                label = { Text("YouTube 連結") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                enabled = isIdle,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { if (isIdle) vm.download(url) }),
                trailingIcon = {
                    IconButton(onClick = {
                        url = clipboard.getText()?.text?.trim() ?: url
                    }) {
                        Icon(Icons.Default.ContentPaste, contentDescription = "貼上")
                    }
                },
            )

            Spacer(Modifier.height(16.dp))

            when (val s = state) {
                is DownloadState.Idle -> DownloadButton(
                    enabled = url.isNotBlank(),
                    onClick = { vm.download(url) },
                )

                is DownloadState.Extracting -> StatusCard {
                    CircularProgressIndicator(modifier = Modifier.size(32.dp))
                    Spacer(Modifier.width(16.dp))
                    Text("正在解析連結…")
                }

                is DownloadState.Downloading -> StatusCard {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "下載中 ${(s.progress * 100).toInt()}%",
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { s.progress },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            s.title,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                is DownloadState.Converting -> StatusCard {
                    CircularProgressIndicator(modifier = Modifier.size(32.dp))
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text("轉換成 MP3 中…")
                        Text(
                            s.title,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                is DownloadState.Success -> {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                        ),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(48.dp),
                            )
                            Spacer(Modifier.height(8.dp))
                            Text("下載完成！", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(4.dp))
                            Text(s.title, textAlign = TextAlign.Center)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "儲存至：${s.savedPath}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(16.dp))
                            OutlinedButton(
                                onClick = { url = ""; vm.reset() },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("繼續下載")
                            }
                        }
                    }
                }

                is DownloadState.Error -> {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                        ),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(
                                Icons.Default.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(40.dp),
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                s.message,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(12.dp))
                            OutlinedButton(
                                onClick = { vm.reset() },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("重試")
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun DownloadButton(enabled: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
    ) {
        Text("下載 MP3", style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun StatusCard(content: @Composable RowScope.() -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}
