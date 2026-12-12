package com.lemon.yingshi.tv.ui.player

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.media.AudioManager
import android.net.TrafficStats
import android.os.BatteryManager
import android.os.Process
import android.os.SystemClock
import android.provider.Settings
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.ViewGroup
import android.view.Window
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.core.text.HtmlCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import com.lemon.yingshi.tv.R
import com.lemon.yingshi.tv.data.local.database.entity.OfflineDownloadStatus
import com.lemon.yingshi.tv.data.repository.MacCmsPlayerHelper
import com.lemon.yingshi.tv.domain.service.PlayerState
import com.lemon.yingshi.tv.ui.components.CastDeviceDialog
import com.lemon.yingshi.tv.ui.components.CastEpisode
import com.lemon.yingshi.tv.ui.components.MobilePrimaryButton
import com.lemon.yingshi.tv.ui.components.MobileSecondaryButton
import com.lemon.yingshi.tv.ui.components.MobileSelectableChip
import com.lemon.yingshi.tv.ui.components.bounceClick
import com.lemon.yingshi.tv.ui.screens.offline.CacheEpisode
import com.lemon.yingshi.tv.ui.screens.offline.OfflineDownloadsViewModel
import com.lemon.yingshi.tv.ui.screens.offline.statusLabel
import com.lemon.yingshi.tv.ui.theme.BackgroundDark
import com.lemon.yingshi.tv.ui.theme.CardBorderSubtle
import com.lemon.yingshi.tv.ui.theme.ErrorRed
import com.lemon.yingshi.tv.ui.theme.GlassBorder
import com.lemon.yingshi.tv.ui.theme.OnPrimaryDark
import com.lemon.yingshi.tv.ui.theme.PrimaryYellow
import com.lemon.yingshi.tv.ui.theme.SecondaryGreen
import com.lemon.yingshi.tv.ui.theme.SurfaceDark
import com.lemon.yingshi.tv.ui.theme.SurfaceVariant
import com.lemon.yingshi.tv.ui.theme.TextMuted
import com.lemon.yingshi.tv.ui.theme.TextPrimary
import com.lemon.yingshi.tv.ui.theme.TextSecondary
import com.lemon.yingshi.tv.ui.viewmodel.PlayerSettingsViewModel
import com.lemon.yingshi.tv.utils.EpisodeLabelFormatter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

private enum class PlayerSwipe { SEEK, BRIGHTNESS, VOLUME }

private enum class VideoResizeOption(val label: String, val mode: Int) {
    FIT("适应", AspectRatioFrameLayout.RESIZE_MODE_FIT),
    ZOOM("铺满", AspectRatioFrameLayout.RESIZE_MODE_ZOOM),
    FILL("拉伸", AspectRatioFrameLayout.RESIZE_MODE_FILL);

    fun next(): VideoResizeOption = entries[(ordinal + 1) % entries.size]
}

private const val CONTROLS_AUTO_HIDE_MS = 4500L
private const val DOUBLE_TAP_SEEK_MS = 10_000L
private const val PLAYER_EPISODE_RANGE_SIZE = 40

@Composable
private fun rememberBatteryPercent(): Int? {
    val context = LocalContext.current
    var percent by remember { mutableStateOf<Int?>(null) }
    DisposableEffect(context) {
        fun update(intent: Intent?) {
            val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 0) ?: 0
            percent = if (level >= 0 && scale > 0) (level * 100f / scale).roundToInt() else null
        }

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) = update(intent)
        }
        update(
            ContextCompat.registerReceiver(
                context,
                receiver,
                IntentFilter(Intent.ACTION_BATTERY_CHANGED),
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
        )
        onDispose { context.unregisterReceiver(receiver) }
    }
    return percent
}

/**
 * 独立作用域网速指示器：仅在可见时采样 TrafficStats，只触发本胶囊局部重组，绝不引起整页 PlayerScreen 每秒重组
 */
@Composable
private fun NetworkSpeedReadout(modifier: Modifier = Modifier) {
    var speedText by remember { mutableStateOf("0 KB/s") }
    LaunchedEffect(Unit) {
        val uid = Process.myUid()
        var lastBytes = TrafficStats.getUidRxBytes(uid)
        var lastTime = System.currentTimeMillis()
        while (true) {
            delay(1000L)
            val nowBytes = TrafficStats.getUidRxBytes(uid)
            val nowTime = System.currentTimeMillis()
            val dtMs = (nowTime - lastTime).coerceAtLeast(1L)
            val delta = if (lastBytes >= 0 && nowBytes >= lastBytes) nowBytes - lastBytes else 0L
            val bytesPerSec = delta * 1000.0 / dtMs
            speedText = when {
                bytesPerSec >= 1024 * 1024 -> String.format("%.1f MB/s", bytesPerSec / (1024.0 * 1024.0))
                bytesPerSec >= 1024 -> String.format("%.0f KB/s", bytesPerSec / 1024.0)
                else -> String.format("%.0f B/s", bytesPerSec)
            }
            lastBytes = nowBytes
            lastTime = nowTime
        }
    }
    PlaybackReadout(
        text = "↓ $speedText",
        color = SecondaryGreen,
        modifier = modifier
    )
}

@Composable
private fun PlaybackReadout(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.White
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Medium,
        color = color,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(Color.Black.copy(alpha = 0.62f))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    )
}

@OptIn(UnstableApi::class)
private fun PlayerView.applyTransparentSubtitleStyle() {
    subtitleView?.apply {
        setApplyEmbeddedStyles(false)
        setStyle(
            CaptionStyleCompat(
                android.graphics.Color.WHITE,
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
                CaptionStyleCompat.EDGE_TYPE_OUTLINE,
                android.graphics.Color.BLACK,
                null
            )
        )
    }
}

