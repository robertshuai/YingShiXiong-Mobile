package com.lemon.yingshi.tv.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.CastConnected
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Slider
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.lemon.yingshi.tv.cast.DlnaCastManager
import com.lemon.yingshi.tv.cast.DlnaDevice
import com.lemon.yingshi.tv.cast.DlnaPosition
import com.lemon.yingshi.tv.ui.theme.PrimaryYellow
import com.lemon.yingshi.tv.ui.theme.TextPrimary
import com.lemon.yingshi.tv.ui.theme.TextSecondary
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import com.lemon.yingshi.tv.domain.service.MediaUrlResolver
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

@HiltViewModel
internal class CastSourceViewModel @Inject constructor(
    private val resolver: MediaUrlResolver
) : ViewModel() {
    suspend fun resolve(url: String): Result<String> = try {
        resolver.resolvePlaybackUrl(url).map { it.url }
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        Result.failure(error)
    }
}

data class CastEpisode(val id: String, val title: String, val url: String)

@Composable
fun CastDeviceDialog(
    show: Boolean,
    mediaTitle: String,
    mediaUrl: String,
    onDismiss: () -> Unit,
    getStartPositionMs: () -> Long = { 0L },
    episodes: List<CastEpisode> = emptyList(),
    currentEpisodeId: String? = null
) {
    val sourceViewModel: CastSourceViewModel = hiltViewModel()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isSending by remember { mutableStateOf(false) }
    var isScanning by remember { mutableStateOf(false) }
    var devices by remember { mutableStateOf<List<DlnaDevice>>(emptyList()) }
    var activeDevice by remember { mutableStateOf<DlnaDevice?>(null) }
    var isCastingPaused by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf<String?>(null) }
    var errorText by remember { mutableStateOf<String?>(null) }

    var activeEpisodeId by remember { mutableStateOf<String?>(null) }
    var activeTitle by remember { mutableStateOf("") }
    var position by remember { mutableStateOf<DlnaPosition?>(null) }
    var seekPreview by remember { mutableStateOf<Float?>(null) }
    val activeEpisodeIndex = episodes.indexOfFirst { it.id == activeEpisodeId }

    if (!show) return

    fun control(action: suspend () -> Unit) {
        if (isSending) return
        isSending = true
        errorText = null
        scope.launch {
            try {
                action()
            } finally {
                isSending = false
            }
        }
    }

    fun sendMedia(device: DlnaDevice, url: String, title: String, episodeId: String?, startMs: Long) {
        control {
            statusText = "正在解析投屏地址..."
            val playbackUrl = sourceViewModel.resolve(url).getOrElse {
                statusText = null
                errorText = it.message ?: "无法解析投屏地址，请切换线路"
                return@control
            }
            statusText = "正在向 ${device.friendlyName} 发送视频..."
            DlnaCastManager.castMedia(device, playbackUrl, title, startMs)
                .onSuccess { positionApplied ->
                    activeDevice = device
                    activeEpisodeId = episodeId
                    activeTitle = title
                    isCastingPaused = false
                    position = null
                    seekPreview = null
                    statusText = if (positionApplied) {
                        "已发送到 ${device.friendlyName}，请查看电视播放状态"
                    } else {
                        "已发送到 ${device.friendlyName}，电视未能跳转到当前播放进度"
                    }
                }
                .onFailure {
                    errorText = it.message ?: "投屏连接失败"
                    statusText = null
                }
        }
    }

    fun seekTo(device: DlnaDevice, progress: DlnaPosition, target: Long) {
        control {
            DlnaCastManager.seek(device, target)
                .onSuccess { position = progress.copy(elapsedSeconds = target) }
                .onFailure { errorText = "电视未能跳转到指定进度" }
        }
    }

    LaunchedEffect(activeDevice, activeEpisodeId, isSending) {
        val device = activeDevice ?: return@LaunchedEffect
        if (isSending) return@LaunchedEffect
        while (true) {
            DlnaCastManager.getPosition(device).onSuccess { position = it }
            delay(1_000)
        }
    }

    fun scanDevices() {
        if (isScanning) return
        scope.launch {
            isScanning = true
            errorText = null
            val found = DlnaCastManager.discoverDevices(context)
            devices = found
            isScanning = false
        }
    }

    LaunchedEffect(show) {
        if (show) {
            scanDevices()
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF181D27))
                .verticalScroll(rememberScrollState())
                .padding(18.dp)
        ) {
            // 顶部标题 + 扫描刷新 + 关闭
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (activeDevice != null) Icons.Default.CastConnected else Icons.Default.Cast,
                    contentDescription = "投屏",
                    tint = PrimaryYellow,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "投屏到电视",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF232A38))
                        .clickable { scanDevices() },
                    contentAlignment = Alignment.Center
                ) {
                    if (isScanning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = PrimaryYellow,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "刷新",
                            tint = PrimaryYellow,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF232A38))
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "关闭",
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "当前影片：${activeTitle.ifBlank { mediaTitle }.ifBlank { "未知影片" }}",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            // 正在投屏远控卡片
            activeDevice?.let { device ->
                Spacer(modifier = Modifier.height(12.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(PrimaryYellow.copy(alpha = 0.14f))
                        .padding(12.dp)
                ) {
                    Text(
                        text = "正在投屏至：${device.friendlyName}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryYellow
                    )
                    position?.let { progress ->
                        val duration = progress.durationSeconds
                        val displayed = seekPreview ?: progress.elapsedSeconds.toFloat()
                        if (duration > 0) {
                            Slider(
                                value = displayed.coerceIn(0f, duration.toFloat()),
                                onValueChange = { seekPreview = it },
                                onValueChangeFinished = {
                                    seekPreview?.toLong()?.let { target ->
                                        seekTo(device, progress, target)
                                    }
                                    seekPreview = null
                                },
                                valueRange = 0f..duration.toFloat(),
                                enabled = !isSending
                            )
                        } else {
                            Row {
                                TextButton(
                                    onClick = { seekTo(device, progress, (progress.elapsedSeconds - 10).coerceAtLeast(0)) },
                                    enabled = !isSending && progress.elapsedSeconds > 0
                                ) { Text("后退 10 秒") }
                                TextButton(
                                    onClick = { seekTo(device, progress, progress.elapsedSeconds + 10) },
                                    enabled = !isSending
                                ) { Text("前进 10 秒") }
                            }
                        }
                        Text(
                            text = if (duration > 0) {
                                "${formatCastTime(displayed.toLong())} / ${formatCastTime(duration)}"
                            } else {
                                formatCastTime(progress.elapsedSeconds)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    if (activeEpisodeIndex >= 0) {
                        Row {
                            val previous = episodes.getOrNull(activeEpisodeIndex - 1)
                            val next = episodes.getOrNull(activeEpisodeIndex + 1)
                            TextButton(
                                onClick = { previous?.let { sendMedia(device, it.url, it.title, it.id, 0L) } },
                                enabled = !isSending && !previous?.url.isNullOrBlank()
                            ) { Text("上一集") }
                            TextButton(
                                onClick = { next?.let { sendMedia(device, it.url, it.title, it.id, 0L) } },
                                enabled = !isSending && !next?.url.isNullOrBlank()
                            ) { Text("下一集") }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(PrimaryYellow)
                                .clickable(enabled = !isSending) {
                                    control {
                                        val res = if (isCastingPaused) {
                                            DlnaCastManager.resume(device)
                                        } else {
                                            DlnaCastManager.pause(device)
                                        }
                                        res.onSuccess {
                                            isCastingPaused = !isCastingPaused
                                            statusText = if (isCastingPaused) "电视端已暂停" else "电视端继续播放"
                                        }.onFailure {
                                            errorText = it.message ?: "控制失败"
                                        }
                                    }
                                }
                                .padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isCastingPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                                contentDescription = null,
                                tint = Color.Black,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isCastingPaused) "继续" else "暂停",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black
                            )
                        }

                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xFF2B313E))
                                .clickable(enabled = !isSending) {
                                    control {
                                        DlnaCastManager.stop(device).onSuccess {
                                            activeDevice = null
                                            activeEpisodeId = null
                                            activeTitle = ""
                                            position = null
                                            seekPreview = null
                                            isCastingPaused = false
                                            statusText = "已退出投屏"
                                        }.onFailure {
                                            errorText = it.message ?: "退出投屏失败"
                                        }
                                    }
                                }
                                .padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Stop,
                                contentDescription = null,
                                tint = TextPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "退出投屏",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }

            statusText?.let { msg ->
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = msg,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFF4ADE80)
                )
            }
            errorText?.let { err ->
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = err,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFFF87171)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 设备列表或引导空状态
            if (isScanning && devices.isEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF222836))
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = PrimaryYellow,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "正在搜索局域网内的电视/盒子...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            } else if (devices.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF222836))
                        .padding(14.dp)
                ) {
                    Text(
                        text = "未发现可用的 DLNA 投屏设备",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "请确保手机与电视处于同一 Wi-Fi，且电视端已开启投屏接收（如“影视熊 TV 版”或乐播投屏）。",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(devices) { device ->
                        val isConnected = activeDevice?.udn == device.udn && activeDevice?.controlUrl == device.controlUrl
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isConnected) PrimaryYellow.copy(alpha = 0.16f) else Color(0xFF222836))
                                .clickable(enabled = !isSending) {
                                    if (mediaUrl.isBlank()) {
                                        errorText = "暂无可用的直连播放地址，请先切换至可播线路"
                                        return@clickable
                                    }
                                    sendMedia(device, mediaUrl, mediaTitle, currentEpisodeId, getStartPositionMs())
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tv,
                                contentDescription = null,
                                tint = if (isConnected) PrimaryYellow else TextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = device.friendlyName,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = if (isConnected) PrimaryYellow else TextPrimary,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isConnected) "已连接" else "点击投屏",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isConnected) PrimaryYellow else TextSecondary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 兜底操作：复制播放链接 + 打开系统无线投屏
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF232A38))
                        .clickable {
                            if (mediaUrl.isNotBlank()) {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("video_url", mediaUrl))
                                Toast.makeText(context, "已复制播放链接", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "暂无可用播放链接", Toast.LENGTH_SHORT).show()
                            }
                        }
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = null,
                        tint = TextPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "复制链接",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary
                    )
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF232A38))
                        .clickable {
                            runCatching {
                                context.startActivity(Intent(Settings.ACTION_CAST_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            }.onFailure {
                                Toast.makeText(context, "请在系统设置中打开无线投屏", Toast.LENGTH_SHORT).show()
                            }
                        }
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Cast,
                        contentDescription = null,
                        tint = PrimaryYellow,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "系统投屏",
                        style = MaterialTheme.typography.labelLarge,
                        color = PrimaryYellow
                    )
                }
            }
        }
    }
}


private fun formatCastTime(seconds: Long): String {
    val hours = seconds / 3600
    val minutes = seconds / 60 % 60
    val remainder = seconds % 60
    return if (hours > 0) {
        String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, remainder)
    } else {
        String.format(Locale.ROOT, "%02d:%02d", minutes, remainder)
    }
}
