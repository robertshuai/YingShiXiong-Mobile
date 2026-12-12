package com.lemon.yingshi.tv.ui.screens.recentwatching

import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.lemon.yingshi.tv.domain.service.FavoriteItem
import com.lemon.yingshi.tv.domain.service.WatchHistoryItem
import com.lemon.yingshi.tv.ui.components.MobileEmptyState
import com.lemon.yingshi.tv.ui.components.MobilePageTopBar
import com.lemon.yingshi.tv.ui.components.MobileSelectableChip
import com.lemon.yingshi.tv.ui.components.VodPosterImage
import com.lemon.yingshi.tv.ui.components.bounceClick
import com.lemon.yingshi.tv.ui.screens.favorites.FavoritesViewModel
import com.lemon.yingshi.tv.ui.screens.home.HOME_ROW_VISIBLE_CARDS
import com.lemon.yingshi.tv.ui.screens.home.HomeViewModel
import com.lemon.yingshi.tv.ui.screens.settings.ConfirmDialog
import com.lemon.yingshi.tv.ui.theme.AccentPink
import com.lemon.yingshi.tv.ui.theme.BackgroundDark
import com.lemon.yingshi.tv.ui.theme.CardBorderSubtle
import com.lemon.yingshi.tv.ui.theme.PrimaryYellow
import com.lemon.yingshi.tv.ui.theme.SurfaceDark
import com.lemon.yingshi.tv.ui.theme.SurfaceVariant
import com.lemon.yingshi.tv.ui.theme.TextMuted
import com.lemon.yingshi.tv.ui.theme.TextPrimary
import com.lemon.yingshi.tv.ui.theme.TextSecondary
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RecentWatchingScreen(
    initialTab: Int = 0,
    onNavigateBack: () -> Unit,
    onNavigateToDetail: (String) -> Unit = {},
    onPlayFromHistory: (WatchHistoryItem) -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
    favoritesViewModel: FavoritesViewModel = hiltViewModel()
) {
    val recentWatchHistory by viewModel.recentWatchHistory.collectAsState()
    val favorites by favoritesViewModel.favorites.collectAsState()

    val pagerState = rememberPagerState(
        initialPage = initialTab.coerceIn(0, 1),
        pageCount = { 2 }
    )
    LaunchedEffect(initialTab) {
        val target = initialTab.coerceIn(0, 1)
        if (pagerState.currentPage != target) {
            pagerState.scrollToPage(target)
        }
    }

    val scope = rememberCoroutineScope()
    var showClearHistoryConfirm by remember { mutableStateOf(false) }
    var showClearFavoritesConfirm by remember { mutableStateOf(false) }

    val onHistoryPage = pagerState.currentPage == 0

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundDark)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            MobilePageTopBar(
                title = "追剧与收藏",
                actions = {
                    val canClear = if (onHistoryPage) recentWatchHistory.isNotEmpty() else favorites.isNotEmpty()
                    if (canClear) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(SurfaceVariant)
                                .border(0.5.dp, CardBorderSubtle, RoundedCornerShape(50))
                                .bounceClick(pressedScale = 0.92f) {
                                    if (onHistoryPage) showClearHistoryConfirm = true
                                    else showClearFavoritesConfirm = true
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "清空",
                                tint = TextSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "清空",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }
            )

            // 顶部分段胶囊切换：观看历史 | 我的收藏（支持左右横滑切换）
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MobileSelectableChip(
                    label = "观看历史 (${recentWatchHistory.size})",
                    selected = pagerState.currentPage == 0,
                    leadingIcon = Icons.Default.History,
                    onClick = { scope.launch { pagerState.animateScrollToPage(0) } }
                )
                MobileSelectableChip(
                    label = "我的收藏 (${favorites.size})",
                    selected = pagerState.currentPage == 1,
                    leadingIcon = Icons.Default.FavoriteBorder,
                    onClick = { scope.launch { pagerState.animateScrollToPage(1) } }
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { page ->
                if (page == 0) {
                    WatchHistoryGridTab(
                        historyItems = recentWatchHistory,
                        onPlay = onPlayFromHistory,
                        onDeleteSingle = { viewModel.deleteWatchHistory(it.id) }
                    )
                } else {
                    FavoritesGridTab(
                        favorites = favorites,
                        onOpenDetail = onNavigateToDetail,
                        onRemoveSingle = { favoritesViewModel.removeFavorite(it) }
                    )
                }
            }
        }

        if (showClearHistoryConfirm) {
            ConfirmDialog(
                title = "清空观看历史",
                message = "确定要清空所有观看进度记录吗？\n此操作不可恢复。",
                onConfirm = {
                    viewModel.clearAllWatchHistory()
                    showClearHistoryConfirm = false
                },
                onDismiss = { showClearHistoryConfirm = false }
            )
        }

        if (showClearFavoritesConfirm) {
            ConfirmDialog(
                title = "清空我的收藏",
                message = "确定要移除收藏夹中的所有影片吗？",
                onConfirm = {
                    favoritesViewModel.clearAllFavorites()
                    showClearFavoritesConfirm = false
                },
                onDismiss = { showClearFavoritesConfirm = false }
            )
        }
    }
}