@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    videoUrl: String,
    historyVideoUrl: String,
    window: Window,
    title: String? = null,
    episodeTitle: String? = null,
    mediaId: String? = null,
    episodeId: String? = null,
    startPosition: Long = 0L,
    isInPipMode: Boolean = false,
    canEnterPip: Boolean = false,
    onEnterPip: () -> Boolean = { false },
    onBackPressed: () -> Unit,
    onRotate: () -> Unit,
    onKeepScreenOnChanged: (Boolean) -> Unit,
    onRegisterGlobalKeyHandler: (((KeyEvent) -> Boolean)?) -> Unit = {},
    viewModel: PlayerViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val uiScope = rememberCoroutineScope()

    val downloadsViewModel: OfflineDownloadsViewModel = hiltViewModel()
    val downloads by downloadsViewModel.items.collectAsState(initial = emptyList())
    val playerState by viewModel.playerState.collectAsState()
    val isLoadingMedia by viewModel.isLoadingMedia.collectAsState()
    val loadError by viewModel.loadError.collectAsState()
    val episodeMessage by viewModel.episodeNavigationMessage.collectAsState()
    val skipConfig by viewModel.skipConfig.collectAsState()

    val playerSettingsViewModel: PlayerSettingsViewModel = hiltViewModel()
    val seekDurationSeconds by playerSettingsViewModel.seekDurationSeconds.collectAsState(initial = 15)

    val portrait = LocalConfiguration.current.orientation == Configuration.ORIENTATION_PORTRAIT

    // 常亮控制
    val keepScreenOn = isLoadingMedia || playerState.isPlaying ||
        (playerState.type == PlayerState.Type.BUFFERING && viewModel.getPlayer()?.playWhenReady == true)
    DisposableEffect(keepScreenOn) {
        onKeepScreenOnChanged(keepScreenOn)
        onDispose { onKeepScreenOnChanged(false) }
    }

    // 沉浸式状态栏与手势导航条联动（横屏全屏始终彻底隐藏系统状态栏与导航栏，竖屏保留状态栏）
    var showControls by remember { mutableStateOf(true) }
    var screenLocked by remember { mutableStateOf(false) }

    LaunchedEffect(portrait, showControls, isInPipMode) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (portrait && !isInPipMode) {
            controller.show(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }
    }
    DisposableEffect(window) {
        onDispose {
            WindowCompat.getInsetsController(window, window.decorView)
                .show(WindowInsetsCompat.Type.systemBars())
        }
    }

    // 缓冲指示器（微缓冲不闪烁）
    var showBufferingOverlay by remember { mutableStateOf(false) }
    LaunchedEffect(isLoadingMedia, playerState.type, playerState.bufferedPosition, playerState.currentPosition) {
        if (isLoadingMedia) {
            showBufferingOverlay = true
            return@LaunchedEffect
        }
        if (playerState.type != PlayerState.Type.BUFFERING) {
            showBufferingOverlay = false
            return@LaunchedEffect
        }
        if (playerState.bufferedPosition - playerState.currentPosition > 5_000L) {
            showBufferingOverlay = false
            return@LaunchedEffect
        }
        delay(650)
        showBufferingOverlay = true
    }

    var swipeSeekPosition by remember { mutableStateOf<Long?>(null) }
    var swipeAdjustment by remember { mutableStateOf<String?>(null) }
    var isLongPressBoosting by remember { mutableStateOf(false) }
    var transientCenterHint by remember { mutableStateOf<String?>(null) }
    var resizeOption by remember { mutableStateOf(VideoResizeOption.FIT) }

    LaunchedEffect(transientCenterHint) {
        if (transientCenterHint != null) {
            delay(750)
            transientCenterHint = null
        }
    }

    val batteryPercent = rememberBatteryPercent()
    val audio = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }

    var currentTitle by remember { mutableStateOf(title) }
    var currentEpisodeTitle by remember { mutableStateOf(episodeTitle) }
    var sessionEpisodeId by remember { mutableStateOf(episodeId) }
    LaunchedEffect(episodeId) { sessionEpisodeId = episodeId }

    var showSpeedDialog by remember { mutableStateOf(false) }
    var showEpisodeListDialog by remember { mutableStateOf(false) }
    var showCastDialog by remember { mutableStateOf(false) }
    var showLines by remember { mutableStateOf(false) }
    var playbackLines by remember { mutableStateOf<List<MacCmsPlayerHelper.PlaybackLine>?>(null) }
    var currentCastUrl by remember(videoUrl) { mutableStateOf(videoUrl) }

    val playingOffline = currentCastUrl.startsWith("file:", ignoreCase = true)
    val currentDownload = downloads.firstOrNull {
        it.mediaId == mediaId && it.episodeId == sessionEpisodeId
    } ?: downloads.firstOrNull {
        it.mediaId == mediaId && it.videoUrl == currentCastUrl.trim() && it.isCompleted
    }
    val cachedEpisodeIds = remember(downloads, mediaId) {
        downloads.filter { it.mediaId == mediaId && it.isCompleted }.mapNotNull { it.episodeId }.toSet()
    }

    val blockingOverlayDialogsOpen =
        showEpisodeListDialog || showSpeedDialog || showLines || showCastDialog

    val availableSpeeds = remember { viewModel.getAvailableSpeeds() }
    var currentSpeed by remember { mutableStateOf(1.0f) }
    var episodeList by remember { mutableStateOf<List<PlayerViewModel.EpisodeListItem>>(emptyList()) }

    var showErrorDialog by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }

    LaunchedEffect(playerState.error, loadError) {
        val message = loadError ?: playerState.error
        if (message != null) {
            errorMessage = message
            showErrorDialog = true
        }
    }

    // 播放完成自动连播下一集
    LaunchedEffect(playerState.type) {
        if (playerState.type == PlayerState.Type.ENDED) {
            viewModel.captureCoverOnPlaybackEnded()
            delay(800)
            viewModel.seekToNext()
        }
    }

    var lastInteractionTime by remember { mutableLongStateOf(System.currentTimeMillis()) }
    fun touchControls() {
        lastInteractionTime = System.currentTimeMillis()
    }

    LaunchedEffect(mediaId, episodeId) {
        if (mediaId != null) {
            viewModel.setMediaInfo(mediaId, episodeId)
            viewModel.loadSkipConfigForSeries(mediaId, seasonNumber = 0)
            episodeList = viewModel.getEpisodeList()
        }
    }

    val exitPlayback: () -> Unit = {
        viewModel.snapshotCoverBeforeExit()
        onBackPressed()
    }

    var episodeSwitchJob by remember { mutableStateOf<Job?>(null) }

    fun switchEpisode(url: String, label: String, targetMediaId: String, targetEpisodeId: String) {
        if (episodeSwitchJob?.isActive == true || targetEpisodeId == sessionEpisodeId || url.isBlank()) return
        episodeSwitchJob = uiScope.launch {
            try {
                showErrorDialog = false
                viewModel.saveWatchProgressBeforeEpisodeSelectionSwitch()
                val resumePosition = viewModel.getResumeStartPositionForEpisodeSelection(targetEpisodeId)
                viewModel.setMediaInfo(targetMediaId, targetEpisodeId)
                sessionEpisodeId = targetEpisodeId
                currentEpisodeTitle = label
                currentCastUrl = url
                viewModel.prepareMedia(url, currentTitle, label, resumePosition)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                Toast.makeText(context, "切换剧集失败，请重试", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun selectEpisode(episode: PlayerViewModel.EpisodeListItem) {
        showEpisodeListDialog = false
        val id = mediaId ?: return
        val label = EpisodeLabelFormatter.build(episode.episodeNumber, episode.title, currentTitle)
        switchEpisode(episode.path.orEmpty(), label, id, episode.id)
    }

    val navigateToEpisode by rememberUpdatedState(::switchEpisode)
    LaunchedEffect(Unit) {
        viewModel.setEpisodeNavigationCallback { url, _, label, id, targetEpisodeId, _ ->
            if (id != null && targetEpisodeId != null) {
                navigateToEpisode(url, label.orEmpty(), id, targetEpisodeId)
            }
        }
    }

    var overview by remember(mediaId) { mutableStateOf<String?>(null) }
    LaunchedEffect(mediaId, portrait) {
        if (portrait && mediaId != null && overview == null) {
            overview = runCatching {
                viewModel.getOverview(mediaId)?.let {
                    HtmlCompat.fromHtml(it, HtmlCompat.FROM_HTML_MODE_COMPACT).toString().trim()
                }.orEmpty()
            }.getOrDefault("")
        }
    }

    LaunchedEffect(episodeMessage) {
        if (episodeMessage != null) {
            Toast.makeText(context, episodeMessage, Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.initializePlayer()
        viewModel.prepareMedia(videoUrl, title, episodeTitle, startPosition, historyVideoUrl)
    }

    LaunchedEffect(playerState.isPlaying, skipConfig) {
        if (playerState.isPlaying && skipConfig?.skipIntroEnabled == true) {
            if (viewModel.checkAndSkipIntro()) {
                Toast.makeText(context, "已自动跳过片头", Toast.LENGTH_SHORT).show()
            }
        }
    }

    LaunchedEffect(playerState.currentPosition, skipConfig) {
        if (playerState.isPlaying && playerState.duration > 0 && skipConfig?.skipOutroEnabled == true) {
            if (viewModel.checkAndSkipOutro()) {
                Toast.makeText(context, "已自动跳过片尾", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // 控制栏无操作自动淡出
    LaunchedEffect(showControls, lastInteractionTime, blockingOverlayDialogsOpen, playerState.isPlaying) {
        if (showControls && !blockingOverlayDialogsOpen && playerState.isPlaying) {
            delay(CONTROLS_AUTO_HIDE_MS)
            val elapsed = System.currentTimeMillis() - lastInteractionTime
            if (elapsed >= CONTROLS_AUTO_HIDE_MS && !blockingOverlayDialogsOpen) {
                showControls = false
            }
        }
    }

    // 物理返回键逻辑：横屏优先退回竖屏，弹窗/锁屏逐层收敛，竖屏直接退出
    BackHandler {
        when {
            screenLocked -> {
                screenLocked = false
                showControls = true
                touchControls()
            }
            showLines -> showLines = false
            showEpisodeListDialog -> showEpisodeListDialog = false
            showSpeedDialog -> showSpeedDialog = false
            !portrait -> onRotate()
            else -> exitPlayback()
        }
    }

    // 兼容外接蓝牙键盘 / 耳机媒体键
    DisposableEffect(onRegisterGlobalKeyHandler, screenLocked) {
        onRegisterGlobalKeyHandler { nativeEvent ->
            if (nativeEvent.action != KeyEvent.ACTION_DOWN) return@onRegisterGlobalKeyHandler false
            if (screenLocked) return@onRegisterGlobalKeyHandler nativeEvent.keyCode != KeyEvent.KEYCODE_BACK
            when (nativeEvent.keyCode) {
                KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.KEYCODE_SPACE -> {
                    viewModel.togglePlayPause()
                    true
                }
                KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_MEDIA_REWIND -> {
                    viewModel.seekBackward(seekDurationSeconds * 1000L)
                    true
                }
                KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> {
                    viewModel.seekForward(seekDurationSeconds * 1000L)
                    true
                }
                else -> false
            }
        }
        onDispose { onRegisterGlobalKeyHandler(null) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .then(
                if (portrait && !isInPipMode) {
                    Modifier
                        .background(BackgroundDark)
                        .statusBarsPadding()
                        .navigationBarsPadding()
                } else {
                    Modifier
                }
            )
    ) {
        // 视频画面与手势舞台
        Box(
            modifier = Modifier
                .then(
                    if (portrait && !isInPipMode) {
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                    } else {
                        Modifier.fillMaxSize()
                    }
                )
                .background(Color.Black)
        ) {
            val toggleControlsFromPointer by rememberUpdatedState(newValue = {
                if (!blockingOverlayDialogsOpen) {
                    showControls = !showControls
                    if (showControls) touchControls()
                }
            })

            AndroidView(
                factory = { ctx ->
                    (LayoutInflater.from(ctx)
                        .inflate(R.layout.player_view_texture, null) as PlayerView)
                        .apply {
                            isFocusable = false
                            isFocusableInTouchMode = false
                            descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
                            useController = false
                            resizeMode = resizeOption.mode
                            applyTransparentSubtitleStyle()
                            player = viewModel.getPlayer()
                            viewModel.setPlayerViewForCoverCapture(this)
                        }
                },
                update = { playerView ->
                    viewModel.setPlayerViewForCoverCapture(playerView)
                    if (playerView.resizeMode != resizeOption.mode) {
                        playerView.resizeMode = resizeOption.mode
                    }
                    val currentPlayer = viewModel.getPlayer()
                    if (playerView.player != currentPlayer) {
                        playerView.player = currentPlayer
                    }
                },
                modifier = Modifier.fillMaxSize()
            )

            DisposableEffect(Unit) {
                onDispose {
                    viewModel.releasePlayer()
                    viewModel.setPlayerViewForCoverCapture(null)
                }
            }

            // 手势层：支持全屏任意位置长按 3 倍速（震动反馈）、分区双击（左快退10s / 中暂停 / 右快进10s）、
            // 单指横滑进度预览、左上下滑亮度、右上下滑音量、双指捏合切换铺满/适应
            if (!isInPipMode) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(screenLocked, blockingOverlayDialogsOpen, currentCastUrl, audio, window) {
                            if (blockingOverlayDialogsOpen) return@pointerInput
                            if (screenLocked) {
                                detectTapGestures {
                                    showControls = !showControls
                                    if (showControls) touchControls()
                                }
                                return@pointerInput
                            }
                            coroutineScope {
                                var pendingTap: Job? = null
                                var lastTapTime = 0L
                                var lastTapPosition = Offset.Zero
                                awaitEachGesture {
                                    val down = awaitFirstDown()
                                    val player = viewModel.getPlayer()
                                    val mediaItem = player?.currentMediaItem
                                    val duration = player?.duration ?: 0L
                                    val gestureStartPosition = player?.currentPosition ?: 0L
                                    val startVolume = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
                                    val maxVolume = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                                    val startBrightness = window.attributes.screenBrightness.takeIf { it >= 0f }
                                        ?: (Settings.System.getInt(
                                            context.contentResolver,
                                            Settings.System.SCREEN_BRIGHTNESS,
                                            128
                                        ) / 255f)
                                    var swipe: PlayerSwipe? = null
                                    // 全屏任意区域长按均可触发 3 倍速
                                    var awaitingBoost = player?.isPlaying == true
                                    var previousPlaybackParameters: PlaybackParameters? = null
                                    var pinchCumulativeZoom = 1f

                                    try {
                                        while (true) {
                                            val event = if (awaitingBoost) {
                                                val remaining = down.uptimeMillis +
                                                    viewConfiguration.longPressTimeoutMillis -
                                                    SystemClock.uptimeMillis()
                                                if (remaining > 0) {
                                                    withTimeoutOrNull(remaining) { awaitPointerEvent() }
                                                } else {
                                                    null
                                                }
                                            } else {
                                                awaitPointerEvent()
                                            }

                                            // 长按超时到点 → 启动 3.0x 倍速快进 + 触觉反馈
                                            if (event == null) {
                                                awaitingBoost = false
                                                if (player?.isPlaying == true && player.currentMediaItem == mediaItem) {
                                                    val previous = player.playbackParameters
                                                    previousPlaybackParameters = previous
                                                    player.playbackParameters = previous.withSpeed(3f)
                                                    isLongPressBoosting = true
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                }
                                                continue
                                            }

                                            // 双指捏合缩放画面（20:9 全面屏快速铺满去黑边）
                                            if (event.changes.size >= 2) {
                                                awaitingBoost = false
                                                pendingTap?.cancel()
                                                val zoomChange = event.calculateZoom()
                                                pinchCumulativeZoom *= zoomChange
                                                if (pinchCumulativeZoom > 1.16f && resizeOption != VideoResizeOption.ZOOM) {
                                                    resizeOption = VideoResizeOption.ZOOM
                                                    transientCenterHint = "画面已铺满"
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    pinchCumulativeZoom = 1f
                                                } else if (pinchCumulativeZoom < 0.86f && resizeOption != VideoResizeOption.FIT) {
                                                    resizeOption = VideoResizeOption.FIT
                                                    transientCenterHint = "画面已适应"
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    pinchCumulativeZoom = 1f
                                                }
                                                event.changes.forEach { it.consume() }
                                                continue
                                            }

                                            val change = event.changes.firstOrNull() ?: break
                                            if (change.id != down.id || change.isConsumed) break

                                            if (!change.pressed) {
                                                if (swipe == null && previousPlaybackParameters == null) {
                                                    val elapsed = change.uptimeMillis - lastTapTime
                                                    if (pendingTap?.isActive == true &&
                                                        elapsed in viewConfiguration.doubleTapMinTimeMillis..viewConfiguration.doubleTapTimeoutMillis &&
                                                        (change.position - lastTapPosition).getDistance() <= viewConfiguration.touchSlop * 4
                                                    ) {
                                                        pendingTap?.cancel()
                                                        pendingTap = null
                                                        val widthPx = size.width.coerceAtLeast(1)
                                                        when {
                                                            change.position.x < widthPx * 0.28f -> {
                                                                viewModel.seekBackward(DOUBLE_TAP_SEEK_MS)
                                                                transientCenterHint = "⏪ 快退 10 秒"
                                                            }
                                                            change.position.x > widthPx * 0.72f -> {
                                                                viewModel.seekForward(DOUBLE_TAP_SEEK_MS)
                                                                transientCenterHint = "⏩ 快进 10 秒"
                                                            }
                                                            else -> {
                                                                viewModel.togglePlayPause()
                                                            }
                                                        }
                                                    } else {
                                                        pendingTap?.cancel()
                                                        lastTapTime = change.uptimeMillis
                                                        lastTapPosition = change.position
                                                        pendingTap = launch {
                                                            delay(viewConfiguration.doubleTapTimeoutMillis)
                                                            toggleControlsFromPointer()
                                                        }
                                                    }
                                                } else if (swipe == PlayerSwipe.SEEK && player?.currentMediaItem == mediaItem) {
                                                    swipeSeekPosition?.let(viewModel::seekTo)
                                                }
                                                change.consume()
                                                break
                                            }

                                            if (previousPlaybackParameters != null) {
                                                change.consume()
                                                continue
                                            }

                                            val delta = change.position - down.position
                                            if (swipe == null) {
                                                if (delta.getDistance() < viewConfiguration.touchSlop) continue
                                                awaitingBoost = false
                                                pendingTap?.cancel()
                                                swipe = when {
                                                    abs(delta.x) >= abs(delta.y) -> PlayerSwipe.SEEK
                                                    down.position.x < size.width / 2f -> PlayerSwipe.BRIGHTNESS
                                                    else -> PlayerSwipe.VOLUME
                                                }
                                            }
                                            change.consume()
                                            touchControls()

                                            when (swipe) {
                                                PlayerSwipe.SEEK -> {
                                                    if (duration > 0 && player?.isCurrentMediaItemSeekable == true) {
                                                        val seekSpan = minOf(duration, 120_000L)
                                                        val offset = (delta.x.toDouble() / size.width.coerceAtLeast(1) * seekSpan).toLong()
                                                        swipeSeekPosition = (gestureStartPosition + offset).coerceIn(0L, duration)
                                                    }
                                                }
                                                PlayerSwipe.BRIGHTNESS -> {
                                                    val level = (startBrightness - delta.y / size.height.coerceAtLeast(1)).coerceIn(0.01f, 1f)
                                                    window.attributes = window.attributes.apply { screenBrightness = level }
                                                    swipeAdjustment = "亮度 ${(level * 100).roundToInt()}%"
                                                }
                                                PlayerSwipe.VOLUME -> {
                                                    if (maxVolume > 0) {
                                                        val level = (startVolume - delta.y / size.height.coerceAtLeast(1) * maxVolume)
                                                            .roundToInt().coerceIn(0, maxVolume)
                                                        if (level != audio.getStreamVolume(AudioManager.STREAM_MUSIC)) {
                                                            audio.setStreamVolume(AudioManager.STREAM_MUSIC, level, 0)
                                                        }
                                                        val actualVolume = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
                                                        swipeAdjustment = "音量 ${(actualVolume * 100f / maxVolume).roundToInt()}%"
                                                    }
                                                }
                                            }
                                        }
                                    } finally {
                                        previousPlaybackParameters?.let { previous ->
                                            if (viewModel.getPlayer() === player) {
                                                player?.playbackParameters = previous
                                            }
                                        }
                                        isLongPressBoosting = false
                                        swipeSeekPosition = null
                                        swipeAdjustment = null
                                    }
                                }
                            }
                        }
                )
            }

            // 顶部中央长按 3 倍速呼吸胶囊
            androidx.compose.animation.AnimatedVisibility(
                visible = isLongPressBoosting && !isInPipMode,
                enter = fadeIn(tween(120)),
                exit = fadeOut(tween(120)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 18.dp)
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.Black.copy(alpha = 0.72f))
                        .border(0.8.dp, PrimaryYellow.copy(alpha = 0.65f), RoundedCornerShape(50))
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Bolt,
                        contentDescription = null,
                        tint = PrimaryYellow,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "3.0× 倍速播放中",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryYellow
                    )
                }
            }

            // 手势调节/双击快进退中央反馈胶囊
            val seekPreview = swipeSeekPosition
            val centerOverlayText = when {
                seekPreview != null && playerState.duration > 0 ->
                    "${formatDuration(seekPreview)} / ${formatDuration(playerState.duration)}"
                swipeAdjustment != null -> swipeAdjustment
                transientCenterHint != null -> transientCenterHint
                else -> null
            }
            if (centerOverlayText != null && !isInPipMode) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black.copy(alpha = 0.74f))
                        .border(0.6.dp, GlassBorder, RoundedCornerShape(12.dp))
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = centerOverlayText,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
            }

            // 控制栏隐藏时滑动进度的底部极简指示条
            if (seekPreview != null && !showControls && playerState.duration > 0 && !isInPipMode) {
                val progress = (seekPreview.toDouble() / playerState.duration).toFloat().coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(Color.White.copy(alpha = 0.2f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .fillMaxHeight()
                            .background(PrimaryYellow)
                    )
                }
            }

            // 暂停状态中央轻透播放图标
            if (!isInPipMode && !screenLocked && !showBufferingOverlay &&
                !playerState.isPlaying && playerState.type == PlayerState.Type.READY
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f))
                        .border(0.8.dp, GlassBorder, CircleShape)
                        .bounceClick(pressedScale = 0.9f) { viewModel.togglePlayPause() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "继续播放",
                        tint = PrimaryYellow,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }

            // 缓冲与解析加载浮层（实时显示独立网速）
            if (showBufferingOverlay && !isInPipMode) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.Black.copy(alpha = 0.66f))
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(28.dp),
                        color = PrimaryYellow,
                        strokeWidth = 2.5.dp
                    )
                    Text(
                        text = if (isLoadingMedia) "正在解析播放源…" else "正在缓冲…",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary
                    )
                    NetworkSpeedReadout()
                }
            }

            // 竖屏视频画面左上角快捷返回 + 右上角小窗按钮
            if (portrait && !isInPipMode) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = showControls,
                    enter = fadeIn(tween(160)),
                    exit = fadeOut(tween(160)),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        PlayerCircleIconButton(
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            description = "返回",
                            onClick = exitPlayback,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp)
                        )
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (canEnterPip) {
                                PlayerCircleIconButton(
                                    icon = Icons.Default.PictureInPictureAlt,
                                    description = "小窗播放",
                                    onClick = { onEnterPip() }
                                )
                            }
                            PlayerCircleIconButton(
                                icon = Icons.Default.Cast,
                                description = "投屏",
                                tint = PrimaryYellow,
                                onClick = {
                                    viewModel.pause()
                                    showCastDialog = true
                                }
                            )
                        }
                    }
                }
            }

            // 横屏全屏顶栏（带挖孔安全边距与丝滑淡入淡出）
            androidx.compose.animation.AnimatedVisibility(
                visible = !portrait && !isInPipMode && showControls && !screenLocked,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(180)),
                modifier = Modifier.align(Alignment.TopCenter)
            ) {
                LandscapePlayerTopBar(
                    title = currentTitle.orEmpty(),
                    episodeTitle = currentEpisodeTitle,
                    batteryPercent = batteryPercent,
                    canCache = mediaId != null && !playingOffline && currentCastUrl.isNotBlank() &&
                        (currentDownload == null || currentDownload.status == OfflineDownloadStatus.FAILED),
                    cacheStatusLabel = currentDownload?.statusLabel(),
                    showLineSwitcher = mediaId != null && !playingOffline,
                    canEnterPip = canEnterPip,
                    onBack = onRotate,
                    onCacheClick = {
                        if (mediaId != null) {
                            downloadsViewModel.enqueue(
                                mediaId,
                                currentTitle.orEmpty(),
                                null,
                                listOf(CacheEpisode(sessionEpisodeId, currentEpisodeTitle, currentCastUrl))
                            ) { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
                        }
                        touchControls()
                    },
                    onOpenLines = {
                        playbackLines = null
                        showLines = true
                        touchControls()
                    },
                    onEnterPip = { onEnterPip() },
                    onCast = {
                        viewModel.pause()
                        showCastDialog = true
                        touchControls()
                    }
                )
            }

            // 横屏屏幕锁按钮（防误触）
            androidx.compose.animation.AnimatedVisibility(
                visible = !portrait && !isInPipMode && showControls,
                enter = fadeIn(tween(160)),
                exit = fadeOut(tween(160)),
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .displayCutoutPadding()
                    .padding(start = 16.dp)
            ) {
                PlayerCircleIconButton(
                    icon = if (screenLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                    description = if (screenLocked) "解锁屏幕" else "锁定屏幕",
                    tint = if (screenLocked) PrimaryYellow else Color.White,
                    onClick = {
                        screenLocked = !screenLocked
                        showControls = !screenLocked
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        touchControls()
                    }
                )
            }

            // 横屏全屏底栏
            androidx.compose.animation.AnimatedVisibility(
                visible = !portrait && !isInPipMode && showControls && !screenLocked,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(180)),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                LandscapePlayerBottomControls(
                    playerState = seekPreview?.let { playerState.copy(currentPosition = it) } ?: playerState,
                    currentSpeed = currentSpeed,
                    resizeOption = resizeOption,
                    hasEpisodes = episodeList.isNotEmpty(),
                    onPlayPause = {
                        viewModel.togglePlayPause()
                        touchControls()
                    },
                    onSeekTo = { pos ->
                        viewModel.seekTo(pos)
                        touchControls()
                    },
                    onSkipPrevious = {
                        viewModel.seekToPrevious()
                        touchControls()
                    },
                    onSkipNext = {
                        viewModel.seekToNext()
                        touchControls()
                    },
                    onCycleResize = {
                        resizeOption = resizeOption.next()
                        transientCenterHint = "画面：${resizeOption.label}"
                        touchControls()
                    },
                    onShowSpeedDialog = {
                        showSpeedDialog = true
                        touchControls()
                    },
                    onShowEpisodeList = {
                        showEpisodeListDialog = true
                        touchControls()
                    },
                    onExitFullscreen = {
                        onRotate()
                        touchControls()
                    },
                    onTouchInteraction = ::touchControls
                )
            }
        }

        // 竖屏下方详情与选集工作台
        if (portrait && !isInPipMode) {
            val sortedEpisodes = remember(episodeList) { episodeList.sortedBy { it.episodeNumber } }
            val selectedIdx = sortedEpisodes.indexOfFirst { it.id == sessionEpisodeId }

            PortraitPlaybackControlsBar(
                playerState = playerState,
                canPlayNext = selectedIdx >= 0 && selectedIdx < sortedEpisodes.lastIndex,
                onTogglePlayback = viewModel::togglePlayPause,
                onNext = viewModel::seekToNext,
                onSeek = viewModel::seekTo,
                onFullscreen = onRotate
            )

            PortraitInfoAndEpisodesPane(
                title = currentTitle.orEmpty(),
                episodeTitle = currentEpisodeTitle,
                overview = overview,
                mediaId = mediaId,
                currentSpeed = currentSpeed,
                resizeOption = resizeOption,
                playingOffline = playingOffline,
                currentCastUrl = currentCastUrl,
                currentDownloadStatus = currentDownload?.status,
                currentDownloadLabel = currentDownload?.statusLabel(),
                sortedEpisodes = sortedEpisodes,
                sessionEpisodeId = sessionEpisodeId,
                cachedEpisodeIds = cachedEpisodeIds,
                onOpenSpeed = { showSpeedDialog = true },
                onCycleResize = { resizeOption = resizeOption.next() },
                onOpenLines = {
                    playbackLines = null
                    showLines = true
                },
                onCacheCurrent = {
                    if (mediaId != null) {
                        downloadsViewModel.enqueue(
                            mediaId,
                            currentTitle.orEmpty(),
                            null,
                            listOf(CacheEpisode(sessionEpisodeId, currentEpisodeTitle, currentCastUrl))
                        ) { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
                    }
                },
                onOpenAllEpisodes = { showEpisodeListDialog = true },
                onSelectEpisode = ::selectEpisode,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
        }
    }

    // 切换线路弹窗
    LaunchedEffect(showLines) {
        if (showLines) {
            playbackLines = try {
                viewModel.getPlaybackLines()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                emptyList()
            }
        }
    }

    if (showLines) {
        LineSwitcherDialog(
            lines = playbackLines,
            onDismiss = { showLines = false },
            onSelectLine = { line ->
                showLines = false
                showErrorDialog = false
                touchControls()
                if (!line.active && mediaId != null) {
                    uiScope.launch {
                        val position = viewModel.getPlayer()?.currentPosition ?: 0L
                        viewModel.saveWatchProgressBeforeEpisodeSelectionSwitch()
                        val episode = line.episode
                        viewModel.setMediaInfo(mediaId, episode.id)
                        sessionEpisodeId = episode.id
                        currentCastUrl = episode.path
                        viewModel.prepareMedia(episode.path, currentTitle, currentEpisodeTitle, position)
                        episodeList = viewModel.getEpisodeList()
                    }
                }
            }
        )
    }

    // 选集面板（支持 1-40 / 41-80 区间分段 + 正倒序 + 已缓存标记）
    if (showEpisodeListDialog && episodeList.isNotEmpty()) {
        MobilePlayerEpisodeDialog(
            episodes = episodeList,
            currentEpisodeId = sessionEpisodeId,
            cachedEpisodeIds = cachedEpisodeIds,
            onDismiss = { showEpisodeListDialog = false },
            onSelectEpisode = ::selectEpisode
        )
    }

    // 倍速选择弹窗
    if (showSpeedDialog) {
        MobileSpeedSelectionDialog(
            speeds = availableSpeeds,
            currentSpeed = currentSpeed,
            onDismiss = { showSpeedDialog = false },
            onSelect = { speed ->
                viewModel.setPlaybackSpeed(speed)
                currentSpeed = speed
                showSpeedDialog = false
            }
        )
    }

    // 投屏设备弹窗
    val seriesTitle = currentTitle ?: title.orEmpty()
    val castEpisodes = remember(episodeList, seriesTitle) {
        episodeList.sortedBy { it.episodeNumber }.map { episode ->
            val label = EpisodeLabelFormatter.build(episode.episodeNumber, episode.title, seriesTitle)
            CastEpisode(
                id = episode.id,
                title = "$seriesTitle $label".trim(),
                url = episode.path.orEmpty()
            )
        }
    }
    CastDeviceDialog(
        show = showCastDialog,
        mediaTitle = if (!currentEpisodeTitle.isNullOrBlank()) {
            "${currentTitle ?: title.orEmpty()} $currentEpisodeTitle"
        } else {
            currentTitle ?: title.orEmpty()
        },
        mediaUrl = currentCastUrl,
        onDismiss = { showCastDialog = false },
        getStartPositionMs = { viewModel.getPlayer()?.currentPosition ?: 0L },
        episodes = castEpisodes,
        currentEpisodeId = sessionEpisodeId
    )

    // 播放失败恢复弹窗（支持直接换线，不用退回详情页重进）
    if (showErrorDialog && !isInPipMode) {
        MobilePlaybackErrorDialog(
            errorMessage = errorMessage,
            canSwitchLine = mediaId != null && !playingOffline,
            onSwitchLine = {
                showErrorDialog = false
                playbackLines = null
                showLines = true
            },
            onRetry = {
                showErrorDialog = false
                viewModel.retryCurrentMedia()
            },
            onExit = exitPlayback
        )
    }
}

