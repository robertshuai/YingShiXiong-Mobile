package com.lemon.yingshi.tv.ui.screens.offline

import android.content.Context
import android.content.Intent
import android.text.format.Formatter
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import com.lemon.yingshi.tv.data.local.database.entity.OfflineDownloadStatus
import com.lemon.yingshi.tv.domain.service.OfflineDownloadItem
import com.lemon.yingshi.tv.domain.service.OfflineDownloadService
import com.lemon.yingshi.tv.domain.service.WatchHistoryService
import com.lemon.yingshi.tv.ui.player.PlayerActivity
import com.lemon.yingshi.tv.ui.theme.BackgroundDark
import com.lemon.yingshi.tv.ui.theme.PrimaryYellow
import com.lemon.yingshi.tv.ui.theme.SurfaceDark
import com.lemon.yingshi.tv.ui.theme.TextSecondary
import com.lemon.yingshi.tv.ui.theme.TextPrimary
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

internal data class CacheEpisode(val id: String?, val title: String?, val url: String)

@HiltViewModel
internal class OfflineDownloadsViewModel @Inject constructor(
    private val downloads: OfflineDownloadService,
    private val history: WatchHistoryService
) : ViewModel() {
    val items = downloads.getAllDownloads()
    val library = downloads.observeLibrary()

    fun enqueue(
        mediaId: String,
        title: String,
        posterUrl: String?,
        episodes: List<CacheEpisode>,
        onResult: (String) -> Unit
    ) = runAction(onResult) {
        val results = episodes.map { episode ->
            downloads.enqueueDownload(mediaId, episode.id, title, episode.title, posterUrl, episode.url)
        }
        onResult(when {
            results.isNotEmpty() && results.all { it.isCompleted } -> "所选内容已缓存"
            results.isNotEmpty() && results.all { it.isPaused } -> "缓存已暂停，可在缓存列表继续"
            else -> "已加入缓存队列"
        })
    }

    fun pause(id: String, onResult: (String) -> Unit) = runAction(onResult) {
        downloads.pauseDownload(id)
    }

    fun resume(id: String, onResult: (String) -> Unit) = runAction(onResult) {
        downloads.resumeDownload(id)
    }

    fun delete(id: String, onResult: (String) -> Unit) = runAction(onResult) {
        downloads.deleteDownload(id)
    }

    fun play(context: Context, item: OfflineDownloadItem, onResult: (String) -> Unit) = runAction(onResult) {
        val localUrl = downloads.validateLocalPlaybackUrl(item.localPlaybackUrl)
        if (localUrl == null) {
            onResult("缓存文件缺失，请重新缓存")
            return@runAction
        }
        val position = history.getLastWatchPosition(item.mediaId, item.episodeId)
        val resumeAt = position?.takeIf { it.progress in 1 until it.duration }?.progress ?: 0L
        context.startActivity(Intent(context, PlayerActivity::class.java).apply {
            putExtra(PlayerActivity.EXTRA_VIDEO_URL, localUrl)
            putExtra(PlayerActivity.EXTRA_HISTORY_VIDEO_URL, item.videoUrl)
            putExtra(PlayerActivity.EXTRA_TITLE, item.title)
            putExtra(PlayerActivity.EXTRA_EPISODE_TITLE, item.episodeTitle)
            putExtra(PlayerActivity.EXTRA_MEDIA_ID, item.mediaId)
            putExtra(PlayerActivity.EXTRA_EPISODE_ID, item.episodeId)
            putExtra(PlayerActivity.EXTRA_START_POSITION, resumeAt)
        })
    }

    private fun runAction(onResult: (String) -> Unit, action: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                action()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                onResult("缓存操作失败，请重试")
            }
        }
    }
}

internal fun OfflineDownloadItem.statusLabel(): String = when (status) {
    OfflineDownloadStatus.PENDING -> "等待下载"
    OfflineDownloadStatus.DOWNLOADING -> "下载中 $progress%"
    OfflineDownloadStatus.PAUSED -> "已暂停 $progress%"
    OfflineDownloadStatus.COMPLETED -> "已缓存"
    OfflineDownloadStatus.FAILED -> "下载失败"
    else -> status
}