@Composable
private fun WatchHistoryGridTab(
    historyItems: List<WatchHistoryItem>,
    onPlay: (WatchHistoryItem) -> Unit,
    onDeleteSingle: (WatchHistoryItem) -> Unit
) {
    val columns = HOME_ROW_VISIBLE_CARDS
    val rows = remember(historyItems) { historyItems.chunked(columns) }

    if (historyItems.isEmpty()) {
        MobileEmptyState(
            title = "暂无播放记录",
            subtitle = "观看过的电影与剧集会自动记录上次进度",
            icon = Icons.Default.History
        )
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 4.dp, bottom = 36.dp)
    ) {
        itemsIndexed(
            items = rows,
            key = { idx, row -> "hist_row_${idx}_${row.firstOrNull()?.id ?: idx}" }
        ) { _, chunk ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                chunk.forEach { item ->
                    MobileHistoryPosterCard(
                        historyItem = item,
                        onClick = { onPlay(item) },
                        onDelete = { onDeleteSingle(item) },
                        modifier = Modifier.weight(1f)
                    )
                }
                repeat((columns - chunk.size).coerceAtLeast(0)) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun FavoritesGridTab(
    favorites: List<FavoriteItem>,
    onOpenDetail: (String) -> Unit,
    onRemoveSingle: (FavoriteItem) -> Unit
) {
    val columns = HOME_ROW_VISIBLE_CARDS
    val rows = remember(favorites) { favorites.chunked(columns) }

    if (favorites.isEmpty()) {
        MobileEmptyState(
            title = "还没有收藏的影片",
            subtitle = "在影片详情页点击「收藏」，追剧更新不迷路",
            icon = Icons.Default.FavoriteBorder
        )
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 4.dp, bottom = 36.dp)
    ) {
        itemsIndexed(
            items = rows,
            key = { idx, row -> "fav_row_${idx}_${row.firstOrNull()?.mediaId ?: idx}" }
        ) { _, chunk ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                chunk.forEach { item ->
                    MobileFavoritePosterCard(
                        favoriteItem = item,
                        onClick = { onOpenDetail(item.mediaId) },
                        onRemove = { onRemoveSingle(item) },
                        modifier = Modifier.weight(1f)
                    )
                }
                repeat((columns - chunk.size).coerceAtLeast(0)) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun MobileHistoryPosterCard(
    historyItem: WatchHistoryItem,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val watchedTime = formatDuration(historyItem.progress)
    val episodeBadge = historyItem.episodeTitle?.takeIf { it.isNotBlank() }
    val progressPercent = if (historyItem.duration > 0) {
        (historyItem.progress.toFloat() / historyItem.duration).coerceIn(0f, 1f)
    } else 0f

    val cardShape = RoundedCornerShape(12.dp)

    Column(
        modifier = modifier.bounceClick(pressedScale = 0.95f, onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(cardShape)
                .background(SurfaceDark)
                .border(0.6.dp, CardBorderSubtle, cardShape)
        ) {
            val imageUrl = historyItem.coverImageModel()
            if (imageUrl != null) {
                AsyncImage(
                    model = remember(context, imageUrl) {
                        ImageRequest.Builder(context)
                            .data(imageUrl)
                            .size(420, 630)
                            .crossfade(140)
                            .build()
                    },
                    contentDescription = historyItem.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(36.dp),
                        tint = TextMuted.copy(alpha = 0.5f)
                    )
                }
            }

            // 右上角单条删除按钮
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(5.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.58f))
                    .bounceClick(pressedScale = 0.85f, haptic = true, onClick = onDelete),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "删除记录",
                    tint = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.size(13.dp)
                )
            }

            // 底部渐变与观看进度
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.84f))
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 7.dp, vertical = 6.dp)
            ) {
                Text(
                    text = if (historyItem.isWatched) "已看完" else "看至 $watchedTime",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White.copy(alpha = 0.95f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (progressPercent > 0f) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp)
                            .clip(RoundedCornerShape(1.5.dp))
                            .background(Color.White.copy(alpha = 0.22f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progressPercent.coerceAtLeast(0.05f))
                                .height(2.5.dp)
                                .background(PrimaryYellow)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = historyItem.title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (!episodeBadge.isNullOrBlank()) {
            Text(
                text = episodeBadge,
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun MobileFavoritePosterCard(
    favoriteItem: FavoriteItem,
    onClick: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val subtitle = remember(favoriteItem.year, favoriteItem.genres) {
        buildList {
            favoriteItem.year?.takeIf { it.isNotBlank() && it != "0" }?.let { add(it) }
            if (favoriteItem.genres.isNotEmpty()) {
                add(favoriteItem.genres.take(2).joinToString(" / "))
            }
        }.joinToString(" · ")
    }
    val cardShape = RoundedCornerShape(12.dp)

    Column(
        modifier = modifier.bounceClick(pressedScale = 0.95f, onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(cardShape)
                .background(SurfaceDark)
                .border(0.6.dp, CardBorderSubtle, cardShape)
        ) {
            VodPosterImage(
                posterUrl = favoriteItem.coverImageUrl(),
                contentDescription = favoriteItem.title,
                modifier = Modifier.fillMaxSize(),
                crossfade = true
            )

            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Favorite,
                    contentDescription = null,
                    tint = AccentPink,
                    modifier = Modifier.size(13.dp)
                )
            }

            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(5.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.58f))
                    .bounceClick(pressedScale = 0.85f, haptic = true, onClick = onRemove),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "取消收藏",
                    tint = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.size(13.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = favoriteItem.title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (subtitle.isNotBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun formatDuration(millis: Long): String {
    val seconds = (millis / 1000).toInt().coerceAtLeast(0)
    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    val secs = seconds % 60
    return if (hours > 0) {
        String.format("%d:%02d:%02d", hours, minutes, secs)
    } else {
        String.format("%d:%02d", minutes, secs)
    }
}
