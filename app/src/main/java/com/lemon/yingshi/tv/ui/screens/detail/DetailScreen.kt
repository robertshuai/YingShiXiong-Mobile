package com.lemon.yingshi.tv.ui.screens.detail

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import com.lemon.yingshi.tv.data.remote.model.MacCmsIds
import com.lemon.yingshi.tv.domain.model.MediaType
import com.lemon.yingshi.tv.ui.components.CastDeviceDialog
import com.lemon.yingshi.tv.ui.components.CastEpisode
import com.lemon.yingshi.tv.ui.components.MobileEmptyState
import com.lemon.yingshi.tv.ui.components.MobilePrimaryButton
import com.lemon.yingshi.tv.ui.components.MobileSecondaryButton
import com.lemon.yingshi.tv.ui.components.MobileSelectableChip
import com.lemon.yingshi.tv.ui.components.VodPosterImage
import com.lemon.yingshi.tv.ui.components.bounceClick
import com.lemon.yingshi.tv.ui.components.rememberShimmerBrush
import com.lemon.yingshi.tv.ui.screens.offline.CacheEpisode
import com.lemon.yingshi.tv.ui.screens.offline.CacheEpisodePicker
import com.lemon.yingshi.tv.ui.screens.offline.OfflineDownloadsViewModel
import com.lemon.yingshi.tv.ui.theme.AccentPink
import com.lemon.yingshi.tv.ui.theme.BackgroundDark
import com.lemon.yingshi.tv.ui.theme.CardBorderSubtle
import com.lemon.yingshi.tv.ui.theme.GlassBorder
import com.lemon.yingshi.tv.ui.theme.OnPrimaryDark
import com.lemon.yingshi.tv.ui.theme.PrimaryYellow
import com.lemon.yingshi.tv.ui.theme.RatingGold
import com.lemon.yingshi.tv.ui.theme.SecondaryGreen
import com.lemon.yingshi.tv.ui.theme.SurfaceDark
import com.lemon.yingshi.tv.ui.theme.SurfaceVariant
import com.lemon.yingshi.tv.ui.theme.TextMuted
import com.lemon.yingshi.tv.ui.theme.TextPrimary
import com.lemon.yingshi.tv.ui.theme.TextSecondary
import com.lemon.yingshi.tv.utils.EpisodeLabelFormatter
import kotlinx.coroutines.launch

private const val EPISODE_RANGE_SIZE = 40
private const val EPISODE_GRID_COLUMNS = 4

@Composable
fun DetailScreen(
    mediaId: String,
    onNavigateBack: () -> Unit,
    onPlayClick: (videoUrl: String, title: String, episodeTitle: String?, mediaId: String, episodeId: String?, startPosition: Long) -> Unit,
    viewModel: DetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val isFavorite by viewModel.isFavorite.collectAsState()

    LaunchedEffect(mediaId) {
        viewModel.loadMediaDetail(mediaId)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundDark)
    ) {
        when (val state = uiState) {
            is DetailUiState.Loading -> {
                DetailLoadingSkeleton(onNavigateBack = onNavigateBack)
            }
            is DetailUiState.Error -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    DetailFloatingTopBar(
                        isFavorite = false,
                        showFavorite = false,
                        onNavigateBack = onNavigateBack,
                        onToggleFavorite = {}
                    )
                    MobileEmptyState(
                        title = "影片详情加载失败",
                        subtitle = state.message,
                        icon = Icons.Default.ErrorOutline,
                        actionLabel = "重新加载",
                        onAction = { viewModel.loadMediaDetail(mediaId) }
                    )
                }
            }
            is DetailUiState.Success -> {
                val isMacCms = MacCmsIds.isMacCmsId(state.media.id)
                DetailContent(
                    media = state.media,
                    episodes = state.episodes,
                    playSources = state.playSources,
                    selectedPlaySourceIndex = state.selectedPlaySourceIndex,
                    isLoadingPlayInfo = state.isLoadingPlayInfo,
                    isMacCms = isMacCms,
                    isFavorite = isFavorite,
                    onToggleFavorite = viewModel::toggleFavorite,
                    onPlaySourceSelected = { viewModel.selectPlaySource(it) },
                    onNavigateBack = onNavigateBack,
                    onPlayClick = onPlayClick,
                    viewModel = viewModel
                )
            }
        }
    }
}