@Composable
private fun PlayerCircleIconButton(
    icon: ImageVector,
    description: String,
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.52f))
            .border(0.6.dp, GlassBorder, CircleShape)
            .bounceClick(pressedScale = 0.9f, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun LandscapePlayerTopBar(
    title: String,
    episodeTitle: String?,
    batteryPercent: Int?,
    canCache: Boolean,
    cacheStatusLabel: String?,
    showLineSwitcher: Boolean,
    canEnterPip: Boolean,
    onBack: () -> Unit,
    onCacheClick: () -> Unit,
    onOpenLines: () -> Unit,
    onEnterPip: () -> Unit,
    onCast: () -> Unit
) {
    var currentTime by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        while (true) {
            currentTime = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            delay(30_000L)
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color.Black.copy(alpha = 0.76f), Color.Transparent)
                )
            )
            .displayCutoutPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PlayerCircleIconButton(
            icon = Icons.AutoMirrored.Filled.ArrowBack,
            description = "退出全屏",
            onClick = onBack
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            val fullTitle = if (!episodeTitle.isNullOrBlank()) "$title · $episodeTitle" else title
            Text(
                text = fullTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = currentTime,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.72f)
                )
                batteryPercent?.let { pct ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.BatteryStd,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.75f),
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "$pct%",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.75f)
                        )
                    }
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NetworkSpeedReadout()

            if (canCache) {
                LandscapeTopActionPill(label = "缓存", onClick = onCacheClick)
            } else if (!cacheStatusLabel.isNullOrBlank()) {
                PlaybackReadout(text = cacheStatusLabel)
            }

            if (showLineSwitcher) {
                LandscapeTopActionPill(label = "换源", onClick = onOpenLines)
            }

            if (canEnterPip) {
                PlayerCircleIconButton(
                    icon = Icons.Default.PictureInPictureAlt,
                    description = "小窗",
                    onClick = onEnterPip
                )
            }

            PlayerCircleIconButton(
                icon = Icons.Default.Cast,
                description = "投屏",
                tint = PrimaryYellow,
                onClick = onCast
            )
        }
    }
}

