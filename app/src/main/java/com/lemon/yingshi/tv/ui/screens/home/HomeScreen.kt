package com.lemon.yingshi.tv.ui.screens.home

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshContainer
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.lemon.yingshi.tv.R
import com.lemon.yingshi.tv.data.remote.model.MacCmsIds
import com.lemon.yingshi.tv.data.remote.model.MacCmsServerEntry
import com.lemon.yingshi.tv.data.remote.model.MacCmsVodItem
import com.lemon.yingshi.tv.domain.service.DownloadService
import com.lemon.yingshi.tv.domain.service.WatchHistoryItem
import com.lemon.yingshi.tv.ui.components.DownloadProgressToast
import com.lemon.yingshi.tv.ui.components.MobileEmptyState
import com.lemon.yingshi.tv.ui.components.MobilePrimaryButton
import com.lemon.yingshi.tv.ui.components.MobileSecondaryButton
import com.lemon.yingshi.tv.ui.components.MobileSelectableChip
import com.lemon.yingshi.tv.ui.components.NotificationBar
import com.lemon.yingshi.tv.ui.components.VersionUpdateBadge
import com.lemon.yingshi.tv.ui.components.VersionUpdateDialog
import com.lemon.yingshi.tv.ui.components.bounceClick
import com.lemon.yingshi.tv.ui.theme.BackgroundDark
import com.lemon.yingshi.tv.ui.theme.CardBorderSubtle
import com.lemon.yingshi.tv.ui.theme.GlassBorder
import com.lemon.yingshi.tv.ui.theme.OnPrimaryDark
import com.lemon.yingshi.tv.ui.theme.PrimaryYellow
import com.lemon.yingshi.tv.ui.theme.SecondaryGreen
import com.lemon.yingshi.tv.ui.theme.SurfaceDark
import com.lemon.yingshi.tv.ui.theme.SurfaceElevated
import com.lemon.yingshi.tv.ui.theme.SurfaceVariant
import com.lemon.yingshi.tv.ui.theme.TextMuted
import com.lemon.yingshi.tv.ui.theme.TextPrimary
import com.lemon.yingshi.tv.ui.theme.TextSecondary
import com.lemon.yingshi.tv.ui.viewmodel.MacCmsConfigViewModel
import com.lemon.yingshi.tv.ui.viewmodel.VersionUpdateViewModel
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