@Composable
private fun DetailContent(
    media: MediaDetail,
    episodes: List<EpisodeItem>,
    playSources: List<String>,
    selectedPlaySourceIndex: Int,
    isLoadingPlayInfo: Boolean,
    isMacCms: Boolean,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onPlaySourceSelected: (Int) -> Unit,
    onNavigateBack: () -> Unit,
    onPlayClick: (videoUrl: String, title: String, episodeTitle: String?, mediaId: String, episodeId: String?, startPosition: Long) -> Unit,
    viewModel: DetailViewModel
) {
    val downloadsViewModel: OfflineDownloadsViewModel = hiltViewModel()
    val allDownloads by downloadsViewModel.items.collectAsState(initial = emptyList())
    val cachedEpisodeIds = remember(allDownloads, media.id) {
        allDownloads
            .filter { it.mediaId == media.id && it.isCompleted }
            .mapNotNull { it.episodeId }
            .toSet()
    }

    val scope = rememberCoroutineScope()
    var isLaunchingPlay by remember { mutableStateOf(false) }
    var cacheEpisodes by remember(media.id, selectedPlaySourceIndex) {
        mutableStateOf(emptyList<CacheEpisode>())
    }
    var showCastDialog by remember { mutableStateOf(false) }
    var showAllEpisodesDialog by remember { mutableStateOf(false) }

    val canCache = !isLoadingPlayInfo &&
        (playSources.isNotEmpty() || !media.path.isNullOrBlank() || episodes.isNotEmpty())

    if (cacheEpisodes.isNotEmpty()) {
        CacheEpisodePicker(
            mediaId = media.id,
            title = media.title,
            posterUrl = media.posterUrl,
            episodes = cacheEpisodes,
            onDismiss = { cacheEpisodes = emptyList() },
            viewModel = downloadsViewModel
        )
    }

    val sortedAsc = remember(episodes) { episodes.sortedBy { it.episodeNumber } }
    val lastWatchedEpisode = remember(sortedAsc) {
        sortedAsc.firstOrNull { (it.progress ?: 0L) > 0L }
    }
    var selectedEpisodeId by remember(sortedAsc) {
        mutableStateOf((lastWatchedEpisode ?: sortedAsc.firstOrNull())?.id)
    }

    LaunchedEffect(sortedAsc, selectedPlaySourceIndex) {
        val resumeCandidate = sortedAsc.firstOrNull { (it.progress ?: 0L) > 0L }
        selectedEpisodeId = (resumeCandidate ?: sortedAsc.firstOrNull())?.id
    }

    val playButtonLabel = remember(isLoadingPlayInfo, lastWatchedEpisode, media.title) {
        when {
            isLoadingPlayInfo -> "正在解析播放源…"
            lastWatchedEpisode != null -> {
                val epLabel = EpisodeLabelFormatter.cellLabel(
                    lastWatchedEpisode.episodeNumber,
                    lastWatchedEpisode.title
                )
                "继续播放 · $epLabel"
            }
            else -> "立即播放"
        }
    }

    fun triggerEpisodePlay(episode: EpisodeItem) {
        if (isLaunchingPlay) return
        selectedEpisodeId = episode.id
        isLaunchingPlay = true
        scope.launch {
            try {
                val playbackInfo = viewModel.getEpisodePlaybackInfo(episode.id)
                if (playbackInfo != null) {
                    val displayEpisodeTitle = EpisodeLabelFormatter.build(
                        episode.episodeNumber,
                        episode.title,
                        media.title
                    )
                    onPlayClick(
                        playbackInfo.videoUrl,
                        media.title,
                        displayEpisodeTitle,
                        playbackInfo.mediaId,
                        playbackInfo.episodeId,
                        playbackInfo.startPosition
                    )
                }
            } finally {
                isLaunchingPlay = false
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        item(key = "hero") {
            MobileHeroSection(
                media = media,
                episodes = sortedAsc,
                isLoadingPlayInfo = isLoadingPlayInfo,
                isLaunchingPlay = isLaunchingPlay,
                playButtonLabel = playButtonLabel,
                isFavorite = isFavorite,
                canCache = canCache,
                onNavigateBack = onNavigateBack,
                onToggleFavorite = onToggleFavorite,
                onPlayClick = {
                    if (isLaunchingPlay) return@MobileHeroSection
                    isLaunchingPlay = true
                    scope.launch {
                        try {
                            val playbackInfo = viewModel.getResumePlaybackInfo()
                            if (playbackInfo != null) {
                                onPlayClick(
                                    playbackInfo.videoUrl,
                                    playbackInfo.title,
                                    playbackInfo.episodeTitle,
                                    playbackInfo.mediaId,
                                    playbackInfo.episodeId,
                                    playbackInfo.startPosition
                                )
                            }
                        } finally {
                            isLaunchingPlay = false
                        }
                    }
                },
                onCacheClick = {
                    scope.launch {
                        val sourceEpisodes = if (isMacCms) {
                            viewModel.getEpisodesForCacheSource(selectedPlaySourceIndex)
                        } else {
                            sortedAsc
                        }
                        cacheEpisodes = sourceEpisodes.mapNotNull { episode ->
                            episode.path?.takeIf { it.isNotBlank() }?.let { path ->
                                CacheEpisode(
                                    episode.id,
                                    EpisodeLabelFormatter.build(
                                        episode.episodeNumber,
                                        episode.title,
                                        media.title
                                    ),
                                    path
                                )
                            }
                        }.ifEmpty {
                            listOfNotNull(
                                media.path?.takeIf { it.isNotBlank() }?.let {
                                    CacheEpisode(null, null, it)
                                }
                            )
                        }
                    }
                },
                onCastClick = { showCastDialog = true }
            )
        }

        item(key = "synopsis") {
            MobileSynopsisCard(media = media)
        }

        if (isMacCms && isLoadingPlayInfo) {
            item(key = "loading_sources") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(SurfaceDark)
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = PrimaryYellow,
                        strokeWidth = 2.dp
                    )
                    Text(
                        text = "正在获取可用线路与剧集列表…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
        }

        if (isMacCms && playSources.isNotEmpty()) {
            item(key = "play_sources") {
                MobilePlaySourceSection(
                    playSources = playSources,
                    selectedIndex = selectedPlaySourceIndex,
                    onSourceSelected = onPlaySourceSelected
                )
            }
        }

        if (sortedAsc.isNotEmpty()) {
            item(key = "episodes") {
                MobileEpisodesSection(
                    episodesAsc = sortedAsc,
                    mediaType = media.type,
                    totalEpisodes = media.totalEpisodes,
                    selectedEpisodeId = selectedEpisodeId,
                    cachedEpisodeIds = cachedEpisodeIds,
                    onOpenAllDialog = { showAllEpisodesDialog = true },
                    onEpisodeClick = ::triggerEpisodePlay
                )
            }
        }

        if (!isMacCms && !media.path.isNullOrBlank()) {
            item(key = "local_path") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = "媒体地址",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(SurfaceDark)
                            .border(0.6.dp, CardBorderSubtle, RoundedCornerShape(12.dp))
                            .padding(12.dp)
                    ) {
                        Text(
                            text = media.path ?: "",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }
    }

    // 投屏弹窗
    val castEpisode = sortedAsc.firstOrNull { it.id == selectedEpisodeId }
    val castEpisodes = remember(sortedAsc, media.title, media.type) {
        if (media.type == MediaType.MOVIE) {
            emptyList()
        } else {
            sortedAsc.map { episode ->
                CastEpisode(
                    id = episode.id,
                    title = "${media.title} · ${episode.title.orEmpty()}",
                    url = episode.path.orEmpty()
                )
            }
        }
    }
    CastDeviceDialog(
        show = showCastDialog,
        mediaTitle = listOfNotNull(media.title, castEpisode?.title).joinToString(" · "),
        mediaUrl = castEpisode?.path ?: media.path.orEmpty(),
        onDismiss = { showCastDialog = false },
        episodes = castEpisodes,
        currentEpisodeId = castEpisode?.id
    )

    // 全部选集弹窗（长剧集快速直达）
    if (showAllEpisodesDialog && sortedAsc.isNotEmpty()) {
        AllEpisodesBottomDialog(
            title = media.title,
            episodesAsc = sortedAsc,
            selectedEpisodeId = selectedEpisodeId,
            cachedEpisodeIds = cachedEpisodeIds,
            onDismiss = { showAllEpisodesDialog = false },
            onSelect = { ep ->
                showAllEpisodesDialog = false
                triggerEpisodePlay(ep)
            }
        )
    }
}

@Composable
private fun DetailFloatingTopBar(
    isFavorite: Boolean,
    showFavorite: Boolean,
    onNavigateBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.48f))
                .border(0.6.dp, GlassBorder, CircleShape)
                .bounceClick(pressedScale = 0.9f, onClick = onNavigateBack),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "返回",
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
        }

        if (showFavorite) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(
                        if (isFavorite) AccentPink.copy(alpha = 0.22f)
                        else Color.Black.copy(alpha = 0.48f)
                    )
                    .border(
                        0.6.dp,
                        if (isFavorite) AccentPink.copy(alpha = 0.6f) else GlassBorder,
                        CircleShape
                    )
                    .bounceClick(pressedScale = 0.88f, haptic = true, onClick = onToggleFavorite),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = if (isFavorite) "取消收藏" else "收藏",
                    tint = if (isFavorite) AccentPink else Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun MobileHeroSection(
    media: MediaDetail,
    episodes: List<EpisodeItem>,
    isLoadingPlayInfo: Boolean,
    isLaunchingPlay: Boolean,
    playButtonLabel: String,
    isFavorite: Boolean,
    canCache: Boolean,
    onNavigateBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onPlayClick: () -> Unit,
    onCacheClick: () -> Unit,
    onCastClick: () -> Unit
) {
    Box(modifier = Modifier.fillMaxWidth()) {
        // 沉浸式顶天立地头图背景（延伸至状态栏背后 + 纵向三级渐变融合）
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(330.dp)
        ) {
            VodPosterImage(
                posterUrl = media.backdropUrl ?: media.posterUrl,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                highRes = true,
                crossfade = true
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to BackgroundDark.copy(alpha = 0.48f),
                                0.45f to BackgroundDark.copy(alpha = 0.82f),
                                1.0f to BackgroundDark
                            )
                        )
                    )
            )
        }

        Column(modifier = Modifier.fillMaxWidth()) {
            DetailFloatingTopBar(
                isFavorite = isFavorite,
                showFavorite = true,
                onNavigateBack = onNavigateBack,
                onToggleFavorite = onToggleFavorite
            )

            Spacer(modifier = Modifier.height(8.dp))

            // 左海报 + 右元数据（Infuse / VidHub 经典移动端信息结构）
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(0.8.dp, GlassBorder),
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .width(106.dp)
                        .aspectRatio(2f / 3f)
                ) {
                    VodPosterImage(
                        posterUrl = media.posterUrl,
                        contentDescription = media.title,
                        modifier = Modifier.fillMaxSize(),
                        crossfade = true
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Text(
                        text = media.title,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        media.rating?.takeIf { it > 0.1f }?.let { score ->
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(RatingGold.copy(alpha = 0.18f))
                                    .border(0.6.dp, RatingGold.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = null,
                                    tint = RatingGold,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "%.1f".format(score),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = RatingGold
                                )
                            }
                        }

                        media.year?.takeIf { it.isNotBlank() && it != "0" }?.let { year ->
                            Text(
                                text = year,
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary
                            )
                        }

                        if (episodes.isNotEmpty()) {
                            val epSummary = if (media.type == MediaType.MOVIE) {
                                "${episodes.size} 个版本"
                            } else {
                                val latest = maxOf(
                                    episodes.maxOfOrNull { it.episodeNumber } ?: 0,
                                    episodes.size
                                )
                                val total = media.totalEpisodes ?: latest
                                if (total > latest) "更至 $latest/$total 集" else "全 $total 集"
                            }
                            Text(
                                text = epSummary,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = PrimaryYellow
                            )
                        }
                    }

                    val genreText = remember(media.genres) {
                        media.genres.filter { it.isNotBlank() }.distinct().take(4).joinToString(" · ")
                    }
                    if (genreText.isNotBlank()) {
                        Text(
                            text = genreText,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    media.actors?.takeIf { it.isNotBlank() }?.let { cast ->
                        Text(
                            text = "主演：$cast",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 操作按钮组：主按钮（立即播放/续播）+ 次级三联按钮（追剧收藏 / 离线缓存 / 投屏）
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MobilePrimaryButton(
                    text = playButtonLabel,
                    icon = Icons.Default.PlayArrow,
                    enabled = !isLoadingPlayInfo && !isLaunchingPlay,
                    loading = isLoadingPlayInfo || isLaunchingPlay,
                    haptic = true,
                    onClick = onPlayClick,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MobileSecondaryButton(
                        text = if (isFavorite) "已收藏" else "收藏",
                        icon = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        iconTint = if (isFavorite) AccentPink else TextPrimary,
                        active = isFavorite,
                        haptic = true,
                        onClick = onToggleFavorite,
                        modifier = Modifier.weight(1f)
                    )
                    MobileSecondaryButton(
                        text = "缓存",
                        icon = Icons.Default.Download,
                        enabled = canCache,
                        onClick = onCacheClick,
                        modifier = Modifier.weight(1f)
                    )
                    MobileSecondaryButton(
                        text = "投屏",
                        icon = Icons.Default.Cast,
                        iconTint = PrimaryYellow,
                        enabled = !isLoadingPlayInfo,
                        onClick = onCastClick,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun MobileSynopsisCard(media: MediaDetail) {
    var expanded by remember(media.id) { mutableStateOf(false) }
    val overviewText = remember(media.overview) {
        media.overview
            ?.replace(Regex("<[^>]+>"), "")
            ?.replace("&nbsp;", " ")
            ?.replace(Regex("\\s+"), " ")
            ?.trim()
            .orEmpty()
            .ifBlank { "暂无剧情简介" }
    }
    val canExpand = overviewText.length > 68 || !media.director.isNullOrBlank()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(SurfaceDark)
            .border(0.6.dp, CardBorderSubtle, RoundedCornerShape(14.dp))
            .animateContentSize(animationSpec = tween(220))
            .bounceClick(
                enabled = canExpand,
                pressedScale = 0.99f,
                debounceMs = 0L,
                showRipple = false,
                onClick = { expanded = !expanded }
            )
            .padding(14.dp)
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
            if (canExpand) {
                Text(
                    text = if (expanded) "收起" else "展开详情",
                    style = MaterialTheme.typography.labelSmall,
                    color = PrimaryYellow
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = overviewText,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            maxLines = if (expanded) Int.MAX_VALUE else 3,
            overflow = TextOverflow.Ellipsis
        )

        if (expanded) {
            Spacer(modifier = Modifier.height(8.dp))
            media.director?.takeIf { it.isNotBlank() }?.let { director ->
                Text(
                    text = "导演：$director",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }
            media.actors?.takeIf { it.isNotBlank() }?.let { actors ->
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "演员：$actors",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }
        }
    }
}

@Composable
private fun MobilePlaySourceSection(
    playSources: List<String>,
    selectedIndex: Int,
    onSourceSelected: (Int) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "播放线路",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Text(
                text = "${playSources.size} 条可用",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(playSources) { index, sourceName ->
                MobileSelectableChip(
                    label = sourceName,
                    selected = index == selectedIndex,
                    onClick = { onSourceSelected(index) }
                )
            }
        }
    }
}

@Composable
private fun MobileEpisodesSection(
    episodesAsc: List<EpisodeItem>,
    mediaType: MediaType,
    totalEpisodes: Int?,
    selectedEpisodeId: String?,
    cachedEpisodeIds: Set<String>,
    onOpenAllDialog: () -> Unit,
    onEpisodeClick: (EpisodeItem) -> Unit
) {
    val isMovieOptions = mediaType == MediaType.MOVIE
    var descending by remember { mutableStateOf(false) }

    val rangeChunks = remember(episodesAsc) {
        episodesAsc.chunked(EPISODE_RANGE_SIZE)
    }
    val initialChunkIndex = remember(rangeChunks, selectedEpisodeId) {
        rangeChunks.indexOfFirst { chunk -> chunk.any { it.id == selectedEpisodeId } }
            .coerceAtLeast(0)
    }
    var selectedRangeIndex by remember(rangeChunks) { mutableIntStateOf(initialChunkIndex) }
    val safeRangeIndex = selectedRangeIndex.coerceIn(0, (rangeChunks.size - 1).coerceAtLeast(0))

    val currentChunk = remember(rangeChunks, safeRangeIndex, descending) {
        val base = rangeChunks.getOrNull(safeRangeIndex).orEmpty()
        if (descending) base.asReversed() else base
    }
    val rows = remember(currentChunk) { currentChunk.chunked(EPISODE_GRID_COLUMNS) }

    val latestEpisode = remember(episodesAsc) {
        maxOf(episodesAsc.maxOfOrNull { it.episodeNumber } ?: 0, episodesAsc.size)
    }
    val totalCount = totalEpisodes ?: latestEpisode

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
    ) {
        // 标题栏 + 正倒序 + 全部弹窗入口
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isMovieOptions) "播放版本" else "选集",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isMovieOptions) "共 ${episodesAsc.size} 个" else "更至 $latestEpisode/$totalCount 集",
                style = MaterialTheme.typography.labelMedium,
                color = TextMuted,
                modifier = Modifier.weight(1f)
            )

            if (episodesAsc.size > 4) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(SurfaceVariant)
                        .bounceClick(pressedScale = 0.92f, debounceMs = 0L) {
                            descending = !descending
                        }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.SwapVert,
                        contentDescription = "排序",
                        tint = TextSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = if (descending) "倒序" else "正序",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }

            if (episodesAsc.size > 12) {
                Spacer(modifier = Modifier.width(8.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(SurfaceVariant)
                        .bounceClick(pressedScale = 0.92f, onClick = onOpenAllDialog)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.GridView,
                        contentDescription = "全部选集",
                        tint = PrimaryYellow,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "全部",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = PrimaryYellow
                    )
                }
            }
        }

        // 超过 40 集自动显示分段区间 Tab（1-40 / 41-80 / ...）
        if (rangeChunks.size > 1) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(rangeChunks) { idx, chunk ->
                    val startNum = idx * EPISODE_RANGE_SIZE + 1
                    val endNum = idx * EPISODE_RANGE_SIZE + chunk.size
                    MobileSelectableChip(
                        label = "$startNum-$endNum",
                        selected = idx == safeRangeIndex,
                        compact = true,
                        onClick = { selectedRangeIndex = idx }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // 4 列整齐网格（16.dp 页边距，彻底告别旧版 48.dp 挤成两列的问题）
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            rows.forEach { rowEpisodes ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowEpisodes.forEach { episode ->
                        MobileEpisodeCell(
                            episode = episode,
                            isSelected = episode.id == selectedEpisodeId,
                            isCached = episode.id in cachedEpisodeIds,
                            onClick = { onEpisodeClick(episode) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat((EPISODE_GRID_COLUMNS - rowEpisodes.size).coerceAtLeast(0)) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun MobileEpisodeCell(
    episode: EpisodeItem,
    isSelected: Boolean,
    isCached: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val label = remember(episode.episodeNumber, episode.title) {
        EpisodeLabelFormatter.cellLabel(episode.episodeNumber, episode.title)
    }
    val hasWatchProgress = (episode.progress ?: 0L) > 0L
    val bgColor by animateColorAsState(
        targetValue = if (isSelected) PrimaryYellow else SurfaceDark,
        animationSpec = tween(150),
        label = "epCellBg"
    )
    val shape = RoundedCornerShape(10.dp)

    Box(
        modifier = modifier
            .height(44.dp)
            .clip(shape)
            .background(bgColor)
            .then(
                if (!isSelected) {
                    Modifier.border(
                        width = 0.6.dp,
                        color = if (hasWatchProgress) PrimaryYellow.copy(alpha = 0.4f) else CardBorderSubtle,
                        shape = shape
                    )
                } else {
                    Modifier
                }
            )
            .bounceClick(pressedScale = 0.94f, onClick = onClick)
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = when {
                isSelected -> OnPrimaryDark
                episode.isWatched -> TextMuted
                else -> TextPrimary
            },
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
                    .background(if (isSelected) OnPrimaryDark else SecondaryGreen)
            )
        } else if (hasWatchProgress && !isSelected) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth(0.45f)
                    .height(2.dp)
                    .background(PrimaryYellow, RoundedCornerShape(1.dp))
            )
        }
    }
}

@Composable
private fun AllEpisodesBottomDialog(
    title: String,
    episodesAsc: List<EpisodeItem>,
    selectedEpisodeId: String?,
    cachedEpisodeIds: Set<String>,
    onDismiss: () -> Unit,
    onSelect: (EpisodeItem) -> Unit
) {
    var descending by remember { mutableStateOf(false) }
    val displayList = remember(episodesAsc, descending) {
        if (descending) episodesAsc.asReversed() else episodesAsc
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(SurfaceDark)
                .border(0.8.dp, GlassBorder, RoundedCornerShape(20.dp))
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "全部选集 (${episodesAsc.size})",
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
                MobileSelectableChip(
                    label = if (descending) "倒序" else "正序",
                    selected = false,
                    compact = true,
                    leadingIcon = Icons.Default.SwapVert,
                    onClick = { descending = !descending }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier.weight(1f, fill = false),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(displayList, key = { it.id }) { ep ->
                    MobileEpisodeCell(
                        episode = ep,
                        isSelected = ep.id == selectedEpisodeId,
                        isCached = ep.id in cachedEpisodeIds,
                        onClick = { onSelect(ep) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            MobileSecondaryButton(
                text = "关闭",
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun DetailLoadingSkeleton(onNavigateBack: () -> Unit) {
    val shimmer = rememberShimmerBrush()
    Column(modifier = Modifier.fillMaxSize()) {
        DetailFloatingTopBar(
            isFavorite = false,
            showFavorite = false,
            onNavigateBack = onNavigateBack,
            onToggleFavorite = {}
        )
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            Box(
                modifier = Modifier
                    .width(106.dp)
                    .aspectRatio(2f / 3f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(shimmer)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.75f)
                        .height(22.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(shimmer)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.5f)
                        .height(14.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(shimmer)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.9f)
                        .height(14.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(shimmer)
                )
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(shimmer)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(92.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(shimmer)
        )
    }
}