@Composable
private fun LandscapeTopActionPill(
    label: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color.Black.copy(alpha = 0.56f))
            .border(0.6.dp, GlassBorder, RoundedCornerShape(50))
            .bounceClick(pressedScale = 0.92f, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = Color.White
        )
    }
}

@Composable
private fun LandscapePlayerBottomControls(
    playerState: PlayerState,
    currentSpeed: Float,
    resizeOption: VideoResizeOption,
    hasEpisodes: Boolean,
    onPlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onCycleResize: () -> Unit,
    onShowSpeedDialog: () -> Unit,
    onShowEpisodeList: () -> Unit,
    onExitFullscreen: () -> Unit,
    onTouchInteraction: () -> Unit
) {
    val density = LocalDensity.current
    val progress = if (playerState.duration > 0) {
        (playerState.currentPosition.toFloat() / playerState.duration.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val bufferedProgress = if (playerState.duration > 0) {
        val bufferedMs = maxOf(playerState.bufferedPosition, playerState.prefetchedEndPositionMs)
        (bufferedMs.toFloat() / playerState.duration.toFloat()).coerceIn(0f, 1f)
    } else 0f

    var barWidthPx by remember { mutableStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableStateOf(0f) }
    val displayFraction = if (isDragging) dragFraction else progress
    val displayPosMs = if (isDragging) {
        (playerState.duration * dragFraction).toLong()
    } else {
        playerState.currentPosition
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.84f))
                )
            )
            .displayCutoutPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        // 可点击与平滑拖拽进度条
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .onSizeChanged { barWidthPx = it.width.toFloat() }
                .pointerInput(playerState.duration, barWidthPx) {
                    detectTapGestures { offset ->
                        if (playerState.duration > 0 && barWidthPx > 0f) {
                            val fraction = (offset.x / barWidthPx).coerceIn(0f, 1f)
                            onSeekTo((playerState.duration * fraction).toLong())
                            onTouchInteraction()
                        }
                    }
                }
                .pointerInput(playerState.duration, barWidthPx) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            if (playerState.duration > 0 && barWidthPx > 0f) {
                                isDragging = true
                                dragFraction = (offset.x / barWidthPx).coerceIn(0f, 1f)
                                onTouchInteraction()
                            }
                        },
                        onHorizontalDrag = { change, _ ->
                            if (playerState.duration > 0 && barWidthPx > 0f) {
                                change.consume()
                                dragFraction = (change.position.x / barWidthPx).coerceIn(0f, 1f)
                                onTouchInteraction()
                            }
                        },
                        onDragEnd = {
                            if (isDragging && playerState.duration > 0) {
                                onSeekTo((playerState.duration * dragFraction).toLong())
                            }
                            isDragging = false
                            onTouchInteraction()
                        },
                        onDragCancel = { isDragging = false }
                    )
                },
            contentAlignment = Alignment.CenterStart
        ) {
            val trackHeight = if (isDragging) 6.dp else 4.dp
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(trackHeight)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color.White.copy(alpha = 0.22f))
            ) {
                if (bufferedProgress > displayFraction) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(bufferedProgress)
                            .fillMaxHeight()
                            .background(Color.White.copy(alpha = 0.45f))
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth(displayFraction)
                        .fillMaxHeight()
                        .background(PrimaryYellow)
                )
            }
            if (barWidthPx > 0f) {
                val thumbSize = if (isDragging) 16.dp else 12.dp
                val thumbOffset = with(density) {
                    ((barWidthPx * displayFraction) - (thumbSize.toPx() / 2f)).coerceAtLeast(0f).toDp()
                }
                Box(
                    modifier = Modifier
                        .offset(x = thumbOffset)
                        .size(thumbSize)
                        .clip(CircleShape)
                        .background(PrimaryYellow)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                PlayerCircleIconButton(
                    icon = Icons.Default.SkipPrevious,
                    description = "上一集",
                    onClick = onSkipPrevious
                )
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(PrimaryYellow)
                        .bounceClick(pressedScale = 0.9f, onClick = onPlayPause),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (playerState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (playerState.isPlaying) "暂停" else "播放",
                        tint = OnPrimaryDark,
                        modifier = Modifier.size(24.dp)
                    )
                }
                PlayerCircleIconButton(
                    icon = Icons.Default.SkipNext,
                    description = "下一集",
                    onClick = onSkipNext
                )

                Text(
                    text = "${formatDuration(displayPosMs)} / ${formatDuration(playerState.duration)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White.copy(alpha = 0.9f)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LandscapeTopActionPill(
                    label = "画面:${resizeOption.label}",
                    onClick = onCycleResize
                )
                LandscapeTopActionPill(
                    label = "${currentSpeed}×",
                    onClick = onShowSpeedDialog
                )
                if (hasEpisodes) {
                    LandscapeTopActionPill(
                        label = "选集",
                        onClick = onShowEpisodeList
                    )
                }
                PlayerCircleIconButton(
                    icon = Icons.Default.FullscreenExit,
                    description = "竖屏",
                    onClick = onExitFullscreen
                )
            }
        }
    }
}