private const val HOME_SECTION_MAX_ITEMS = HOME_HISTORY_MAX_ITEMS

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onNavigateToDetail: (String) -> Unit,
    onNavigateToSearch: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToRecentWatching: () -> Unit = {},
    onNavigateToFavorites: () -> Unit = {},
    onNavigateToRecommended: () -> Unit = {},
    onNavigateToOfflineDownloads: () -> Unit = {},
    onNavigateToFilter: (typeId: Int, navTypeId: Int) -> Unit = { _, _ -> },
    onPlayFromHistory: (WatchHistoryItem) -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel(),
    macCmsHomeViewModel: MacCmsHomeViewModel = hiltViewModel(),
    macCmsConfigViewModel: MacCmsConfigViewModel = hiltViewModel(),
    versionUpdateViewModel: VersionUpdateViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val uiScope = rememberCoroutineScope()

    val serverList by macCmsConfigViewModel.serverList.collectAsState()
    val currentServerUrl by macCmsConfigViewModel.serverUrl.collectAsState()
    val currentSiteName by macCmsConfigViewModel.siteName.collectAsState()
    var showServerPicker by remember { mutableStateOf(false) }

    val recentWatchHistory by viewModel.recentWatchHistory.collectAsState()
    val currentNotification by viewModel.currentNotification.collectAsState()

    val macCmsHomeState by macCmsHomeViewModel.uiState.collectAsState()
    val isHomeRefreshing by macCmsHomeViewModel.isRefreshing.collectAsState()

    val contentTabs = remember { HomeSidebarItem.ordered.filter { it.isContent } }
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { contentTabs.size })
    val tabRowState = rememberLazyListState()

    // 每次回到首页检查通知与刷新策略
    LaunchedEffect(Unit) {
        viewModel.refreshNotifications()
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                macCmsHomeViewModel.onHomeVisible()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // HorizontalPager 切换到分类频道时，懒加载该分类的第一页并滚动顶部 Tab 居中可见
    LaunchedEffect(pagerState.currentPage, macCmsHomeState.isConfigured, currentServerUrl) {
        val currentTab = contentTabs.getOrNull(pagerState.currentPage) ?: return@LaunchedEffect
        runCatching { tabRowState.animateScrollToItem((pagerState.currentPage - 1).coerceAtLeast(0)) }
        if (currentTab.isCategory && macCmsHomeState.isConfigured) {
            macCmsHomeViewModel.ensureMobileCategoryFeed(currentTab)
        }
    }

    // 版本更新检查
    val hasUpdate by versionUpdateViewModel.hasUpdate.collectAsState()
    val versionInfo by versionUpdateViewModel.versionInfo.collectAsState()
    var showVersionUpdateDialog by remember { mutableStateOf(false) }
    var showTopVersionBadge by remember(versionInfo?.versionName, hasUpdate) { mutableStateOf(true) }
    val versionUpdateBadgeFocusRequester = remember { FocusRequester() }

    val startVersionDownload: () -> Unit = startVersionDownload@{
        val currentVersionInfo = versionInfo ?: return@startVersionDownload
        showTopVersionBadge = false
        showVersionUpdateDialog = false
        versionUpdateViewModel.startDownloadProgress()
        val downloadService = DownloadService(context)
        uiScope.launch {
            downloadService.downloadApk(
                versionInfo = currentVersionInfo,
                onProgress = { progress -> versionUpdateViewModel.updateDownloadProgress(progress) },
                onComplete = { apkFile ->
                    versionUpdateViewModel.completeDownload()
                    if (apkFile != null) {
                        downloadService.installApk(apkFile)
                    }
                }
            )
        }
    }

    LaunchedEffect(Unit) {
        delay(500)
        val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
        versionUpdateViewModel.checkForUpdates(packageInfo.versionCode)
    }

    // 非首页 Tab 按返回键先回到「首页」Tab；已在首页 Tab 再双击退出
    var backPressedOnce by remember { mutableStateOf(false) }
    var backPressJob by remember { mutableStateOf<Job?>(null) }

    BackHandler {
        if (pagerState.currentPage != 0) {
            uiScope.launch { pagerState.animateScrollToPage(0) }
            return@BackHandler
        }
        if (backPressedOnce) {
            backPressJob?.cancel()
            (context as? Activity)?.finish()
        } else {
            backPressedOnce = true
            Toast.makeText(context, "再按一次退出影视熊", Toast.LENGTH_SHORT).show()
            backPressJob = uiScope.launch {
                delay(2000)
                backPressedOnce = false
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundDark)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            val activeServerLabel = serverList
                .firstOrNull { it.url == currentServerUrl }
                ?.name
                ?.takeIf { it.isNotBlank() }
                ?: currentSiteName.takeIf { it.isNotBlank() }
                ?: if (macCmsHomeState.isConfigured) "默认片源" else "配置片源"

            HomeHeader(
                isRefreshing = isHomeRefreshing,
                isConfigured = macCmsHomeState.isConfigured,
                currentSourceName = activeServerLabel,
                onFavoritesClick = onNavigateToFavorites,
                onSourceClick = { showServerPicker = true }
            )

            currentNotification?.let { notification ->
                NotificationBar(
                    notification = notification,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            MobileSearchBar(
                onSearchClick = onNavigateToSearch,
                onFilterClick = { onNavigateToFilter(-1, -1) }
            )

            MobileCategoryTabs(
                tabs = contentTabs,
                selectedIndex = pagerState.currentPage,
                listState = tabRowState,
                onSelectIndex = { targetIndex ->
                    uiScope.launch { pagerState.animateScrollToPage(targetIndex) }
                }
            )

            HorizontalPager(
                state = pagerState,
                beyondBoundsPageCount = 1,
                key = { contentTabs[it].key },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { pageIndex ->
                val tabItem = contentTabs[pageIndex]
                if (tabItem == HomeSidebarItem.HOME) {
                    MobileHomeMainFeed(
                        homeState = macCmsHomeState,
                        isRefreshing = isHomeRefreshing,
                        recentWatchHistory = recentWatchHistory,
                        onRefresh = { macCmsHomeViewModel.loadHome(forceRefresh = true) },
                        onSelectDiscoverTab = { macCmsHomeViewModel.selectDiscoverTab(it) },
                        onLoadMoreDiscover = { macCmsHomeViewModel.loadMoreDiscover() },
                        onNavigateToRecentWatching = onNavigateToRecentWatching,
                        onNavigateToSettings = onNavigateToSettings,
                        onPlayFromHistory = onPlayFromHistory,
                        onVodClick = { vod ->
                            macCmsHomeViewModel.cacheVodForDetail(vod)
                            onNavigateToDetail(MacCmsIds.encode(vod.vodId))
                        }
                    )
                } else {
                    val categoryFeed = macCmsHomeState.mobileCategoryFeeds[tabItem.key]
                    MobileCategoryInfiniteFeed(
                        tabItem = tabItem,
                        isConfigured = macCmsHomeState.isConfigured,
                        globalError = macCmsHomeState.error,
                        feed = categoryFeed,
                        onRefresh = {
                            macCmsHomeViewModel.ensureMobileCategoryFeed(tabItem, forceRefresh = true)
                        },
                        onLoadMore = {
                            macCmsHomeViewModel.loadMoreMobileCategory(tabItem)
                        },
                        onOpenFilter = {
                            onNavigateToFilter(-1, -1)
                        },
                        onNavigateToSettings = onNavigateToSettings,
                        onVodClick = { vod ->
                            macCmsHomeViewModel.cacheVodForDetail(vod)
                            onNavigateToDetail(MacCmsIds.encode(vod.vodId))
                        }
                    )
                }
            }
        }

        if (showServerPicker) {
            ServerPickerDialog(
                servers = serverList,
                currentUrl = currentServerUrl,
                onSelect = { entry ->
                    showServerPicker = false
                    macCmsConfigViewModel.saveServerUrl(entry.url, entry.name)
                },
                onManageServers = {
                    showServerPicker = false
                    onNavigateToSettings()
                },
                onDismiss = { showServerPicker = false }
            )
        }

        val showVersionBadgeOverlay = hasUpdate && versionInfo != null && showTopVersionBadge
        if (showVersionBadgeOverlay) {
            val ver = versionInfo!!
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .zIndex(20f)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(top = 8.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                VersionUpdateBadge(
                    versionName = ver.versionName,
                    onClick = startVersionDownload,
                    onDismiss = { showTopVersionBadge = false },
                    focusRequester = versionUpdateBadgeFocusRequester,
                    headerFocusRequesters = emptyList(),
                    focusedHeaderColumnIndex = 0
                )
            }
        }

        if (showVersionUpdateDialog && versionInfo != null) {
            VersionUpdateDialog(
                versionInfo = versionInfo!!,
                onUpdate = startVersionDownload,
                onCancel = { showVersionUpdateDialog = false }
            )
        }

        val isDownloading by versionUpdateViewModel.isDownloading.collectAsState()
        val downloadProgress by versionUpdateViewModel.downloadProgress.collectAsState()
        if (isDownloading) {
            DownloadProgressToast(progress = downloadProgress)
        }
    }
}

@Composable
private fun HomeHeader(
    isRefreshing: Boolean,
    isConfigured: Boolean,
    currentSourceName: String,
    onFavoritesClick: () -> Unit,
    onSourceClick: () -> Unit
) {
    val context = LocalContext.current
    // 仅在首次组合时缓存图标 Bitmap，杜绝每次重组重新分配内存
    val launcherBitmap = remember(context) {
        ContextCompat.getDrawable(context, R.mipmap.ic_launcher)?.toBitmap(96, 96)?.asImageBitmap()
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (launcherBitmap != null) {
            Image(
                bitmap = launcherBitmap,
                contentDescription = "影视熊",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
            Spacer(modifier = Modifier.width(10.dp))
        }

        Text(
            text = "影视熊",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )

        Spacer(modifier = Modifier.weight(1f))

        // 顶部快捷收藏入口
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(SurfaceVariant)
                .border(0.6.dp, CardBorderSubtle, CircleShape)
                .bounceClick(pressedScale = 0.9f, onClick = onFavoritesClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.FavoriteBorder,
                contentDescription = "我的收藏",
                tint = TextPrimary,
                modifier = Modifier.size(18.dp)
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        // 片源切换胶囊
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(SurfaceVariant)
                .border(0.6.dp, GlassBorder, RoundedCornerShape(50))
                .bounceClick(pressedScale = 0.95f, onClick = onSourceClick)
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (isConfigured) SecondaryGreen else PrimaryYellow)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = currentSourceName,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.width(2.dp))
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = "切换片源",
                tint = PrimaryYellow,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun MobileSearchBar(
    onSearchClick: () -> Unit,
    onFilterClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .height(42.dp)
                .clip(RoundedCornerShape(50))
                .background(SurfaceDark)
                .border(0.7.dp, CardBorderSubtle, RoundedCornerShape(50))
                .bounceClick(pressedScale = 0.98f, onClick = onSearchClick)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = "搜索",
                tint = PrimaryYellow.copy(alpha = 0.9f),
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "搜索电影、剧集、动漫、综艺…",
                style = MaterialTheme.typography.bodyMedium,
                color = TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(SurfaceDark)
                .border(0.7.dp, CardBorderSubtle, CircleShape)
                .bounceClick(pressedScale = 0.92f, onClick = onFilterClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Tune,
                contentDescription = "分类筛选",
                tint = TextSecondary,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

@Composable
private fun MobileCategoryTabs(
    tabs: List<HomeSidebarItem>,
    selectedIndex: Int,
    listState: LazyListState,
    onSelectIndex: (Int) -> Unit
) {
    LazyRow(
        state = listState,
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        itemsIndexed(tabs, key = { _, item -> item.key }) { index, item ->
            val selected = index == selectedIndex
            val bgColor by animateColorAsState(
                targetValue = if (selected) PrimaryYellow else SurfaceDark,
                animationSpec = tween(160),
                label = "homeTabBg"
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(bgColor)
                    .then(
                        if (!selected) {
                            Modifier.border(0.6.dp, CardBorderSubtle, RoundedCornerShape(20.dp))
                        } else {
                            Modifier
                        }
                    )
                    .bounceClick(
                        pressedScale = 0.94f,
                        debounceMs = 0L,
                        haptic = !selected,
                        onClick = { onSelectIndex(index) }
                    )
                    .padding(horizontal = 16.dp, vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = item.label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) OnPrimaryDark else TextSecondary
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MobileHomeMainFeed(
    homeState: MacCmsHomeUiState,
    isRefreshing: Boolean,
    recentWatchHistory: List<WatchHistoryItem>,
    onRefresh: () -> Unit,
    onSelectDiscoverTab: (HomeDiscoverTab) -> Unit,
    onLoadMoreDiscover: () -> Unit,
    onNavigateToRecentWatching: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onPlayFromHistory: (WatchHistoryItem) -> Unit,
    onVodClick: (MacCmsVodItem) -> Unit
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val pullRefreshState = rememberPullToRefreshState()
    val currentDiscoverLoading by androidx.compose.runtime.rememberUpdatedState(homeState.isDiscoverLoading)
    val currentRefreshing by androidx.compose.runtime.rememberUpdatedState(isRefreshing)

    LaunchedEffect(pullRefreshState.isRefreshing) {
        if (pullRefreshState.isRefreshing) {
            onRefresh()
            delay(160)
            withTimeoutOrNull(10_000L) {
                snapshotFlow { currentDiscoverLoading || (currentRefreshing && homeState.discoverItems.isEmpty()) }
                    .first { !it }
            }
            pullRefreshState.endRefresh()
        }
    }

    // 触底前 2 行自动无限加载下一页
    val hasMoreDiscover = homeState.discoverPage < homeState.discoverPageCount
    LaunchedEffect(
        listState,
        homeState.discoverItems.size,
        hasMoreDiscover,
        homeState.isDiscoverLoading,
        homeState.isDiscoverLoadingMore
    ) {
        snapshotFlow {
            val layout = listState.layoutInfo
            val lastVisible = layout.visibleItemsInfo.lastOrNull()?.index ?: 0
            val total = layout.totalItemsCount
            total > 0 && lastVisible >= total - 3
        }
            .distinctUntilChanged()
            .collect { nearBottom ->
                if (nearBottom &&
                    hasMoreDiscover &&
                    !homeState.isDiscoverLoading &&
                    !homeState.isDiscoverLoadingMore &&
                    homeState.discoverItems.isNotEmpty()
                ) {
                    onLoadMoreDiscover()
                }
            }
    }

    val showScrollToTop by remember {
        derivedStateOf { listState.firstVisibleItemIndex >= 5 }
    }

    val discoverItems = homeState.discoverItems
    val showSkeleton = discoverItems.isEmpty() && (homeState.isDiscoverLoading || isRefreshing)
    val discoverRows = remember(discoverItems) { discoverItems.chunked(HOME_ROW_VISIBLE_CARDS) }

    val subTabs = remember(homeState.isDiscoverRecommendEmpty) {
        listOf(HomeDiscoverTab.LATEST) +
            if (!homeState.isDiscoverRecommendEmpty) listOf(HomeDiscoverTab.RECOMMEND) else emptyList()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds()
            .nestedScroll(pullRefreshState.nestedScrollConnection)
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 4.dp, bottom = 32.dp)
        ) {
            if (recentWatchHistory.isNotEmpty()) {
                item(key = "history_header") {
                    HomeSectionHeader(
                        title = "继续观看",
                        actionText = "全部 ${recentWatchHistory.size} >",
                        onActionClick = onNavigateToRecentWatching
                    )
                }
                item(key = "history_row") {
                    MobileRecentWatchingRow(
                        watchHistoryItems = recentWatchHistory,
                        onItemClick = onPlayFromHistory,
                        onMoreClick = onNavigateToRecentWatching
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                }
            }

            item(key = "discover_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(18.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(PrimaryYellow)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (homeState.discoverTab == HomeDiscoverTab.RECOMMEND) "精选推荐" else "最近更新",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }

                    if (subTabs.size > 1) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            subTabs.forEach { tab ->
                                MobileSelectableChip(
                                    label = if (tab == HomeDiscoverTab.RECOMMEND) "推荐" else "最新",
                                    selected = homeState.discoverTab == tab,
                                    compact = true,
                                    onClick = { onSelectDiscoverTab(tab) }
                                )
                            }
                        }
                    } else if (homeState.discoverTotal > 0) {
                        Text(
                            text = "共 ${homeState.discoverTotal} 部",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextMuted
                        )
                    }
                }
            }

            when {
                !homeState.isConfigured -> {
                    item(key = "unconfigured") {
                        MobileEmptyState(
                            title = "尚未配置视频源",
                            subtitle = homeState.error ?: "添加你的 MacCMS 接口地址即可畅享片库",
                            icon = Icons.Default.Dns,
                            actionLabel = "前往配置片源",
                            onAction = onNavigateToSettings
                        )
                    }
                }
                showSkeleton -> {
                    items(4, key = { "home_skeleton_$it" }) {
                        Box(modifier = Modifier.padding(vertical = 7.dp)) {
                            MacCmsSkeletonRow(cardCount = HOME_ROW_VISIBLE_CARDS)
                        }
                    }
                }
                discoverRows.isEmpty() -> {
                    item(key = "discover_empty") {
                        MobileEmptyState(
                            title = homeState.discoverError ?: homeState.error ?: "暂无影片内容",
                            subtitle = "下拉刷新或点击右上角切换其它视频源试试",
                            icon = Icons.Default.VideoLibrary,
                            actionLabel = "重新加载",
                            onAction = onRefresh
                        )
                    }
                }
                else -> {
                    itemsIndexed(
                        items = discoverRows,
                        key = { idx, row -> "discover_row_${idx}_${row.firstOrNull()?.vodId ?: idx}" }
                    ) { _, chunk ->
                        MobilePosterGridRow(
                            chunk = chunk,
                            columns = HOME_ROW_VISIBLE_CARDS,
                            onVodClick = onVodClick
                        )
                    }

                    item(key = "discover_footer") {
                        InfiniteListFooter(
                            isLoadingMore = homeState.isDiscoverLoadingMore,
                            hasMore = hasMoreDiscover,
                            itemCount = discoverItems.size
                        )
                    }
                }
            }
        }

        if (pullRefreshState.isRefreshing || pullRefreshState.verticalOffset > 0.5f) {
            PullToRefreshContainer(
                state = pullRefreshState,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .graphicsLayer {
                        alpha = (pullRefreshState.verticalOffset / 48f).coerceIn(0f, 1f)
                            .let { if (pullRefreshState.isRefreshing) 1f else it }
                    },
                containerColor = SurfaceElevated,
                contentColor = PrimaryYellow
            )
        }

        ScrollToTopFab(
            visible = showScrollToTop,
            onClick = { scope.launch { listState.animateScrollToItem(0) } },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 16.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MobileCategoryInfiniteFeed(
    tabItem: HomeSidebarItem,
    isConfigured: Boolean,
    globalError: String?,
    feed: MobileCategoryFeed?,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onOpenFilter: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onVodClick: (MacCmsVodItem) -> Unit
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val pullRefreshState = rememberPullToRefreshState()

    val isLoading = feed == null || (feed.isLoading && feed.items.isEmpty())
    val items = feed?.items.orEmpty()
    val rows = remember(items) { items.chunked(HOME_ROW_VISIBLE_CARDS) }
    val hasMore = feed != null && feed.page < feed.pageCount
    val currentCatLoading by androidx.compose.runtime.rememberUpdatedState(feed?.isLoading == true)

    LaunchedEffect(pullRefreshState.isRefreshing) {
        if (pullRefreshState.isRefreshing) {
            onRefresh()
            delay(160)
            withTimeoutOrNull(10_000L) {
                snapshotFlow { currentCatLoading }
                    .first { !it }
            }
            pullRefreshState.endRefresh()
        }
    }

    LaunchedEffect(listState, items.size, hasMore, feed?.isLoading, feed?.isLoadingMore) {
        snapshotFlow {
            val layout = listState.layoutInfo
            val lastVisible = layout.visibleItemsInfo.lastOrNull()?.index ?: 0
            val total = layout.totalItemsCount
            total > 0 && lastVisible >= total - 3
        }
            .distinctUntilChanged()
            .collect { nearBottom ->
                if (nearBottom &&
                    hasMore &&
                    feed?.isLoading == false &&
                    feed.isLoadingMore == false &&
                    items.isNotEmpty()
                ) {
                    onLoadMore()
                }
            }
    }

    val showScrollToTop by remember {
        derivedStateOf { listState.firstVisibleItemIndex >= 5 }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds()
            .nestedScroll(pullRefreshState.nestedScrollConnection)
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 4.dp, bottom = 32.dp)
        ) {
            item(key = "cat_header_${tabItem.key}") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(18.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(accentColorForCategory(tabItem.label))
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${tabItem.label}最新",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        if ((feed?.total ?: 0) > 0) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${feed?.total} 部",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextMuted
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(SurfaceVariant)
                            .bounceClick(pressedScale = 0.94f, onClick = onOpenFilter)
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = null,
                            tint = PrimaryYellow,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "按条件筛选",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = TextSecondary
                        )
                    }
                }
            }

            when {
                !isConfigured -> {
                    item(key = "cat_unconfigured") {
                        MobileEmptyState(
                            title = "尚未配置视频源",
                            subtitle = globalError ?: "请先在设置中配置 MacCMS 服务器",
                            icon = Icons.Default.Settings,
                            actionLabel = "前往设置",
                            onAction = onNavigateToSettings
                        )
                    }
                }
                isLoading -> {
                    items(4, key = { "cat_skeleton_${tabItem.key}_$it" }) {
                        Box(modifier = Modifier.padding(vertical = 7.dp)) {
                            MacCmsSkeletonRow(cardCount = HOME_ROW_VISIBLE_CARDS)
                        }
                    }
                }
                rows.isEmpty() -> {
                    item(key = "cat_empty") {
                        MobileEmptyState(
                            title = feed?.error ?: globalError ?: "暂无${tabItem.label}内容",
                            subtitle = "当前站点没有该分类数据，可尝试切换其它视频源",
                            icon = Icons.Default.VideoLibrary,
                            actionLabel = "重试",
                            onAction = onRefresh
                        )
                    }
                }
                else -> {
                    itemsIndexed(
                        items = rows,
                        key = { idx, row -> "cat_${tabItem.key}_${idx}_${row.firstOrNull()?.vodId ?: idx}" }
                    ) { _, chunk ->
                        MobilePosterGridRow(
                            chunk = chunk,
                            columns = HOME_ROW_VISIBLE_CARDS,
                            onVodClick = onVodClick
                        )
                    }

                    item(key = "cat_footer_${tabItem.key}") {
                        InfiniteListFooter(
                            isLoadingMore = feed?.isLoadingMore == true,
                            hasMore = hasMore,
                            itemCount = items.size
                        )
                    }
                }
            }
        }

        if (pullRefreshState.isRefreshing || pullRefreshState.verticalOffset > 0.5f) {
            PullToRefreshContainer(
                state = pullRefreshState,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .graphicsLayer {
                        alpha = (pullRefreshState.verticalOffset / 48f).coerceIn(0f, 1f)
                            .let { if (pullRefreshState.isRefreshing) 1f else it }
                    },
                containerColor = SurfaceElevated,
                contentColor = PrimaryYellow
            )
        }

        ScrollToTopFab(
            visible = showScrollToTop,
            onClick = { scope.launch { listState.animateScrollToItem(0) } },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 16.dp)
        )
    }
}

@Composable
internal fun MobilePosterGridRow(
    chunk: List<MacCmsVodItem>,
    columns: Int = HOME_ROW_VISIBLE_CARDS,
    horizontalPadding: Dp = 16.dp,
    onVodClick: (MacCmsVodItem) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding, vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        chunk.forEach { vod ->
            MacCmsVodCard(
                vod = vod,
                onClick = { onVodClick(vod) },
                fillWidth = true,
                modifier = Modifier.weight(1f)
            )
        }
        repeat((columns - chunk.size).coerceAtLeast(0)) {
            Spacer(modifier = Modifier.weight(1f))
        }
    }
}

@Composable
internal fun InfiniteListFooter(
    isLoadingMore: Boolean,
    hasMore: Boolean,
    itemCount: Int
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 18.dp),
        contentAlignment = Alignment.Center
    ) {
        when {
            isLoadingMore -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = PrimaryYellow,
                        strokeWidth = 2.dp
                    )
                    Text(
                        text = "正在加载更多…",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextMuted
                    )
                }
            }
            !hasMore && itemCount > 0 -> {
                Text(
                    text = "— 已展示全部 $itemCount 部影片 —",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted.copy(alpha = 0.7f)
                )
            }
        }
    }
}

