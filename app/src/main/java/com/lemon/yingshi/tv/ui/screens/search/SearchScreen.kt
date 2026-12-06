@file:OptIn(ExperimentalComposeUiApi::class)

package com.lemon.yingshi.tv.ui.screens.search

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.tv.foundation.PivotOffsets
import androidx.tv.foundation.lazy.list.TvLazyColumn
import androidx.tv.foundation.lazy.list.TvLazyRow
import androidx.tv.foundation.lazy.list.items
import androidx.tv.foundation.lazy.list.rememberTvLazyListState
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.lemon.yingshi.tv.ui.components.touchTap
import com.lemon.yingshi.tv.data.remote.model.MacCmsIds
import com.lemon.yingshi.tv.data.remote.model.MacCmsVodItem
import com.lemon.yingshi.tv.ui.screens.home.HomeDiscoverPager
import com.lemon.yingshi.tv.ui.screens.home.MacCmsVodCard
import com.lemon.yingshi.tv.ui.theme.BackgroundDark
import com.lemon.yingshi.tv.ui.theme.GlassBackground
import com.lemon.yingshi.tv.ui.theme.PrimaryYellow
import com.lemon.yingshi.tv.ui.theme.SurfaceDark
import com.lemon.yingshi.tv.ui.theme.SurfaceVariant
import com.lemon.yingshi.tv.ui.theme.TextMuted
import com.lemon.yingshi.tv.ui.theme.TextPrimary
import com.lemon.yingshi.tv.ui.theme.TextSecondary
import kotlinx.coroutines.delay

