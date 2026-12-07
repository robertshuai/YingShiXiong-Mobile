package com.lemon.yingshi.tv.ui.screens.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.tv.foundation.lazy.list.TvLazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.lemon.yingshi.tv.ui.screens.offline.CacheEpisode
import com.lemon.yingshi.tv.ui.screens.offline.CacheEpisodePicker
import com.lemon.yingshi.tv.ui.screens.offline.OfflineDownloadsViewModel
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.IconButton
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.lemon.yingshi.tv.data.remote.model.MacCmsIds
import com.lemon.yingshi.tv.domain.model.MediaType
import com.lemon.yingshi.tv.ui.components.VodPosterImage
import com.lemon.yingshi.tv.ui.theme.BackgroundDark
import com.lemon.yingshi.tv.ui.theme.PrimaryYellow
import com.lemon.yingshi.tv.ui.theme.SurfaceDark
import com.lemon.yingshi.tv.ui.theme.SurfaceVariant
import com.lemon.yingshi.tv.ui.theme.TextMuted
import com.lemon.yingshi.tv.ui.theme.TextPrimary
import com.lemon.yingshi.tv.ui.theme.TextSecondary
import com.lemon.yingshi.tv.ui.theme.TvSelectableTokens
import com.lemon.yingshi.tv.utils.EpisodeLabelFormatter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.max

