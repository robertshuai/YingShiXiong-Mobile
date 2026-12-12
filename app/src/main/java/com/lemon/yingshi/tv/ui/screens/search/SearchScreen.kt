package com.lemon.yingshi.tv.ui.screens.search

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.lemon.yingshi.tv.data.remote.model.MacCmsIds
import com.lemon.yingshi.tv.data.remote.model.MacCmsServerEntry
import com.lemon.yingshi.tv.data.remote.model.MacCmsVodItem
import com.lemon.yingshi.tv.ui.components.MobileEmptyState
import com.lemon.yingshi.tv.ui.components.MobileSelectableChip
import com.lemon.yingshi.tv.ui.components.bounceClick
import com.lemon.yingshi.tv.ui.screens.home.HOME_ROW_VISIBLE_CARDS
import com.lemon.yingshi.tv.ui.screens.home.InfiniteListFooter
import com.lemon.yingshi.tv.ui.screens.home.MacCmsSkeletonRow
import com.lemon.yingshi.tv.ui.screens.home.MobilePosterGridRow
import com.lemon.yingshi.tv.ui.theme.BackgroundDark
import com.lemon.yingshi.tv.ui.theme.CardBorderSubtle
import com.lemon.yingshi.tv.ui.theme.GlassBorder
import com.lemon.yingshi.tv.ui.theme.OnPrimaryDark
import com.lemon.yingshi.tv.ui.theme.PrimaryYellow
import com.lemon.yingshi.tv.ui.theme.SurfaceDark
import com.lemon.yingshi.tv.ui.theme.SurfaceVariant
import com.lemon.yingshi.tv.ui.theme.TextMuted
import com.lemon.yingshi.tv.ui.theme.TextPrimary
import com.lemon.yingshi.tv.ui.theme.TextSecondary
import com.lemon.yingshi.tv.ui.viewmodel.MacCmsConfigViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged

@Composable
fun SearchScreen(
    onNavigateBack: () -> Unit,
    onNavigateToDetail: (String) -> Unit,
    viewModel: SearchViewModel = hiltViewModel(),
    configViewModel: MacCmsConfigViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val searchHistory by viewModel.searchHistory.collectAsState()
    val serverList by configViewModel.serverList.collectAsState()
    val currentServerUrl by configViewModel.serverUrl.collectAsState()

    val inputFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    // 进入搜索页自动聚焦并拉起软键盘
    LaunchedEffect(Unit) {
        if (searchQuery.isEmpty()) {
            delay(120)
            runCatching {
                inputFocusRequester.requestFocus()
                keyboardController?.show()
            }
        }
    }

    BackHandler(onBack = onNavigateBack)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundDark)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding()
        ) {
            MobileSearchTopInputBar(
                query = searchQuery,
                inputFocusRequester = inputFocusRequester,
                onQueryChange = viewModel::onSearchQueryChange,
                onSearch = {
                    keyboardController?.hide()
                    viewModel.search(page = 1, saveHistory = true)
                },
                onClear = {
                    viewModel.clearSearch()
                    runCatching {
                        inputFocusRequester.requestFocus()
                        keyboardController?.show()
                    }
                },
                onNavigateBack = {
                    keyboardController?.hide()
                    onNavigateBack()
                }
            )

            // 多资源站快捷切换条：找不到片或想对比清晰度时一键跨站重搜
            if (serverList.size > 1) {
                SearchSourceQuickSwitcher(
                    servers = serverList,
                    currentUrl = currentServerUrl,
                    onSelect = { entry -> viewModel.switchServerAndSearch(entry) }
                )
            }

            when (val state = uiState) {
                is SearchUiState.Initial -> {
                    SearchInitialContent(
                        searchHistory = searchHistory,
                        onHistoryClick = { query ->
                            keyboardController?.hide()
                            viewModel.onSearchQueryChange(query)
                            viewModel.search(page = 1, saveHistory = true)
                        },
                        onClearHistory = viewModel::clearHistory
                    )
                }
                is SearchUiState.Loading -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        repeat(3) {
                            MacCmsSkeletonRow(cardCount = HOME_ROW_VISIBLE_CARDS)
                        }
                    }
                }
                is SearchUiState.Success -> {
                    MobileSearchResultsList(
                        state = state,
                        onItemClick = { vod ->
                            keyboardController?.hide()
                            viewModel.recordCurrentQueryHistory()
                            viewModel.cacheVodForDetail(vod)
                            onNavigateToDetail(MacCmsIds.encode(vod.vodId))
                        },
                        onLoadMore = viewModel::loadMore
                    )
                }
                is SearchUiState.Empty -> {
                    MobileEmptyState(
                        title = "未找到「$searchQuery」相关影片",
                        subtitle = if (serverList.size > 1) {
                            "可点击上方片源标签切换其它站点试试"
                        } else {
                            "建议精简关键词（如只输入核心片名）后重试"
                        },
                        icon = Icons.Default.SearchOff
                    )
                }
                is SearchUiState.Error -> {
                    MobileEmptyState(
                        title = state.message,
                        subtitle = "请检查网络或切换其它可用 MacCMS 服务器",
                        icon = Icons.Default.ErrorOutline,
                        actionLabel = "重试",
                        onAction = { viewModel.search(page = 1, saveHistory = false) }
                    )
                }
            }
        }
    }
}