private fun FocusRequester.tryRequestFocus(): Boolean =
    runCatching {
        requestFocus()
        true
    }.getOrDefault(false)

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun SearchScreen(
    onNavigateBack: () -> Unit,
    onNavigateToDetail: (String) -> Unit,
    viewModel: SearchViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val searchHistory by viewModel.searchHistory.collectAsState()

    val backFocusRequester = remember { FocusRequester() }
    val inputFocusRequester = remember { FocusRequester() }
    val searchActionFocusRequester = remember { FocusRequester() }
    val clearHistoryFocusRequester = remember { FocusRequester() }
    val firstHistoryFocusRequester = remember { FocusRequester() }
    val firstResultFocusRequester = remember { FocusRequester() }
    val fallbackContentFocusRequester = remember { FocusRequester() }
    val firstContentFocusRequester = when (uiState) {
        is SearchUiState.Success -> firstResultFocusRequester
        else -> if (searchHistory.isNotEmpty()) firstHistoryFocusRequester else fallbackContentFocusRequester
    }

    BackHandler(onBack = onNavigateBack)

    Box(modifier = Modifier.fillMaxSize().background(BackgroundDark)) {
        Column(modifier = Modifier.fillMaxSize().statusBarsPadding().imePadding()) {
            SearchBar(
                query = searchQuery,
                onQueryChange = viewModel::onSearchQueryChange,
                onSearch = { viewModel.search() },
                onClear = viewModel::clearSearch,
                onNavigateBack = onNavigateBack,
                backFocusRequester = backFocusRequester,
                inputFocusRequester = inputFocusRequester,
                searchActionFocusRequester = searchActionFocusRequester,
                clearHistoryFocusRequester = clearHistoryFocusRequester,
                firstContentFocusRequester = firstContentFocusRequester,
                hasSearchHistory = searchHistory.isNotEmpty() && uiState is SearchUiState.Initial
            )

            when (val state = uiState) {
                is SearchUiState.Initial -> {
                    SearchInitialContent(
                        searchHistory = searchHistory,
                        onHistoryClick = { query ->
                            viewModel.onSearchQueryChange(query)
                            viewModel.search()
                        },
                        onClearHistory = viewModel::clearHistory,
                        clearHistoryFocusRequester = clearHistoryFocusRequester,
                        firstHistoryFocusRequester = firstHistoryFocusRequester,
                        inputFocusRequester = inputFocusRequester
                    )
                }
                is SearchUiState.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = PrimaryYellow)
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "搜索中…",
                                style = MaterialTheme.typography.bodyLarge,
                                color = TextSecondary
                            )
                        }
                    }
                }
                is SearchUiState.Success -> {
                    SearchResultsGrid(
                        results = state.results,
                        total = state.total,
                        page = state.page,
                        pageCount = state.pageCount,
                        onItemClick = { vod ->
                            viewModel.cacheVodForDetail(vod)
                            onNavigateToDetail(MacCmsIds.encode(vod.vodId))
                        },
                        onPrevPage = { viewModel.goToPage(state.page - 1) },
                        onNextPage = { viewModel.goToPage(state.page + 1) },
                        firstResultFocusRequester = firstResultFocusRequester,
                        inputFocusRequester = inputFocusRequester
                    )
                }
                is SearchUiState.Empty -> {
                    SearchMessageState(
                        message = "未找到「$searchQuery」相关结果",
                        hint = "请尝试更换关键词后重新搜索"
                    )
                }
                is SearchUiState.Error -> {
                    SearchMessageState(
                        message = state.message,
                        hint = "请检查网络或 MacCMS 服务器配置"
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun SearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onClear: () -> Unit,
    onNavigateBack: () -> Unit,
    backFocusRequester: FocusRequester,
    inputFocusRequester: FocusRequester,
    searchActionFocusRequester: FocusRequester,
    clearHistoryFocusRequester: FocusRequester,
    firstContentFocusRequester: FocusRequester,
    hasSearchHistory: Boolean
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    var inputFocused by remember { mutableStateOf(false) }
    val inputShape = RoundedCornerShape(28.dp)

    fun submitSearch() {
        if (query.isBlank()) return
        keyboardController?.hide()
        onSearch()
    }

    fun moveToContentBelow(): Boolean {
        keyboardController?.hide()
        // 有历史时优先落到「清除历史」，否则落到历史芯片/结果
        if (hasSearchHistory && clearHistoryFocusRequester.tryRequestFocus()) return true
        return firstContentFocusRequester.tryRequestFocus()
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onNavigateBack,
                modifier = Modifier
                    .focusRequester(backFocusRequester)
                    .onPreviewKeyEvent { event ->
                        if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                        when (event.key) {
                            Key.DirectionRight -> inputFocusRequester.tryRequestFocus()
                            Key.DirectionDown -> moveToContentBelow()
                            Key.DirectionLeft, Key.DirectionUp -> true
                            else -> false
                        }
                    },
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = Color.Transparent,
                    contentColor = TextPrimary
                )
            ) {
                Icon(
                    imageVector = Icons.Default.ArrowBack,
                    contentDescription = "返回",
                    tint = TextPrimary,
                    modifier = Modifier.size(28.dp)
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            // 外层只负责样式；真正获焦的是内部 TextField（才有光标/可输入）
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(inputShape)
                    .background(SurfaceDark)
                    .border(
                        width = if (inputFocused) 2.dp else 1.dp,
                        color = if (inputFocused) PrimaryYellow else Color.White.copy(alpha = 0.12f),
                        shape = inputShape
                    ),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = if (inputFocused) PrimaryYellow else TextMuted,
                        modifier = Modifier.size(24.dp)
                    )

                    Spacer(modifier = Modifier.width(6.dp))

                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(inputFocusRequester)
                            .onFocusChanged { focusState ->
                                inputFocused = focusState.isFocused
                                if (focusState.isFocused) {
                                    keyboardController?.show()
                                } else {
                                    keyboardController?.hide()
                                }
                            }
                            .onPreviewKeyEvent { event ->
                                if (event.type != KeyEventType.KeyDown) {
                                    return@onPreviewKeyEvent false
                                }
                                when (event.key) {
                                    Key.Enter, Key.DirectionCenter -> {
                                        submitSearch()
                                        true
                                    }
                                    // TV：方向键用于控件跳转，不交给文本光标
                                    Key.DirectionLeft -> backFocusRequester.tryRequestFocus()
                                    Key.DirectionRight -> searchActionFocusRequester.tryRequestFocus()
                                    Key.DirectionDown -> moveToContentBelow()
                                    Key.DirectionUp -> true
                                    else -> false
                                }
                            },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = TextPrimary),
                        cursorBrush = SolidColor(PrimaryYellow),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { submitSearch() }),
                        decorationBox = { innerTextField ->
                            if (query.isEmpty()) {
                                Text(
                                    text = "搜索片名",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = TextMuted
                                )
                            }
                            innerTextField()
                        }
                    )

                    if (query.isNotEmpty()) {
                        IconButton(
                            onClick = onClear,
                            modifier = Modifier.focusProperties { canFocus = false },
                            colors = IconButtonDefaults.iconButtonColors(
                                containerColor = Color.Transparent,
                                contentColor = TextMuted
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = "清除",
                                tint = TextMuted,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            IconButton(
                onClick = ::submitSearch,
                modifier = Modifier
                    .focusRequester(searchActionFocusRequester)
                    .onPreviewKeyEvent { event ->
                        if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                        when (event.key) {
                            Key.DirectionLeft -> inputFocusRequester.tryRequestFocus()
                            Key.DirectionDown -> moveToContentBelow()
                            Key.DirectionRight, Key.DirectionUp -> true
                            else -> false
                        }
                    },
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = SurfaceVariant,
                    contentColor = PrimaryYellow
                )
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "搜索",
                    tint = PrimaryYellow,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun SearchInitialContent(
    searchHistory: List<String>,
    onHistoryClick: (String) -> Unit,
    onClearHistory: () -> Unit,
    clearHistoryFocusRequester: FocusRequester,
    firstHistoryFocusRequester: FocusRequester,
    inputFocusRequester: FocusRequester
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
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
                        tint = TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "搜索历史",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                }

                Button(
                    onClick = onClearHistory,
                    modifier = Modifier.touchTap(onClearHistory)
                        .focusRequester(clearHistoryFocusRequester)
                        .onPreviewKeyEvent { event ->
                            if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                            when (event.key) {
                                Key.DirectionUp -> inputFocusRequester.tryRequestFocus()
                                Key.DirectionDown, Key.DirectionLeft ->
                                    firstHistoryFocusRequester.tryRequestFocus()
                                Key.DirectionRight -> true
                                else -> false
                            }
                        },
                    colors = ButtonDefaults.colors(
                        containerColor = Color.Transparent,
                        contentColor = TextMuted,
                        focusedContainerColor = PrimaryYellow,
                        focusedContentColor = BackgroundDark
                    )
                ) {
                    Text("清除历史")
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            TvLazyRow(
                contentPadding = PaddingValues(end = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                pivotOffsets = PivotOffsets(parentFraction = 0.15f)
            ) {
                items(searchHistory, key = { it }) { history ->
                    val index = searchHistory.indexOf(history)
                    SearchHistoryChip(
                        query = history,
                        onClick = { onHistoryClick(history) },
                        modifier = Modifier
                            .then(
                                if (index == 0) {
                                    Modifier.focusRequester(firstHistoryFocusRequester)
                                } else {
                                    Modifier
                                }
                            )
                            .onPreviewKeyEvent { event ->
                                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                                when (event.key) {
                                    Key.DirectionUp ->
                                        // 优先清除历史，再回输入框
                                        clearHistoryFocusRequester.tryRequestFocus() ||
                                            inputFocusRequester.tryRequestFocus()
                                    else -> false
                                }
                            }
                    )
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 48.dp)
                    .focusRequester(firstHistoryFocusRequester)
                    .focusable(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = TextMuted,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "输入影片名称开始搜索",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "支持搜索电影、电视剧、综艺、动漫等内容",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun SearchHistoryChip(
    query: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier.touchTap(onClick),
        colors = CardDefaults.colors(
            containerColor = SurfaceVariant,
            focusedContainerColor = PrimaryYellow,
            pressedContainerColor = PrimaryYellow.copy(alpha = 0.85f)
        ),
        scale = CardDefaults.scale(focusedScale = 1.05f)
    ) {
        Text(
            text = query,
            style = MaterialTheme.typography.bodyMedium,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun SearchResultsGrid(
    results: List<MacCmsVodItem>,
    total: Int,
    page: Int,
    pageCount: Int,
    onItemClick: (MacCmsVodItem) -> Unit,
    onPrevPage: () -> Unit,
    onNextPage: () -> Unit,
    firstResultFocusRequester: FocusRequester,
    inputFocusRequester: FocusRequester
) {
    val listState = rememberTvLazyListState()
    var lastPage by remember { mutableStateOf(page) }

    LaunchedEffect(page, results.firstOrNull()?.vodId) {
        val pageChanged = lastPage != page
        lastPage = page
        runCatching { listState.scrollToItem(0) }
        if (!pageChanged || results.isEmpty()) return@LaunchedEffect
        delay(48)
        repeat(6) {
            if (firstResultFocusRequester.tryRequestFocus()) return@LaunchedEffect
            delay(40)
        }
    }

    TvLazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 48.dp),
        pivotOffsets = PivotOffsets(parentFraction = 0.12f)
    ) {
        item {
            Text(
                text = "共找到 $total 个结果 · 第 $page/$pageCount 页",
                style = MaterialTheme.typography.bodyMedium,
                color = TextMuted,
                modifier = Modifier.padding(start = 16.dp, end = 20.dp, bottom = 12.dp)
            )
        }

        item {
            SearchHomeStyleGrid(
                items = results,
                firstCardFocusRequester = firstResultFocusRequester,
                onMoveUp = { inputFocusRequester.tryRequestFocus() },
                onItemClick = onItemClick
            )
        }

        item {
            HomeDiscoverPager(
                currentPage = page,
                totalPages = pageCount.coerceAtLeast(1),
                totalCount = total,
                enabled = true,
                onPrev = onPrevPage,
                onNext = onNextPage,
                onMoveLeft = { true }
            )
        }
    }
}

@Composable
private fun SearchHomeStyleGrid(
    items: List<MacCmsVodItem>,
    firstCardFocusRequester: FocusRequester,
    onMoveUp: () -> Boolean,
    onItemClick: (MacCmsVodItem) -> Unit
) {
    val rowGap = 20.dp
    val hGap = 12.dp
    val contentStartPadding = 16.dp
    val contentEndPadding = 20.dp

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val columns = ((maxWidth - contentStartPadding - contentEndPadding) / 105.dp)
            .toInt().coerceIn(2, 7)
        val rows = remember(items, columns) { items.chunked(columns) }

        Column(
            modifier = Modifier
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(rowGap)
        ) {
            rows.forEachIndexed { rowIndex, chunk ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = contentStartPadding, end = contentEndPadding),
                    horizontalArrangement = Arrangement.spacedBy(hGap)
                ) {
                    chunk.forEachIndexed { colIndex, vod ->
                        val isFirstCard = rowIndex == 0 && colIndex == 0
                        val isFirstCol = colIndex == 0
                        val isLastCol = colIndex == chunk.lastIndex
                        Box(modifier = Modifier.weight(1f)) {
                            MacCmsVodCard(
                                vod = vod,
                                onClick = { onItemClick(vod) },
                                fillWidth = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (isFirstCard) {
                                            Modifier.focusRequester(firstCardFocusRequester)
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .onPreviewKeyEvent { event ->
                                        if (event.type != KeyEventType.KeyDown) {
                                            return@onPreviewKeyEvent false
                                        }
                                        when (event.key) {
                                            Key.DirectionUp ->
                                                if (rowIndex == 0) onMoveUp() else false
                                            Key.DirectionLeft -> isFirstCol
                                            Key.DirectionRight -> isLastCol
                                            else -> false
                                        }
                                    }
                            )
                        }
                    }
                    repeat((columns - chunk.size).coerceAtLeast(0)) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun SearchMessageState(
    message: String,
    hint: String
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(GlassBackground)
                .padding(horizontal = 32.dp, vertical = 24.dp)
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = hint,
                style = MaterialTheme.typography.bodyMedium,
                color = TextMuted
            )
        }
    }
}