@Composable
private fun PortraitPlaybackControlsBar(
    playerState: PlayerState,
    canPlayNext: Boolean,
    onTogglePlayback: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onFullscreen: () -> Unit
) {
    val duration = playerState.duration.coerceAtLeast(0L)
    var scrubPosition by remember(duration) { mutableStateOf<Long?>(null) }
    val position = (scrubPosition ?: playerState.currentPosition).coerceAtLeast(0L)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(SurfaceDark)
            .padding(horizontal = 10.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .bounceClick(pressedScale = 0.88f, onClick = onTogglePlayback),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (playerState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = if (playerState.isPlaying) "暂停" else "播放",
                tint = PrimaryYellow,
                modifier = Modifier.size(22.dp)
            )
        }

        if (canPlayNext) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .bounceClick(pressedScale = 0.88f, onClick = onNext),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.SkipNext,
                    contentDescription = "下一集",
                    tint = TextPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Text(
            text = formatDuration(position),
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )

        Slider(
            value = if (duration > 0) (position.toDouble() / duration).toFloat().coerceIn(0f, 1f) else 0f,
            onValueChange = { scrubPosition = (it.toDouble() * duration).toLong() },
            onValueChangeFinished = {
                scrubPosition?.let(onSeek)
                scrubPosition = null
            },
            modifier = Modifier.weight(1f),
            enabled = duration > 0,
            colors = SliderDefaults.colors(
                thumbColor = PrimaryYellow,
                activeTrackColor = PrimaryYellow,
                inactiveTrackColor = SurfaceVariant
            )
        )

        Text(
            text = formatDuration(duration),
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted
        )

        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .bounceClick(pressedScale = 0.88f, onClick = onFullscreen),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Fullscreen,
                contentDescription = "全屏播放",
                tint = TextPrimary,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun PortraitInfoAndEpisodesPane(
    title: String,
    episodeTitle: String?,
    overview: String?,
    mediaId: String?,
    currentSpeed: Float,
    resizeOption: VideoResizeOption,
    playingOffline: Boolean,
    currentCastUrl: String,
    currentDownloadStatus: String?,
    currentDownloadLabel: String?,
    sortedEpisodes: List<PlayerViewModel.EpisodeListItem>,
    sessionEpisodeId: String?,
    cachedEpisodeIds: Set<String>,
    onOpenSpeed: () -> Unit,
    onCycleResize: () -> Unit,
    onOpenLines: () -> Unit,
    onCacheCurrent: () -> Unit,
    onOpenAllEpisodes: () -> Unit,
    onSelectEpisode: (PlayerViewModel.EpisodeListItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val selectedIdx = remember(sortedEpisodes, sessionEpisodeId) {
        sortedEpisodes.indexOfFirst { it.id == sessionEpisodeId }
    }
    LaunchedEffect(sortedEpisodes, selectedIdx) {
        if (selectedIdx >= 0) {
            runCatching { listState.scrollToItem((selectedIdx - 1).coerceAtLeast(0)) }
        }
    }

    var overviewExpanded by remember(mediaId) { mutableStateOf(false) }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            if (!episodeTitle.isNullOrBlank()) {
                Text(
                    text = "当前播放：$episodeTitle",
                    style = MaterialTheme.typography.labelMedium,
                    color = PrimaryYellow
                )
            }
        }

        // 竖屏快捷工具胶囊条（倍速 / 画面比例 / 换源 / 缓存）
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                MobileSelectableChip(
                    label = "倍速 ${currentSpeed}×",
                    selected = currentSpeed != 1.0f,
                    compact = true,
                    onClick = onOpenSpeed
                )
            }
            item {
                MobileSelectableChip(
                    label = "画面:${resizeOption.label}",
                    selected = resizeOption != VideoResizeOption.FIT,
                    compact = true,
                    leadingIcon = Icons.Default.AspectRatio,
                    onClick = onCycleResize
                )
            }
            if (mediaId != null && !playingOffline) {
                item {
                    MobileSelectableChip(
                        label = "切换线路",
                        selected = false,
                        compact = true,
                        leadingIcon = Icons.Default.SwapHoriz,
                        onClick = onOpenLines
                    )
                }
                if (currentCastUrl.isNotBlank()) {
                    val canCache = currentDownloadStatus == null ||
                        currentDownloadStatus == OfflineDownloadStatus.FAILED
                    item {
                        MobileSelectableChip(
                            label = if (canCache) "缓存本集" else (currentDownloadLabel ?: "已缓存"),
                            selected = !canCache,
                            enabled = canCache,
                            compact = true,
                            leadingIcon = Icons.Default.Download,
                            onClick = onCacheCurrent
                        )
                    }
                }
            }
        }

        if (sortedEpisodes.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "选集",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = "全部 ${sortedEpisodes.size} 集 >",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = PrimaryYellow,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .bounceClick(pressedScale = 0.94f, onClick = onOpenAllEpisodes)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                LazyRow(
                    state = listState,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(sortedEpisodes, key = { it.id }) { episode ->
                        val active = episode.id == sessionEpisodeId
                        val isCached = episode.id in cachedEpisodeIds
                        val shape = RoundedCornerShape(10.dp)
                        Box(
                            modifier = Modifier
                                .height(42.dp)
                                .widthIn(min = 66.dp)
                                .clip(shape)
                                .background(if (active) PrimaryYellow else SurfaceDark)
                                .border(
                                    0.6.dp,
                                    if (active) PrimaryYellow else CardBorderSubtle,
                                    shape
                                )
                                .bounceClick(pressedScale = 0.94f) { onSelectEpisode(episode) }
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = EpisodeLabelFormatter.cellLabel(episode.episodeNumber, episode.title),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) OnPrimaryDark else TextPrimary,
                                maxLines = 1
                            )
                            if (isCached) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(if (active) OnPrimaryDark else SecondaryGreen)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 剧情简介卡片
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(SurfaceDark)
                .border(0.6.dp, CardBorderSubtle, RoundedCornerShape(14.dp))
                .animateContentSize()
                .bounceClick(
                    enabled = overview.orEmpty().length > 60,
                    pressedScale = 0.99f,
                    debounceMs = 0L,
                    showRipple = false,
                    onClick = { overviewExpanded = !overviewExpanded }
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "剧情简介",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                if (overview.orEmpty().length > 60) {
                    Text(
                        text = if (overviewExpanded) "收起" else "展开",
                        style = MaterialTheme.typography.labelSmall,
                        color = PrimaryYellow
                    )
                }
            }
            Text(
                text = overview?.ifBlank { "暂无简介" }
                    ?: if (mediaId == null) "暂无简介" else "正在加载简介…",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                maxLines = if (overviewExpanded) Int.MAX_VALUE else 3,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun LineSwitcherDialog(
    lines: List<MacCmsPlayerHelper.PlaybackLine>?,
    onDismiss: () -> Unit,
    onSelectLine: (MacCmsPlayerHelper.PlaybackLine) -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 380.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(SurfaceDark)
                .border(0.8.dp, GlassBorder, RoundedCornerShape(20.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "切换播放线路",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )

            when {
                lines == null -> {
                    Row(
                        modifier = Modifier.padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = PrimaryYellow,
                            strokeWidth = 2.dp
                        )
                        Text("正在检测可用线路…", color = TextSecondary)
                    }
                }
                lines.isEmpty() -> {
                    Text(
                        text = "当前影片没有其它可切换线路",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
                else -> {
                    Column(
                        modifier = Modifier
                            .heightIn(max = 300.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        lines.forEach { line ->
                            val shape = RoundedCornerShape(12.dp)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(shape)
                                    .background(
                                        if (line.active) PrimaryYellow.copy(alpha = 0.16f) else SurfaceVariant
                                    )
                                    .border(
                                        width = if (line.active) 1.dp else 0.5.dp,
                                        color = if (line.active) PrimaryYellow else CardBorderSubtle,
                                        shape = shape
                                    )
                                    .bounceClick(pressedScale = 0.98f) { onSelectLine(line) }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = line.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = if (line.active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (line.active) PrimaryYellow else TextPrimary
                                )
                                if (line.active) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "当前线路",
                                        tint = PrimaryYellow,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            MobileSecondaryButton(
                text = "关闭",
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun MobilePlayerEpisodeDialog(
    episodes: List<PlayerViewModel.EpisodeListItem>,
    currentEpisodeId: String?,
    cachedEpisodeIds: Set<String>,
    onDismiss: () -> Unit,
    onSelectEpisode: (PlayerViewModel.EpisodeListItem) -> Unit
) {
    val sortedAsc = remember(episodes) { episodes.sortedBy { it.episodeNumber } }
    val rangeChunks = remember(sortedAsc) { sortedAsc.chunked(PLAYER_EPISODE_RANGE_SIZE) }
    val initialChunk = remember(rangeChunks, currentEpisodeId) {
        rangeChunks.indexOfFirst { chunk -> chunk.any { it.id == currentEpisodeId } }.coerceAtLeast(0)
    }
    var selectedRange by remember(rangeChunks) { mutableIntStateOf(initialChunk) }
    var descending by remember { mutableStateOf(false) }

    val displayChunk = remember(rangeChunks, selectedRange, descending) {
        val base = rangeChunks.getOrNull(selectedRange.coerceIn(0, (rangeChunks.size - 1).coerceAtLeast(0))).orEmpty()
        if (descending) base.asReversed() else base
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .heightIn(max = 500.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(SurfaceDark)
                .border(0.8.dp, GlassBorder, RoundedCornerShape(20.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "选集 (${sortedAsc.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                MobileSelectableChip(
                    label = if (descending) "倒序" else "正序",
                    selected = false,
                    compact = true,
                    leadingIcon = Icons.Default.SwapVert,
                    onClick = { descending = !descending }
                )
            }

            if (rangeChunks.size > 1) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(rangeChunks) { idx, chunk ->
                        val start = idx * PLAYER_EPISODE_RANGE_SIZE + 1
                        val end = idx * PLAYER_EPISODE_RANGE_SIZE + chunk.size
                        MobileSelectableChip(
                            label = "$start-$end",
                            selected = idx == selectedRange,
                            compact = true,
                            onClick = { selectedRange = idx }
                        )
                    }
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 72.dp),
                modifier = Modifier.weight(1f, fill = false),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(displayChunk, key = { it.id }) { ep ->
                    val selected = ep.id == currentEpisodeId
                    val isCached = ep.id in cachedEpisodeIds
                    val shape = RoundedCornerShape(10.dp)
                    Box(
                        modifier = Modifier
                            .height(42.dp)
                            .clip(shape)
                            .background(if (selected) PrimaryYellow else SurfaceVariant)
                            .bounceClick(pressedScale = 0.94f) {
                                if (selected) onDismiss() else onSelectEpisode(ep)
                            }
                            .padding(horizontal = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = EpisodeLabelFormatter.cellLabel(ep.episodeNumber, ep.title),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) OnPrimaryDark else TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        if (isCached) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(4.dp)
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) OnPrimaryDark else SecondaryGreen)
                            )
                        }
                    }
                }
            }

            MobileSecondaryButton(
                text = "关闭",
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun MobileSpeedSelectionDialog(
    speeds: List<Float>,
    currentSpeed: Float,
    onDismiss: () -> Unit,
    onSelect: (Float) -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 360.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(SurfaceDark)
                .border(0.8.dp, GlassBorder, RoundedCornerShape(20.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "播放倍速",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )

            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(speeds) { speed ->
                    val selected = speed == currentSpeed
                    val shape = RoundedCornerShape(10.dp)
                    Box(
                        modifier = Modifier
                            .height(44.dp)
                            .clip(shape)
                            .background(if (selected) PrimaryYellow else SurfaceVariant)
                            .bounceClick(pressedScale = 0.94f, haptic = true) { onSelect(speed) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (speed == 1.0f) "1.0× 正常" else "${speed}×",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) OnPrimaryDark else TextPrimary
                        )
                    }
                }
            }

            MobileSecondaryButton(
                text = "关闭",
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun MobilePlaybackErrorDialog(
    errorMessage: String,
    canSwitchLine: Boolean,
    onSwitchLine: () -> Unit,
    onRetry: () -> Unit,
    onExit: () -> Unit
) {
    Dialog(onDismissRequest = onExit) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 380.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(SurfaceDark)
                .border(0.8.dp, GlassBorder, RoundedCornerShape(20.dp))
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.ErrorOutline,
                contentDescription = null,
                tint = ErrorRed,
                modifier = Modifier.size(38.dp)
            )
            Text(
                text = "播放遇到问题",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MobileSecondaryButton(
                    text = "退出",
                    onClick = onExit,
                    modifier = Modifier.weight(1f)
                )
                if (canSwitchLine) {
                    MobileSecondaryButton(
                        text = "切换线路",
                        active = true,
                        onClick = onSwitchLine,
                        modifier = Modifier.weight(1.1f)
                    )
                }
                MobilePrimaryButton(
                    text = "重试",
                    onClick = onRetry,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

private fun formatDuration(durationMs: Long): String {
    if (durationMs <= 0) return "00:00"
    val hours = TimeUnit.MILLISECONDS.toHours(durationMs)
    val minutes = TimeUnit.MILLISECONDS.toMinutes(durationMs) % 60
    val seconds = TimeUnit.MILLISECONDS.toSeconds(durationMs) % 60
    return if (hours > 0) {
        String.format("%02d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%02d:%02d", minutes, seconds)
    }
}