@Composable
private fun MobileSearchTopInputBar(
    query: String,
    inputFocusRequester: FocusRequester,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onClear: () -> Unit,
    onNavigateBack: () -> Unit
) {
    var inputFocused by remember { mutableStateOf(false) }
    val pillShape = RoundedCornerShape(50)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(SurfaceVariant)
                .border(0.6.dp, GlassBorder, CircleShape)
                .bounceClick(pressedScale = 0.9f, onClick = onNavigateBack),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "返回",
                tint = TextPrimary,
                modifier = Modifier.size(20.dp)
            )
        }

        Row(
            modifier = Modifier
                .weight(1f)
                .height(42.dp)
                .clip(pillShape)
                .background(SurfaceDark)
                .border(
                    width = if (inputFocused) 1.2.dp else 0.7.dp,
                    color = if (inputFocused) PrimaryYellow.copy(alpha = 0.85f) else CardBorderSubtle,
                    shape = pillShape
                )
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = if (inputFocused) PrimaryYellow else TextMuted,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))

            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(inputFocusRequester)
                    .onFocusChanged { inputFocused = it.isFocused },
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary),
                cursorBrush = SolidColor(PrimaryYellow),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                decorationBox = { innerTextField ->
                    if (query.isEmpty()) {
                        Text(
                            text = "输入片名、主演或导演…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted
                        )
                    }
                    innerTextField()
                }
            )

            if (query.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .bounceClick(pressedScale = 0.88f, debounceMs = 0L, onClick = onClear),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Clear,
                        contentDescription = "清空",
                        tint = TextMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .height(40.dp)
                .clip(pillShape)
                .background(if (query.isNotBlank()) PrimaryYellow else SurfaceVariant)
                .bounceClick(
                    enabled = query.isNotBlank(),
                    pressedScale = 0.94f,
                    onClick = onSearch
                )
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "搜索",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (query.isNotBlank()) OnPrimaryDark else TextMuted
            )
        }
    }
}

@Composable
private fun SearchSourceQuickSwitcher(
    servers: List<MacCmsServerEntry>,
    currentUrl: String,
    onSelect: (MacCmsServerEntry) -> Unit
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(servers, key = { it.url }) { entry ->
            val selected = entry.url == currentUrl
            MobileSelectableChip(
                label = entry.name.ifBlank { entry.url },
                selected = selected,
                compact = true,
                onClick = { if (!selected) onSelect(entry) }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SearchInitialContent(
    searchHistory: List<String>,
    onHistoryClick: (String) -> Unit,
    onClearHistory: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        if (searchHistory.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = null,
                        tint = PrimaryYellow,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "最近搜索",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .bounceClick(pressedScale = 0.92f, onClick = onClearHistory)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "清除历史",
                        tint = TextMuted,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "清空",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                searchHistory.forEach { keyword ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .background(SurfaceVariant)
                            .border(0.6.dp, CardBorderSubtle, RoundedCornerShape(18.dp))
                            .bounceClick(pressedScale = 0.94f) { onHistoryClick(keyword) }
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = keyword,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        } else {
            MobileEmptyState(
                title = "搜索全站片库",
                subtitle = "输入关键词即可实时联想查找电影、剧集与动漫",
                icon = Icons.Default.Search
            )
        }
    }
}

@Composable
private fun MobileSearchResultsList(
    state: SearchUiState.Success,
    onItemClick: (MacCmsVodItem) -> Unit,
    onLoadMore: () -> Unit
) {
    val listState = rememberLazyListState()
    val hasMore = state.page < state.pageCount
    val rows = remember(state.results) { state.results.chunked(HOME_ROW_VISIBLE_CARDS) }

    LaunchedEffect(listState, state.results.size, hasMore, state.isLoadingMore) {
        snapshotFlow {
            val layout = listState.layoutInfo
            val lastVisible = layout.visibleItemsInfo.lastOrNull()?.index ?: 0
            val total = layout.totalItemsCount
            total > 0 && lastVisible >= total - 3
        }
            .distinctUntilChanged()
            .collect { nearBottom ->
                if (nearBottom && hasMore && !state.isLoadingMore) {
                    onLoadMore()
                }
            }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        item(key = "search_summary") {
            Text(
                text = "共找到 ${state.total} 部相关影片",
                style = MaterialTheme.typography.labelMedium,
                color = TextMuted,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }

        itemsIndexed(
            items = rows,
            key = { idx, row -> "search_row_${idx}_${row.firstOrNull()?.vodId ?: idx}" }
        ) { _, chunk ->
            MobilePosterGridRow(
                chunk = chunk,
                columns = HOME_ROW_VISIBLE_CARDS,
                horizontalPadding = 16.dp,
                onVodClick = onItemClick
            )
        }

        item(key = "search_footer") {
            InfiniteListFooter(
                isLoadingMore = state.isLoadingMore,
                hasMore = hasMore,
                itemCount = state.results.size
            )
        }
    }
}