import com.lemon.yingshi.tv.domain.model.usesMacCmsEpisodeLayout
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun DetailScreen(
    mediaId: String,
    onNavigateBack: () -> Unit,
    onPlayClick: (videoUrl: String, title: String, episodeTitle: String?, mediaId: String, episodeId: String?, startPosition: Long) -> Unit,
    viewModel: DetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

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
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "加载中...",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                }
            }
            is DetailUiState.Error -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "加载失败: ${state.message}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextPrimary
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
                    onPlaySourceSelected = { viewModel.selectPlaySource(it) },
                    onNavigateBack = onNavigateBack,
                    onPlayClick = onPlayClick,
                    viewModel = viewModel
                )
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun DetailContent(
    media: MediaDetail,
    episodes: List<EpisodeItem>,
    playSources: List<String>,
    selectedPlaySourceIndex: Int,
    isLoadingPlayInfo: Boolean,
    isMacCms: Boolean,
    onPlaySourceSelected: (Int) -> Unit,
    onNavigateBack: () -> Unit,
    onPlayClick: (videoUrl: String, title: String, episodeTitle: String?, mediaId: String, episodeId: String?, startPosition: Long) -> Unit,
    viewModel: DetailViewModel
) {
    val downloadsViewModel: OfflineDownloadsViewModel = hiltViewModel()
    val cacheScope = androidx.compose.runtime.rememberCoroutineScope()
    var cacheEpisodes by remember(media.id, selectedPlaySourceIndex) { mutableStateOf(emptyList<CacheEpisode>()) }
    val canCache = !isLoadingPlayInfo && (playSources.isNotEmpty() || !media.path.isNullOrBlank() || episodes.isNotEmpty())
    if (cacheEpisodes.isNotEmpty()) {
        CacheEpisodePicker(media.id, media.title, media.posterUrl, cacheEpisodes, { cacheEpisodes = emptyList() }, downloadsViewModel)
    }
    var focusedEpisodePath by remember(episodes) {
        mutableStateOf(
            if (episodes.isNotEmpty()) {
                episodes.sortedBy { it.episodeNumber }.firstOrNull()?.path
            } else {
                media.path
            }
        )
    }
    var selectedEpisodeId by remember(episodes) {
        mutableStateOf(episodes.sortedBy { it.episodeNumber }.firstOrNull()?.id)
    }
    val playButtonFocusRequester = remember { FocusRequester() }
    val lineSectionFocusRequester = remember { FocusRequester() }
    val lastLineFocusRequester = remember { FocusRequester() }
    val prevPageFocusRequester = remember { FocusRequester() }
    val nextPageFocusRequester = remember { FocusRequester() }

    val screenWidth = LocalConfiguration.current.screenWidthDp.dp
    val episodeColumns = max(
        1,
        ((screenWidth - 96.dp + 12.dp) / (96.dp + 12.dp)).toInt()
    )
    val hasEpisodePagination = episodes.size > episodeColumns * 4

    LaunchedEffect(episodes, selectedPlaySourceIndex) {
        selectedEpisodeId = episodes.sortedBy { it.episodeNumber }.firstOrNull()?.id
    }

    TvLazyColumn(
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            HeroSection(
                media = media,
                episodes = episodes,
                isLoadingPlayInfo = isLoadingPlayInfo,
                playButtonFocusRequester = playButtonFocusRequester,
                lineSectionFocusRequester = lineSectionFocusRequester,
                onNavigateBack = onNavigateBack,
                castEpisode = episodes.firstOrNull { it.id == selectedEpisodeId },
                canCache = canCache,
                onCache = {
                    cacheScope.launch {
                        val sourceEpisodes = if (isMacCms) viewModel.getEpisodesForCacheSource(selectedPlaySourceIndex) else episodes
                        cacheEpisodes = sourceEpisodes.mapNotNull { episode ->
                            episode.path?.takeIf { it.isNotBlank() }?.let { path ->
                                CacheEpisode(episode.id, EpisodeLabelFormatter.build(episode.episodeNumber, episode.title, media.title), path)
                            }
                        }.ifEmpty {
                            listOfNotNull(media.path?.takeIf { it.isNotBlank() }?.let { CacheEpisode(null, null, it) })
                        }
                    }
                },
                onPlayClick = {
                    CoroutineScope(Dispatchers.Main).launch {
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
                    }
                },
            )
        }

        if (isMacCms && isLoadingPlayInfo) {
            item {
                PlayInfoLoadingSection(
                    playButtonFocusRequester = playButtonFocusRequester
                )
            }
        }

        if (isMacCms && playSources.isNotEmpty()) {
            item {
                PlaySourceSection(
                    playSources = playSources,
                    selectedIndex = selectedPlaySourceIndex,
                    focusRequester = lineSectionFocusRequester,
                    lastLineFocusRequester = lastLineFocusRequester,
                    prevPageFocusRequester = prevPageFocusRequester,
                    linkPaginationFocus = hasEpisodePagination,
                    onSourceSelected = onPlaySourceSelected
                )
            }
        }

        if (episodes.isNotEmpty()) {
            item {
                EpisodesGridSection(
                    episodes = episodes,
                    mediaType = media.type,
                    totalEpisodes = media.totalEpisodes,
                    selectedEpisodeId = selectedEpisodeId,
                    hasPlaySourcesAbove = isMacCms && playSources.isNotEmpty(),
                    lineSectionFocusRequester = lineSectionFocusRequester,
                    lastLineFocusRequester = lastLineFocusRequester,
                    prevPageFocusRequester = prevPageFocusRequester,
                    nextPageFocusRequester = nextPageFocusRequester,
                    playSourceCount = playSources.size,
                    onEpisodeFocus = { episode ->
                        focusedEpisodePath = episode.path
                    },
                    onEpisodeClick = { episode ->
                        selectedEpisodeId = episode.id
                        CoroutineScope(Dispatchers.Main).launch {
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
                        }
                    }
                )
            }
        }

        if (!isMacCms) {
            item {
                PathInformationSection(
                    mediaPath = if (media.type.usesMacCmsEpisodeLayout()) {
                        focusedEpisodePath
                    } else {
                        media.path
                    }
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun HeroSection(
    media: MediaDetail,
    episodes: List<EpisodeItem>,
    isLoadingPlayInfo: Boolean,
    playButtonFocusRequester: FocusRequester,
    lineSectionFocusRequester: FocusRequester,
    onNavigateBack: () -> Unit,
    castEpisode: EpisodeItem?,
    canCache: Boolean,
    onCache: () -> Unit,
    onPlayClick: () -> Unit
) {
    Box(
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.matchParentSize()) {
            VodPosterImage(
                posterUrl = media.backdropUrl ?: media.posterUrl,
                contentDescription = media.title,
                modifier = Modifier.fillMaxSize(),
                crossfade = true
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                BackgroundDark.copy(alpha = 0.95f),
                                BackgroundDark.copy(alpha = 0.4f),
                                BackgroundDark.copy(alpha = 0.8f)
                            )
                        )
                    )
            )
        }

        Box(
            modifier = Modifier
                .padding(16.dp)
                .size(42.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.55f))
                .clickable(onClick = onNavigateBack)
                .align(Alignment.TopStart),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = TextPrimary,
                modifier = Modifier.size(24.dp)
            )
        }

        var isDetailsExpanded by remember(media.id) { mutableStateOf(false) }
        val overviewText = remember(media.overview) {
            media.overview
                ?.replace(Regex("<[^>]+>"), "")
                ?.replace("&nbsp;", " ")
                ?.trim()
                .orEmpty()
                .ifBlank { "暂无简介" }
        }
        val hasLongOverview = overviewText.length > 72
        val hasMetaInfo = !media.director.isNullOrBlank() || !media.actors.isNullOrBlank()
        val canExpandDetails = hasLongOverview || hasMetaInfo

        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .width(600.dp)
                .padding(start = 48.dp, end = 48.dp, top = 72.dp, bottom = 16.dp)
        ) {
                // Title
                Text(
                    text = media.title,
                    style = MaterialTheme.typography.displaySmall,
                    color = TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(bottom = 10.dp)
                )

                // Rating and Info
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 10.dp)
                ) {
                    media.rating?.let {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFF10b981))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = "Rating",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "%.1f".format(it),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                    }

                    media.year?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                    }

                    Text(
                        text = media.genres.take(3).joinToString(" / "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted
                    )
                    Spacer(modifier = Modifier.width(16.dp))

                    if (episodes.isNotEmpty()) {
                        val metaText = if (media.type == MediaType.MOVIE) {
                            "共${episodes.size}个版本"
                        } else {
                            // 最大集号（集号缺失或全被误标为 1 时，用本季条数兜底）
                            val latestEpisode = maxOf(
                                episodes.maxOfOrNull { it.episodeNumber } ?: 0,
                                episodes.size
                            )
                            val episodeCount = media.totalEpisodes ?: latestEpisode
                            "共${episodeCount}集"
                        }
                        Text(
                            text = metaText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White
                        )
                    }
                }

                Text(
                    text = overviewText,
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextSecondary,
                    maxLines = if (isDetailsExpanded) Int.MAX_VALUE else 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                MediaMetaInfoSection(
                    media = media,
                    showReleaseDate = media.year.isNullOrBlank(),
                    expanded = isDetailsExpanded
                )

                if (canExpandDetails) {
                    Box(
                        modifier = Modifier
                            .padding(top = 4.dp, bottom = 12.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(SurfaceDark.copy(alpha = 0.65f))
                            .clickable { isDetailsExpanded = !isDetailsExpanded }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isDetailsExpanded) "收起详情" else "展开详情",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextSecondary
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.height(12.dp))
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .heightIn(min = 46.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(if (isLoadingPlayInfo) SurfaceDark.copy(alpha = 0.5f) else PrimaryYellow)
                            .clickable(enabled = !isLoadingPlayInfo, onClick = onPlayClick)
                            .padding(horizontal = 22.dp, vertical = 10.dp)
                            .focusRequester(playButtonFocusRequester),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Play",
                            tint = if (isLoadingPlayInfo) TextMuted else Color.Black,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isLoadingPlayInfo) "加载播放源..." else "立即播放",
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                            ),
                            color = if (isLoadingPlayInfo) TextMuted else Color.Black
                        )
                    }

                    var showCastDialog by remember { mutableStateOf(false) }

                    Row(
                        modifier = Modifier
                            .heightIn(min = 46.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(SurfaceDark.copy(alpha = 0.85f))
                            .clickable(enabled = canCache, onClick = onCache)
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Download,
                            contentDescription = null,
                            tint = if (canCache) TextPrimary else TextMuted,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "缓存",
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                            ),
                            color = if (canCache) TextPrimary else TextMuted
                        )
                    }

                    Row(
                        modifier = Modifier
                            .heightIn(min = 46.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(SurfaceDark.copy(alpha = 0.85f))
                            .clickable(enabled = !isLoadingPlayInfo) { showCastDialog = true }
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Cast,
                            contentDescription = "投屏",
                            tint = PrimaryYellow,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "投屏",
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                            ),
                            color = TextPrimary
                        )
                    }

                    val castEpisodes = remember(episodes, media.title, media.type) {
                        if (media.type == MediaType.MOVIE) {
                            emptyList()
                        } else {
                            episodes.sortedBy { it.episodeNumber }.map { episode ->
                                com.lemon.yingshi.tv.ui.components.CastEpisode(
                                    id = episode.id,
                                    title = "${media.title} · ${episode.title}",
                                    url = episode.path.orEmpty()
                                )
                            }
                        }
                    }
                    com.lemon.yingshi.tv.ui.components.CastDeviceDialog(
                        show = showCastDialog,
                        mediaTitle = listOfNotNull(media.title, castEpisode?.title).joinToString(" · "),
                        mediaUrl = castEpisode?.path ?: media.path.orEmpty(),
                        onDismiss = { showCastDialog = false },
                        episodes = castEpisodes,
                        currentEpisodeId = castEpisode?.id
                    )
                }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun PlayInfoLoadingSection(
    playButtonFocusRequester: FocusRequester
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 48.dp, vertical = 16.dp)
            .focusProperties {
                up = playButtonFocusRequester
            }
    ) {
        Text(
            text = "播放源",
            style = MaterialTheme.typography.headlineSmall,
            color = TextPrimary,
            modifier = Modifier.padding(bottom = 12.dp)
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            androidx.compose.material3.CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = PrimaryYellow,
                strokeWidth = 2.dp
            )
            Text(
                text = "正在加载播放源与选集…",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun MediaMetaInfoSection(
    media: MediaDetail,
    showReleaseDate: Boolean = true,
    expanded: Boolean = false
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        media.director?.let { director ->
            MetaInfoRow(label = "导演", value = director, maxLines = if (expanded) 2 else 1)
        }
        media.actors?.let { actors ->
            MetaInfoRow(label = "演员", value = actors, maxLines = if (expanded) 3 else 1)
        }
        if (showReleaseDate) {
            media.releaseDate?.let { date ->
                MetaInfoRow(label = "上映时间", value = date, maxLines = 1)
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun MetaInfoRow(label: String, value: String, maxLines: Int = 2) {
    Row(
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "$label：",
            style = MaterialTheme.typography.bodyMedium,
            color = TextMuted,
            modifier = Modifier.width(80.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
private fun PlaySourceSection(
    playSources: List<String>,
    selectedIndex: Int,
    focusRequester: FocusRequester,
    lastLineFocusRequester: FocusRequester,
    prevPageFocusRequester: FocusRequester,
    linkPaginationFocus: Boolean,
    onSourceSelected: (Int) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 48.dp, vertical = 16.dp)
    ) {
        Text(
            text = "线路选择",
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            modifier = Modifier.padding(bottom = 12.dp)
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(playSources.size) { index ->
                val isLast = index == playSources.lastIndex
                val isSingleSource = playSources.size == 1
                PlaySourceChip(
                    name = playSources[index],
                    isActiveSource = index == selectedIndex,
                    modifier = Modifier
                        .then(
                            when {
                                isSingleSource -> Modifier.focusRequester(focusRequester)
                                index == 0 -> Modifier.focusRequester(focusRequester)
                                isLast -> Modifier.focusRequester(lastLineFocusRequester)
                                else -> Modifier
                            }
                        )
                        .focusProperties {
                            if ((isLast || isSingleSource) && linkPaginationFocus) {
                                right = prevPageFocusRequester
                            }
                        },
                    onClick = { onSourceSelected(index) }
                )
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun PlaySourceChip(
    name: String,
    isActiveSource: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .padding(end = 8.dp, bottom = 8.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(if (isActiveSource) PrimaryYellow else Color(0xFF1E2430))
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (isActiveSource) {
                    androidx.compose.ui.text.font.FontWeight.Bold
                } else {
                    androidx.compose.ui.text.font.FontWeight.Normal
                }
            ),
            color = if (isActiveSource) Color.Black else TextPrimary
        )
    }
}

private enum class PaginationFocusTarget {
    PREV,
    NEXT
}

@OptIn(ExperimentalTvMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
private fun EpisodesGridSection(
    episodes: List<EpisodeItem>,
    mediaType: MediaType,
    totalEpisodes: Int?,
    selectedEpisodeId: String?,
    hasPlaySourcesAbove: Boolean,
    lineSectionFocusRequester: FocusRequester,
    lastLineFocusRequester: FocusRequester,
    prevPageFocusRequester: FocusRequester,
    nextPageFocusRequester: FocusRequester,
    playSourceCount: Int,
    onEpisodeFocus: (EpisodeItem) -> Unit,
    onEpisodeClick: (EpisodeItem) -> Unit
) {
    val sortedEpisodes = remember(episodes) { episodes.sortedBy { it.episodeNumber } }
    val isMovieOptions = mediaType == MediaType.MOVIE
    val gridRows = 4
    val gridSpacing = 12.dp
    val buttonWidth = 96.dp
    val buttonHeight = 48.dp
    val firstEpisodeFocusRequester = remember { FocusRequester() }
    var refocusPaginationButton by remember { mutableStateOf<PaginationFocusTarget?>(null) }

    val latestEpisode = if (sortedEpisodes.isEmpty()) 0 else maxOf(
        sortedEpisodes.maxOfOrNull { it.episodeNumber } ?: 0,
        sortedEpisodes.size
    )
    val totalCount = totalEpisodes ?: latestEpisode
    val sectionTitle = if (isMovieOptions) "播放版本" else "选集"
    val sectionSubtitle = if (isMovieOptions) {
        "共${sortedEpisodes.size}个版本"
    } else {
        "更新至${latestEpisode}/${totalCount}集"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 48.dp, vertical = 8.dp)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val columns = max(
                1,
                ((maxWidth + gridSpacing) / (buttonWidth + gridSpacing)).toInt()
            )
            val episodesPerPage = columns * gridRows
            val totalPages = max(1, (sortedEpisodes.size + episodesPerPage - 1) / episodesPerPage)
            var currentPage by remember(sortedEpisodes, columns) { mutableIntStateOf(0) }

            LaunchedEffect(sortedEpisodes) {
                currentPage = 0
            }

            val safePage = currentPage.coerceIn(0, totalPages - 1)

            LaunchedEffect(safePage, refocusPaginationButton) {
                when (refocusPaginationButton) {
                    PaginationFocusTarget.PREV -> {
                        delay(48)
                        runCatching { prevPageFocusRequester.requestFocus() }
                    }
                    PaginationFocusTarget.NEXT -> {
                        delay(48)
                        runCatching { nextPageFocusRequester.requestFocus() }
                    }
                    null -> Unit
                }
                refocusPaginationButton = null
            }

            val pageEpisodes = sortedEpisodes
                .drop(safePage * episodesPerPage)
                .take(episodesPerPage)
            val gridRowData = pageEpisodes.chunked(columns)
            val paddedGridRows = List(gridRows) { rowIndex ->
                gridRowData.getOrNull(rowIndex).orEmpty()
            }
            val gridAreaHeight = buttonHeight * gridRows + gridSpacing * (gridRows - 1)

            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = sectionTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = sectionSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted
                        )
                    }
                    if (totalPages > 1) {
                        EpisodePaginationBar(
                            page = safePage + 1,
                            pageCount = totalPages,
                            prevPageFocusRequester = prevPageFocusRequester,
                            nextPageFocusRequester = nextPageFocusRequester,
                            lastLineFocusRequester = lastLineFocusRequester,
                            firstEpisodeFocusRequester = firstEpisodeFocusRequester,
                            lineSectionFocusRequester = lineSectionFocusRequester,
                            playSourceCount = playSourceCount,
                            onPrevPage = {
                                refocusPaginationButton = PaginationFocusTarget.PREV
                                currentPage = (safePage - 1).coerceAtLeast(0)
                            },
                            onNextPage = {
                                refocusPaginationButton = PaginationFocusTarget.NEXT
                                currentPage = (safePage + 1).coerceAtMost(totalPages - 1)
                            }
                        )
                    }
                }

                Column(
                    modifier = Modifier.height(gridAreaHeight),
                    verticalArrangement = Arrangement.spacedBy(gridSpacing)
                ) {
                    paddedGridRows.forEachIndexed { rowIndex, rowEpisodes ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(gridSpacing)
                        ) {
                            repeat(columns) { colIndex ->
                                val episode = rowEpisodes.getOrNull(colIndex)
                                if (episode != null) {
                                    val isSelected = episode.id == selectedEpisodeId
                                    EpisodeNumberButton(
                                        label = EpisodeLabelFormatter.cellLabel(
                                            episode.episodeNumber,
                                            episode.title
                                        ),
                                        isSelected = isSelected,
                                        buttonWidth = buttonWidth,
                                        buttonHeight = buttonHeight,
                                        modifier = Modifier
                                            .then(
                                                if (rowIndex == 0 && colIndex == 0) {
                                                    Modifier.focusRequester(firstEpisodeFocusRequester)
                                                } else {
                                                    Modifier
                                                }
                                            )
                                            .focusProperties {
                                                if (colIndex == 0) {
                                                    left = FocusRequester.Cancel
                                                }
                                                if (rowIndex == 0 && colIndex == 0 && hasPlaySourcesAbove) {
                                                    up = lineSectionFocusRequester
                                                }
                                            },
                                        onFocus = { onEpisodeFocus(episode) },
                                        onClick = { onEpisodeClick(episode) }
                                    )
                                } else {
                                    Spacer(
                                        modifier = Modifier.size(
                                            width = buttonWidth,
                                            height = buttonHeight
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
private fun EpisodePaginationBar(
    page: Int,
    pageCount: Int,
    prevPageFocusRequester: FocusRequester,
    nextPageFocusRequester: FocusRequester,
    lastLineFocusRequester: FocusRequester,
    firstEpisodeFocusRequester: FocusRequester,
    lineSectionFocusRequester: FocusRequester,
    playSourceCount: Int,
    onPrevPage: () -> Unit,
    onNextPage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val canFocusPrev = page > 1
    val canFocusNext = page < pageCount
    val lineFocusTarget = if (playSourceCount <= 1) {
        lineSectionFocusRequester
    } else {
        lastLineFocusRequester
    }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Button(
            onClick = onPrevPage,
            enabled = canFocusPrev,
            colors = ButtonDefaults.colors(
                containerColor = SurfaceVariant,
                focusedContainerColor = PrimaryYellow,
                contentColor = TextPrimary,
                focusedContentColor = BackgroundDark,
                disabledContainerColor = SurfaceVariant.copy(alpha = 0.4f),
                disabledContentColor = TextMuted
            ),
            shape = ButtonDefaults.shape(shape = RoundedCornerShape(20.dp)),
            modifier = Modifier
                .focusRequester(prevPageFocusRequester)
                .focusProperties {
                    canFocus = pageCount > 1
                    left = lineFocusTarget
                    right = nextPageFocusRequester
                    down = firstEpisodeFocusRequester
                }
        ) {
            Icon(
                imageVector = Icons.Default.KeyboardArrowLeft,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text("上一页")
        }

        Text(
            text = "$page / $pageCount",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            modifier = Modifier.padding(horizontal = 8.dp)
        )

        Button(
            onClick = onNextPage,
            enabled = canFocusNext,
            colors = ButtonDefaults.colors(
                containerColor = SurfaceVariant,
                focusedContainerColor = PrimaryYellow,
                contentColor = TextPrimary,
                focusedContentColor = BackgroundDark,
                disabledContainerColor = SurfaceVariant.copy(alpha = 0.4f),
                disabledContentColor = TextMuted
            ),
            shape = ButtonDefaults.shape(shape = RoundedCornerShape(20.dp)),
            modifier = Modifier
                .focusRequester(nextPageFocusRequester)
                .focusProperties {
                    canFocus = canFocusNext
                    left = prevPageFocusRequester
                    down = firstEpisodeFocusRequester
                }
        ) {
            Text("下一页")
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Default.KeyboardArrowRight,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun EpisodeNumberButton(
    label: String,
    isSelected: Boolean,
    buttonWidth: Dp,
    buttonHeight: Dp,
    modifier: Modifier = Modifier,
    onFocus: () -> Unit,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val highlighted = isSelected || isFocused

    Box(
        modifier = modifier
            .size(width = buttonWidth, height = buttonHeight)
            .clip(RoundedCornerShape(8.dp))
            .background(if (isSelected) PrimaryYellow else Color(0xFF1E2430))
            .clickable(onClick = onClick)
            .onFocusChanged { state ->
                isFocused = state.isFocused
                if (state.isFocused) onFocus()
            }
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (highlighted) {
                    androidx.compose.ui.text.font.FontWeight.Bold
                } else {
                    androidx.compose.ui.text.font.FontWeight.Normal
                }
            ),
            color = if (isSelected) Color.Black else TextPrimary,
            maxLines = 2,
            softWrap = true
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun PathInformationSection(
    mediaPath: String?
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp)
    ) {
        // Section Header
        Column(
            modifier = Modifier
                .padding(horizontal = 48.dp, vertical = 8.dp)
        ) {
            Text(
                text = "文件路径",
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary
            )
        }

        // Path Content
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 48.dp, vertical = 4.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(SurfaceDark)
                .padding(16.dp)
        ) {
            Text(
                text = mediaPath ?: "暂无路径信息",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
            )
        }
    }
}