@Composable
internal fun OfflineDownloadsScreen(
    viewModel: OfflineDownloadsViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val notify: (String) -> Unit = { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
    val items by viewModel.library.collectAsState(initial = emptyList())
    var deleteItem by remember { mutableStateOf<OfflineDownloadItem?>(null) }
    val (completed, pending) = items.partition { it.isCompleted }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(BackgroundDark),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("我的缓存", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                Text(
                    "已占用 ${Formatter.formatFileSize(context, items.sumOf { it.storageSizeBytes })}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }
        if (items.isEmpty()) {
            item { Text("暂无离线缓存，可在影片详情或播放页添加。", color = TextSecondary) }
        }
        fun androidx.compose.foundation.lazy.LazyListScope.downloadSection(title: String, entries: List<OfflineDownloadItem>) {
            if (entries.isEmpty()) return
            item { Text("$title · ${entries.size}", style = MaterialTheme.typography.titleMedium, color = TextPrimary) }
            items(entries, key = { it.id }) { download ->
                Column(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(SurfaceDark).padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        listOfNotNull(download.title, download.episodeTitle).joinToString(" · "),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(download.statusLabel(), color = if (download.isCompleted) PrimaryYellow else TextSecondary)
                        Text(Formatter.formatFileSize(context, download.storageSizeBytes), color = TextSecondary)
                    }
                    if (download.isActive || download.isPaused) {
                        LinearProgressIndicator(
                            progress = download.progress.coerceIn(0, 100) / 100f,
                            modifier = Modifier.fillMaxWidth(),
                            color = PrimaryYellow
                        )
                    }
                    if (download.status == OfflineDownloadStatus.FAILED) {
                        val reason = download.errorMessage.orEmpty()
                        Text(
                            if (reason.startsWith("此 HLS") || reason.startsWith("直播线路") || reason.startsWith("当前线路")) {
                                reason
                            } else "检查网络或换一条播放线路后重试",
                            color = TextSecondary
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (download.isCompleted) CacheButton(onClick = { viewModel.play(context, download, notify) }) { Text("播放") }
                        if (download.canPause) CacheButton(onClick = { viewModel.pause(download.id, notify) }) { Text("暂停") }
                        if (download.canResume) CacheButton(onClick = { viewModel.resume(download.id, notify) }) {
                            Text(if (download.isPaused) "继续" else "重试")
                        }
                        CacheButton(onClick = { deleteItem = download }) { Text("删除") }
                    }
                }
            }
        }
        downloadSection("下载任务", pending)
        downloadSection("已缓存", completed)
    }

    deleteItem?.let { item ->
        Dialog(onDismissRequest = { deleteItem = null }) {
            Column(
                modifier = Modifier.fillMaxWidth().background(SurfaceDark).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("删除「${item.episodeTitle ?: item.title}」的离线缓存？", color = TextPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CacheButton(onClick = { deleteItem = null }) { Text("取消") }
                    CacheButton(onClick = {
                        deleteItem = null
                        viewModel.delete(item.id, notify)
                    }) { Text("删除") }
                }
            }
        }
    }
}

@Composable
private fun CacheButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(
            containerColor = PrimaryYellow,
            contentColor = androidx.compose.ui.graphics.Color.Black,
            disabledContainerColor = SurfaceDark,
            disabledContentColor = TextSecondary
        )
    ) { content() }
}

@Composable
internal fun CacheEpisodePicker(
    mediaId: String,
    title: String,
    posterUrl: String?,
    episodes: List<CacheEpisode>,
    onDismiss: () -> Unit,
    viewModel: OfflineDownloadsViewModel
) {
    val context = LocalContext.current
    val downloads by viewModel.items.collectAsState(initial = emptyList())
    val downloadsByEpisode = downloads.filter { it.mediaId == mediaId }.associateBy { it.episodeId }
    var selected by remember(episodes) { mutableStateOf(emptySet<CacheEpisode>()) }
    val eligibleSelection = selected.filter { episode ->
        val existing = downloadsByEpisode[episode.id] ?: downloads.firstOrNull {
            it.mediaId == mediaId && it.videoUrl == episode.url.trim() && it.isCompleted
        }
        existing == null || existing.status == OfflineDownloadStatus.FAILED
    }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().background(SurfaceDark).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("选择缓存剧集", color = TextPrimary)
            LazyColumn(
                modifier = Modifier.weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(episodes) { episode ->
                    val task = downloadsByEpisode[episode.id] ?: downloads.firstOrNull {
                        it.mediaId == mediaId && it.videoUrl == episode.url.trim() && it.isCompleted
                    }
                    val label = episode.title ?: title
                    CacheButton(
                        modifier = Modifier.fillMaxWidth(),
                        enabled = task == null || task.status == OfflineDownloadStatus.FAILED,
                        onClick = {
                            selected = if (episode in selected) selected - episode else selected + episode
                        }
                    ) {
                        val status = task?.statusLabel()?.let { " · $it" }.orEmpty()
                        Text((if (episode in selected) "✓ " else "") + label + status)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CacheButton(onClick = onDismiss) { Text("取消") }
                CacheButton(enabled = eligibleSelection.isNotEmpty(), onClick = {
                    viewModel.enqueue(mediaId, title, posterUrl, eligibleSelection) {
                        Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
                    }
                    onDismiss()
                }) { Text("缓存（${eligibleSelection.size}）") }
            }
        }
    }
}