@Composable
internal fun ScrollToTopFab(
    visible: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180)) + scaleIn(tween(180)),
        exit = fadeOut(tween(150)) + scaleOut(tween(150)),
        modifier = modifier
    ) {
        Surface(
            shape = CircleShape,
            color = SurfaceElevated.copy(alpha = 0.94f),
            border = BorderStroke(0.8.dp, GlassBorder),
            shadowElevation = 6.dp,
            modifier = Modifier
                .size(42.dp)
                .bounceClick(pressedScale = 0.9f, onClick = onClick)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowUp,
                    contentDescription = "回到顶部",
                    tint = PrimaryYellow,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun HomeSectionHeader(
    title: String,
    actionText: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(18.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(PrimaryYellow)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            modifier = Modifier.weight(1f)
        )
        if (!actionText.isNullOrBlank() && onActionClick != null) {
            Text(
                text = actionText,
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .bounceClick(pressedScale = 0.94f, onClick = onActionClick)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun MobileRecentWatchingRow(
    watchHistoryItems: List<WatchHistoryItem>,
    onItemClick: (WatchHistoryItem) -> Unit,
    onMoreClick: () -> Unit
) {
    val displayItems = remember(watchHistoryItems) {
        watchHistoryItems.take(HOME_SECTION_MAX_ITEMS)
    }
    val showMore = watchHistoryItems.size > HOME_SECTION_MAX_ITEMS

    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(displayItems, key = { it.id }) { historyItem ->
            HistoryInfoCard(
                historyItem = historyItem,
                onClick = { onItemClick(historyItem) }
            )
        }
        if (showMore) {
            item(key = "history_more") {
                MoreMediaCard(
                    label = "全部记录",
                    onClick = onMoreClick,
                    width = 112.dp,
                    height = 88.dp
                )
            }
        }
    }
}

@Composable
private fun HistoryInfoCard(
    historyItem: WatchHistoryItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val episodeLabel = historyItem.episodeTitle
        ?.takeIf { it.isNotBlank() }
        ?: historyItem.episodeNumber?.let { "第${it}集" }
        ?: "正片"
    val progressPercent = when {
        historyItem.duration > 0 ->
            (historyItem.progress.toFloat() / historyItem.duration).coerceIn(0f, 1f)
        historyItem.progressPercent > 0 ->
            (historyItem.progressPercent / 100f).coerceIn(0f, 1f)
        else -> 0f
    }
    val progressText = when {
        historyItem.isWatched -> "已看完"
        historyItem.duration > 0 -> "看至 ${formatDuration(historyItem.progress)}"
        progressPercent > 0 -> "已看 ${(progressPercent * 100).toInt()}%"
        else -> "继续观看"
    }

    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .width(228.dp)
            .height(88.dp)
            .clip(shape)
            .background(SurfaceDark)
            .border(0.6.dp, CardBorderSubtle, shape)
            .bounceClick(pressedScale = 0.96f, onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(50.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(8.dp))
                    .background(SurfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                val imageUrl = historyItem.coverImageModel()
                if (imageUrl != null) {
                    AsyncImage(
                        model = remember(context, imageUrl) {
                            ImageRequest.Builder(context)
                                .data(imageUrl)
                                .size(150, 225)
                                .crossfade(120)
                                .build()
                        },
                        contentDescription = historyItem.title,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.58f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                        tint = PrimaryYellow
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = historyItem.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "$episodeLabel · $progressText",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(1.5.dp))
                        .background(Color.White.copy(alpha = 0.12f))
                ) {
                    if (progressPercent > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progressPercent.coerceAtLeast(0.05f))
                                .height(3.dp)
                                .clip(RoundedCornerShape(1.5.dp))
                                .background(PrimaryYellow)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ServerPickerDialog(
    servers: List<MacCmsServerEntry>,
    currentUrl: String,
    onSelect: (MacCmsServerEntry) -> Unit,
    onManageServers: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(SurfaceDark)
                .border(0.8.dp, GlassBorder, RoundedCornerShape(20.dp))
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "切换视频源",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = "共 ${servers.size} 个",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextMuted
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (servers.isEmpty()) {
                Text(
                    text = "暂未添加任何 MacCMS 视频源，请前往设置添加。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(servers, key = { it.url }) { entry ->
                        val isSelected = entry.url == currentUrl
                        val itemShape = RoundedCornerShape(12.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(itemShape)
                                .background(
                                    if (isSelected) PrimaryYellow.copy(alpha = 0.14f) else SurfaceVariant
                                )
                                .border(
                                    width = if (isSelected) 1.dp else 0.5.dp,
                                    color = if (isSelected) PrimaryYellow.copy(alpha = 0.6f) else CardBorderSubtle,
                                    shape = itemShape
                                )
                                .bounceClick(pressedScale = 0.98f) { onSelect(entry) }
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.name.ifBlank { entry.url },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isSelected) PrimaryYellow else TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = entry.url,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "当前选中",
                                    tint = PrimaryYellow,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MobileSecondaryButton(
                    text = "关闭",
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                )
                MobilePrimaryButton(
                    text = "管理片源",
                    onClick = onManageServers,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun MoreMediaCard(
    label: String,
    onClick: () -> Unit,
    width: Dp = 116.dp,
    height: Dp = 174.dp,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .width(width)
            .height(height)
            .clip(shape)
            .background(SurfaceVariant)
            .border(0.6.dp, CardBorderSubtle, shape)
            .bounceClick(pressedScale = 0.95f, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Default.VideoLibrary,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = PrimaryYellow
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun formatDuration(milliseconds: Long): String {
    val totalSeconds = TimeUnit.MILLISECONDS.toSeconds(milliseconds)
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format("%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%d:%02d", minutes, seconds)
    }
}
