package com.lemon.yingshi.tv.ui.screens.filter

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.lemon.yingshi.tv.data.remote.model.MacCmsIds
import com.lemon.yingshi.tv.data.remote.model.MacCmsSortOption
import com.lemon.yingshi.tv.ui.components.MobileEmptyState
import com.lemon.yingshi.tv.ui.components.MobilePageTopBar
import com.lemon.yingshi.tv.ui.components.MobileSelectableChip
import com.lemon.yingshi.tv.ui.components.bounceClick
import com.lemon.yingshi.tv.ui.screens.home.HOME_ROW_VISIBLE_CARDS
import com.lemon.yingshi.tv.ui.screens.home.InfiniteListFooter
import com.lemon.yingshi.tv.ui.screens.home.MacCmsSkeletonRow
import com.lemon.yingshi.tv.ui.screens.home.MobilePosterGridRow
import com.lemon.yingshi.tv.ui.screens.home.ScrollToTopFab
import com.lemon.yingshi.tv.ui.theme.BackgroundDark
import com.lemon.yingshi.tv.ui.theme.CardBorderSubtle
import com.lemon.yingshi.tv.ui.theme.PrimaryYellow
import com.lemon.yingshi.tv.ui.theme.SurfaceDark
import com.lemon.yingshi.tv.ui.theme.SurfaceVariant
import com.lemon.yingshi.tv.ui.theme.TextPrimary
import com.lemon.yingshi.tv.ui.theme.TextSecondary
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

private const val FILTER_COLUMNS = HOME_ROW_VISIBLE_CARDS

