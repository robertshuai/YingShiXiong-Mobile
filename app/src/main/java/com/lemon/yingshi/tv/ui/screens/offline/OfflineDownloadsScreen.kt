package com.lemon.yingshi.tv.ui.screens.offline

import android.content.Context
import android.content.Intent
import android.text.format.Formatter
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lemon.yingshi.tv.data.local.database.entity.OfflineDownloadStatus
import com.lemon.yingshi.tv.domain.service.OfflineDownloadItem
import com.lemon.yingshi.tv.domain.service.OfflineDownloadService
import com.lemon.yingshi.tv.domain.service.WatchHistoryService
import com.lemon.yingshi.tv.ui.components.MobileEmptyState
import com.lemon.yingshi.tv.ui.components.MobilePageTopBar
import com.lemon.yingshi.tv.ui.components.MobilePrimaryButton
import com.lemon.yingshi.tv.ui.components.MobileSecondaryButton
import com.lemon.yingshi.tv.ui.components.bounceClick
import com.lemon.yingshi.tv.ui.player.PlayerActivity
import com.lemon.yingshi.tv.ui.theme.BackgroundDark
import com.lemon.yingshi.tv.ui.theme.CardBorderSubtle
import com.lemon.yingshi.tv.ui.theme.ErrorRed
import com.lemon.yingshi.tv.ui.theme.GlassBorder
import com.lemon.yingshi.tv.ui.theme.OnPrimaryDark
import com.lemon.yingshi.tv.ui.theme.PrimaryYellow
import com.lemon.yingshi.tv.ui.theme.SecondaryGreen
import com.lemon.yingshi.tv.ui.theme.SurfaceDark
import com.lemon.yingshi.tv.ui.theme.SurfaceVariant
import com.lemon.yingshi.tv.ui.theme.TextDisabled
import com.lemon.yingshi.tv.ui.theme.TextMuted
import com.lemon.yingshi.tv.ui.theme.TextPrimary
import com.lemon.yingshi.tv.ui.theme.TextSecondary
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
            else -> "已加入离线缓存队列"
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
    OfflineDownloadStatus.PENDING -> "排队等待中"
    OfflineDownloadStatus.DOWNLOADING -> "下载中 $progress%"
    OfflineDownloadStatus.PAUSED -> "已暂停 $progress%"
    OfflineDownloadStatus.COMPLETED -> "已完成"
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
    val (completed, pending) = remember(items) { items.partition { it.isCompleted } }
    val totalBytes = remember(items) { items.sumOf { it.storageSizeBytes } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundDark)
    ) {
        MobilePageTopBar(
            title = "离线缓存",
            subtitle = if (items.isNotEmpty()) {
                "共 ${items.size} 个任务 · 已占用 ${Formatter.formatFileSize(context, totalBytes)}"
            } else {
                "无网络也能随时看剧"
            }
        )

        if (items.isEmpty()) {
            MobileEmptyState(
                title = "暂无离线缓存",
                subtitle = "在影片详情页或播放页点击「缓存」，即可下载到本地离线观看",
                icon = Icons.Default.CloudDownload
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
            ) {
                if (pending.isNotEmpty()) {
                    item(key = "sec_pending") {
                        DownloadSectionHeader(title = "正在缓存", count = pending.size)
                    }
                    items(pending, key = { it.id }) { download ->
                        OfflineDownloadCard(
                            download = download,
                            context = context,
                            onPlay = { viewModel.play(context, download, notify) },
                            onPause = { viewModel.pause(download.id, notify) },
                            onResume = { viewModel.resume(download.id, notify) },
                            onDelete = { deleteItem = download }
                        )
                    }
                }

                if (completed.isNotEmpty()) {
                    item(key = "sec_completed") {
                        DownloadSectionHeader(title = "已缓存剧集", count = completed.size)
                    }
                    items(completed, key = { it.id }) { download ->
                        OfflineDownloadCard(
                            download = download,
                            context = context,
                            onPlay = { viewModel.play(context, download, notify) },
                            onPause = { viewModel.pause(download.id, notify) },
                            onResume = { viewModel.resume(download.id, notify) },
                            onDelete = { deleteItem = download }
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(20.dp)) }
            }
        }
    }

    deleteItem?.let { item ->
        Dialog(onDismissRequest = { deleteItem = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(SurfaceDark)
                    .border(0.8.dp, GlassBorder, RoundedCornerShape(20.dp))
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "删除离线缓存",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = "确定删除「${listOfNotNull(item.title, item.episodeTitle).joinToString(" · ")}」的本地视频文件吗？",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MobileSecondaryButton(
                        text = "取消",
                        onClick = { deleteItem = null },
                        modifier = Modifier.weight(1f)
                    )
                    MobileSecondaryButton(
                        text = "删除文件",
                        destructive = true,
                        onClick = {
                            deleteItem = null
                            viewModel.delete(item.id, notify)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun DownloadSectionHeader(title: String, count: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "$count",
            style = MaterialTheme.typography.labelSmall,
            color = PrimaryYellow
        )
    }
}

@Composable
private fun OfflineDownloadCard(
    download: OfflineDownloadItem,
    context: Context,
    onPlay: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onDelete: () -> Unit
) {
    val cardShape = RoundedCornerShape(14.dp)
    val statusColor = when (download.status) {
        OfflineDownloadStatus.COMPLETED -> SecondaryGreen
        OfflineDownloadStatus.FAILED -> ErrorRed
        OfflineDownloadStatus.DOWNLOADING -> PrimaryYellow
        else -> TextMuted
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(SurfaceDark)
            .border(0.6.dp, CardBorderSubtle, cardShape)
            .then(
                if (download.isCompleted) {
                    Modifier.bounceClick(pressedScale = 0.98f, onClick = onPlay)
                } else {
                    Modifier
                }
            )
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(statusColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (download.isCompleted) Icons.Default.DownloadDone else Icons.Default.CloudDownload,
                    contentDescription = null,
                    tint = statusColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = listOfNotNull(download.title, download.episodeTitle).joinToString(" · "),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = download.statusLabel(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = statusColor
                    )
                    if (download.storageSizeBytes > 0) {
                        Text(
                            text = "· ${Formatter.formatFileSize(context, download.storageSizeBytes)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                }
            }

            // 操作图标组：主次分明，避免满屏亮黄按钮
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (download.isCompleted) {
                    Box(
                        modifier = Modifier
                            .height(34.dp)
                            .clip(RoundedCornerShape(50))
                            .background(PrimaryYellow)
                            .bounceClick(pressedScale = 0.92f, onClick = onPlay)
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = "播放",
                                tint = OnPrimaryDark,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "播放",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = OnPrimaryDark
                            )
                        }
                    }
                }
                if (download.canPause) {
                    SmallCircleIconAction(
                        icon = Icons.Default.Pause,
                        description = "暂停",
                        onClick = onPause
                    )
                }
                if (download.canResume) {
                    SmallCircleIconAction(
                        icon = if (download.isPaused) Icons.Default.PlayArrow else Icons.Default.Refresh,
                        description = if (download.isPaused) "继续" else "重试",
                        tint = PrimaryYellow,
                        onClick = onResume
                    )
                }
                SmallCircleIconAction(
                    icon = Icons.Default.DeleteOutline,
                    description = "删除",
                    tint = TextMuted,
                    onClick = onDelete
                )
            }
        }

        if (download.isActive || download.isPaused) {
            LinearProgressIndicator(
                progress = { download.progress.coerceIn(0, 100) / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = PrimaryYellow,
                trackColor = SurfaceVariant
            )
        }

        if (download.status == OfflineDownloadStatus.FAILED) {
            val reason = download.errorMessage.orEmpty()
            Text(
                text = if (reason.startsWith("此 HLS") || reason.startsWith("直播线路") || reason.startsWith("当前线路")) {
                    reason
                } else {
                    "下载中断，请检查网络或在详情页切换其它播放线路后重试"
                },
                style = MaterialTheme.typography.labelSmall,
                color = ErrorRed.copy(alpha = 0.85f)
            )
        }
    }
}

@Composable
private fun SmallCircleIconAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    tint: Color = TextPrimary,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(SurfaceVariant)
            .border(0.5.dp, CardBorderSubtle, CircleShape)
            .bounceClick(pressedScale = 0.88f, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = tint,
            modifier = Modifier.size(17.dp)
        )
    }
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
    val downloadsByEpisode = remember(downloads, mediaId) {
        downloads.filter { it.mediaId == mediaId }.associateBy { it.episodeId }
    }
    var selected by remember(episodes) { mutableStateOf(emptySet<CacheEpisode>()) }

    val eligibleEpisodes = remember(episodes, downloadsByEpisode, downloads, mediaId) {
        episodes.filter { episode ->
            val existing = downloadsByEpisode[episode.id] ?: downloads.firstOrNull {
                it.mediaId == mediaId && it.videoUrl == episode.url.trim() && it.isCompleted
            }
            existing == null || existing.status == OfflineDownloadStatus.FAILED
        }
    }
    val eligibleSelection = remember(selected, eligibleEpisodes) {
        selected.filter { it in eligibleEpisodes }
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(SurfaceDark)
                .border(0.8.dp, GlassBorder, RoundedCornerShape(20.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "选择离线缓存剧集",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (eligibleEpisodes.size > 1) {
                    val allSelected = eligibleSelection.size == eligibleEpisodes.size
                    Text(
                        text = if (allSelected) "取消全选" else "全选 (${eligibleEpisodes.size})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = PrimaryYellow,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .bounceClick(pressedScale = 0.92f, debounceMs = 0L) {
                                selected = if (allSelected) emptySet() else eligibleEpisodes.toSet()
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.weight(1f, fill = false),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(episodes, key = { it.id ?: it.url }) { episode ->
                    val task = downloadsByEpisode[episode.id] ?: downloads.firstOrNull {
                        it.mediaId == mediaId && it.videoUrl == episode.url.trim() && it.isCompleted
                    }
                    val canPick = task == null || task.status == OfflineDownloadStatus.FAILED
                    val isPicked = episode in selected
                    val label = episode.title ?: "正片"
                    val cellShape = RoundedCornerShape(10.dp)

                    Box(
                        modifier = Modifier
                            .height(44.dp)
                            .clip(cellShape)
                            .background(
                                when {
                                    isPicked -> PrimaryYellow
                                    !canPick -> SurfaceVariant.copy(alpha = 0.45f)
                                    else -> SurfaceVariant
                                }
                            )
                            .border(
                                width = 0.6.dp,
                                color = if (isPicked) PrimaryYellow else CardBorderSubtle,
                                shape = cellShape
                            )
                            .bounceClick(
                                enabled = canPick,
                                pressedScale = 0.94f,
                                debounceMs = 0L,
                                haptic = true
                            ) {
                                selected = if (isPicked) selected - episode else selected + episode
                            }
                            .padding(horizontal = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            if (isPicked) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = OnPrimaryDark,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                            }
                            Text(
                                text = if (!canPick && task?.isCompleted == true) "$label · 已存" else label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isPicked) FontWeight.Bold else FontWeight.Medium,
                                color = when {
                                    isPicked -> OnPrimaryDark
                                    !canPick -> TextDisabled
                                    else -> TextPrimary
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MobileSecondaryButton(
                    text = "取消",
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                )
                MobilePrimaryButton(
                    text = if (eligibleSelection.isEmpty()) "请选择剧集" else "开始缓存 (${eligibleSelection.size})",
                    enabled = eligibleSelection.isNotEmpty(),
                    haptic = true,
                    onClick = {
                        viewModel.enqueue(mediaId, title, posterUrl, eligibleSelection) {
                            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
                        }
                        onDismiss()
                    },
                    modifier = Modifier.weight(1.3f)
                )
            }
        }
    }
}