@Composable
fun FilterScreen(
    onNavigateBack: () -> Unit,
    onNavigateToDetail: (String) -> Unit,
    viewModel: FilterViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val showCollapsedSummary by remember {
        derivedStateOf { listState.firstVisibleItemIndex >= 1 }
    }
    val showScrollToTop by remember {
        derivedStateOf { listState.firstVisibleItemIndex >= 5 }
    }

    LaunchedEffect(
        listState,
        uiState.items.size,
        uiState.hasMoreResults,
        uiState.isLoading,
        uiState.isLoadingMore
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
                    uiState.hasMoreResults &&
                    !uiState.isLoading &&
                    !uiState.isLoadingMore &&
                    uiState.items.isNotEmpty()
                ) {
                    viewModel.loadMore()
                }
            }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundDark)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            MobilePageTopBar(
                title = "片库探索",
                subtitle = if (uiState.totalCount > 0) "共筛选出 ${uiState.totalCount} 部影片" else null,
                actions = {
                    if (uiState.isConfigured) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(SurfaceVariant)
                                .border(0.5.dp, CardBorderSubtle, RoundedCornerShape(10.dp))
                                .bounceClick(pressedScale = 0.9f, onClick = viewModel::retry),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "刷新",
                                tint = TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            )

            if (!uiState.isConfigured && !uiState.isLoading) {
                MobileEmptyState(
                    title = "尚未配置视频源",
                    subtitle = uiState.error ?: "请先在设置中配置 MacCMS 服务器地址",
                    icon = Icons.Default.Dns,
                    actionLabel = "重新检测",
                    onAction = viewModel::retry
                )
            } else {
                if (uiState.treeCategories.isNotEmpty()) {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(uiState.treeCategories, key = { it.category.typeId }) { nav ->
                            val selected = nav.category.typeId == uiState.selectedNavTypeId
                            MobileSelectableChip(
                                label = nav.category.label,
                                selected = selected,
                                onClick = {
                                    viewModel.selectNavCategory(nav.category)
                                    scope.launch { listState.scrollToItem(0) }
                                }
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = showCollapsedSummary,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(SurfaceDark.copy(alpha = 0.96f))
                            .bounceClick(pressedScale = 0.99f, debounceMs = 0L) {
                                scope.launch { listState.animateScrollToItem(0) }
                            }
                            .padding(horizontal = 16.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${uiState.filterSummary} · ${uiState.selectedSort.label}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            color = PrimaryYellow,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "展开筛选",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = null,
                                tint = TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                val rows = remember(uiState.items) { uiState.items.chunked(FILTER_COLUMNS) }

                Box(modifier = Modifier.weight(1f)) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 32.dp)
                    ) {
                        item(key = "filter_chips_panel") {
                            MobileFilterChipsSection(
                                uiState = uiState,
                                onTypeSelected = viewModel::selectSecondaryType,
                                onAreaSelected = viewModel::selectArea,
                                onLangSelected = viewModel::selectLang,
                                onYearSelected = viewModel::selectYear,
                                onPlotSelected = viewModel::selectPlot,
                                onSortSelected = viewModel::selectSort
                            )
                        }

                        when {
                            uiState.isLoading && uiState.items.isEmpty() -> {
                                items(4, key = { "filter_skeleton_$it" }) {
                                    Box(modifier = Modifier.padding(vertical = 7.dp)) {
                                        MacCmsSkeletonRow(cardCount = FILTER_COLUMNS)
                                    }
                                }
                            }
                            uiState.error != null && uiState.items.isEmpty() -> {
                                item(key = "filter_error") {
                                    MobileEmptyState(
                                        title = uiState.error.orEmpty(),
                                        subtitle = "请检查网络连接或切换其它视频源",
                                        icon = Icons.Default.VideoLibrary,
                                        actionLabel = "重试",
                                        onAction = viewModel::retry
                                    )
                                }
                            }
                            rows.isEmpty() -> {
                                item(key = "filter_empty") {
                                    MobileEmptyState(
                                        title = "暂无符合条件的影片",
                                        subtitle = "尝试放宽年份、地区或类型筛选条件",
                                        icon = Icons.Default.VideoLibrary
                                    )
                                }
                            }
                            else -> {
                                itemsIndexed(
                                    items = rows,
                                    key = { idx, row -> "filter_row_${idx}_${row.firstOrNull()?.vodId ?: idx}" }
                                ) { _, chunk ->
                                    MobilePosterGridRow(
                                        chunk = chunk,
                                        columns = FILTER_COLUMNS,
                                        horizontalPadding = 16.dp,
                                        onVodClick = { vod ->
                                            viewModel.cacheVodForDetail(vod)
                                            onNavigateToDetail(MacCmsIds.encode(vod.vodId))
                                        }
                                    )
                                }

                                item(key = "filter_footer") {
                                    InfiniteListFooter(
                                        isLoadingMore = uiState.isLoadingMore,
                                        hasMore = uiState.hasMoreResults,
                                        itemCount = uiState.items.size
                                    )
                                }
                            }
                        }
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
        }
    }
}

@Composable
private fun MobileFilterChipsSection(
    uiState: FilterUiState,
    onTypeSelected: (Int) -> Unit,
    onAreaSelected: (String) -> Unit,
    onLangSelected: (String) -> Unit,
    onYearSelected: (String) -> Unit,
    onPlotSelected: (String) -> Unit,
    onSortSelected: (MacCmsSortOption) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (uiState.secondaryChildren.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                item(key = "sec_all") {
                    FilterSubChip(
                        label = "全部分类",
                        selected = uiState.selectedTypeId == 0,
                        onClick = { onTypeSelected(0) }
                    )
                }
                items(uiState.secondaryChildren, key = { "sec_${it.typeId}" }) { child ->
                    FilterSubChip(
                        label = child.label,
                        selected = uiState.selectedTypeId == child.typeId,
                        onClick = { onTypeSelected(child.typeId) }
                    )
                }
            }
        }

        if (uiState.plotOptions.isNotEmpty()) {
            FilterStringOptionRow(
                allLabel = "全部类型",
                options = uiState.plotOptions,
                selectedValue = uiState.selectedPlot,
                onSelect = onPlotSelected
            )
        }

        if (uiState.areaOptions.isNotEmpty()) {
            FilterStringOptionRow(
                allLabel = "全部地区",
                options = uiState.areaOptions,
                selectedValue = uiState.selectedArea,
                onSelect = onAreaSelected
            )
        }

        if (uiState.yearOptions.isNotEmpty()) {
            FilterStringOptionRow(
                allLabel = "全部年份",
                options = uiState.yearOptions,
                selectedValue = uiState.selectedYear,
                onSelect = onYearSelected
            )
        }

        if (uiState.langOptions.isNotEmpty()) {
            FilterStringOptionRow(
                allLabel = "全部语言",
                options = uiState.langOptions,
                selectedValue = uiState.selectedLang,
                onSelect = onLangSelected
            )
        }

        if (uiState.sortOptions.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(uiState.sortOptions, key = { "sort_${it.name}" }) { option ->
                    FilterSubChip(
                        label = option.label,
                        selected = uiState.selectedSort == option,
                        onClick = { onSortSelected(option) }
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp)
                .height(0.5.dp)
                .background(CardBorderSubtle)
        )
    }
}

@Composable
private fun FilterStringOptionRow(
    allLabel: String,
    options: List<String>,
    selectedValue: String,
    onSelect: (String) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        item(key = "all_$allLabel") {
            FilterSubChip(
                label = allLabel,
                selected = selectedValue.isBlank(),
                onClick = { onSelect("") }
            )
        }
        items(options, key = { "${allLabel}_$it" }) { opt ->
            FilterSubChip(
                label = opt,
                selected = selectedValue == opt,
                onClick = { onSelect(opt) }
            )
        }
    }
}

@Composable
private fun FilterSubChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(
                if (selected) PrimaryYellow.copy(alpha = 0.16f) else Color.Transparent
            )
            .then(
                if (selected) {
                    Modifier.border(0.8.dp, PrimaryYellow.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                } else {
                    Modifier
                }
            )
            .bounceClick(pressedScale = 0.94f, debounceMs = 0L, onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) PrimaryYellow else TextSecondary,
            maxLines = 1
        )
    }
}
