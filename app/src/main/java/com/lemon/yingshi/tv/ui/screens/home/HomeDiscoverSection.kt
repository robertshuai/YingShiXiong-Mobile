package com.lemon.yingshi.tv.ui.screens.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.lemon.yingshi.tv.data.remote.model.MacCmsVodItem
import com.lemon.yingshi.tv.ui.theme.PrimaryYellow
import com.lemon.yingshi.tv.ui.theme.TextMuted
import com.lemon.yingshi.tv.ui.theme.TextPrimary

@Composable
fun HomeDiscoverGrid(
    items: List<MacCmsVodItem>,
    onItemClick: (MacCmsVodItem) -> Unit,
    showSkeleton: Boolean,
    columns: Int = HOME_ROW_VISIBLE_CARDS,
    /** 固定预留行数，避免切分类时行数变化导致整页跳动 */
    reservedRows: Int = HOME_DISCOVER_ROWS,
    onMoveUp: (() -> Boolean)? = null,
    /** 每行首列左键：回到当前侧栏选中项 */
    onMoveLeft: (() -> Boolean)? = null,
    /** 翻页后可聚焦到本页第一张卡 */
    firstCardFocusRequester: FocusRequester? = null,
    contentStartPadding: androidx.compose.ui.unit.Dp = 16.dp,
    contentEndPadding: androidx.compose.ui.unit.Dp = 20.dp
) {
    val rowGap = 20.dp
    val hGap = 12.dp
    val titleBlock = 22.dp

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val innerWidth = maxWidth - contentStartPadding - contentEndPadding
        val cardWidth = (innerWidth - hGap * (columns - 1)) / columns
        val cardHeight = cardWidth * 3f / 2f
        val rowHeight = cardHeight + titleBlock
        val minGridHeight = rowHeight * reservedRows + rowGap * (reservedRows - 1)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = minGridHeight),
            verticalArrangement = Arrangement.spacedBy(rowGap)
        ) {
            if (showSkeleton) {
                repeat(reservedRows) {
                    MacCmsSkeletonRow(
                        cardCount = columns,
                        contentStartPadding = contentStartPadding,
                        contentEndPadding = contentEndPadding
                    )
                }
            } else {
                val rows = remember(items, columns) { items.chunked(columns) }
                rows.forEachIndexed { rowIndex, chunk ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = contentStartPadding, end = contentEndPadding),
                        horizontalArrangement = Arrangement.spacedBy(hGap)
                    ) {
                        chunk.forEachIndexed { colIndex, vod ->
                            val isFirstCol = colIndex == 0
                            val isLastCol = colIndex == chunk.lastIndex
                            val isFirstCard = rowIndex == 0 && colIndex == 0
                            Box(modifier = Modifier.weight(1f)) {
                                MacCmsVodCard(
                                    vod = vod,
                                    onClick = { onItemClick(vod) },
                                    fillWidth = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(
                                            if (isFirstCard && firstCardFocusRequester != null) {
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
                                                // 顶行上键：有回调则走回调，否则原地（禁止系统焦点跳到侧栏首页）
                                                Key.DirectionUp ->
                                                    if (rowIndex == 0) {
                                                        onMoveUp?.invoke() ?: true
                                                    } else {
                                                        false
                                                    }
                                                Key.DirectionLeft ->
                                                    if (isFirstCol && onMoveLeft != null) {
                                                        onMoveLeft()
                                                    } else {
                                                        false
                                                    }
                                                // 行末右移：原地；下键交给下方翻页条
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
                // 不足预留行时用等高占位撑住，避免切页/切分类高度塌陷
                val filledRows = rows.size
                repeat((reservedRows - filledRows).coerceAtLeast(0)) {
                    Spacer(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(rowHeight)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun HomeDiscoverPager(
    currentPage: Int,
    totalPages: Int,
    totalCount: Int,
    enabled: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onMoveLeft: (() -> Boolean)? = null,
    modifier: Modifier = Modifier
) {
    val pages = totalPages.coerceAtLeast(1)
    // 始终占位，避免空结果时翻页条消失导致高度跳动
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        DiscoverPageButton(
            label = "上一页",
            enabled = enabled && currentPage > 1 && totalCount > 0,
            onClick = onPrev,
            modifier = Modifier.onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.DirectionLeft -> onMoveLeft?.invoke() ?: false
                    // 翻页条已是内容最底：下键原地
                    Key.DirectionDown -> true
                    else -> false
                }
            }
        )
        Text(
            text = when {
                totalCount > 0 -> "第 $currentPage/$pages 页 · 共 $totalCount 部"
                else -> "暂无分页"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = TextMuted,
            modifier = Modifier.widthIn(min = 160.dp)
        )
        DiscoverPageButton(
            label = "下一页",
            enabled = enabled && currentPage < pages && totalCount > 0,
            onClick = onNext,
            modifier = Modifier.onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.DirectionRight, Key.DirectionDown -> true
                    else -> false
                }
            }
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun DiscoverPageButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }
    // 与发现 Tab / 侧栏一致：聚焦黄底黑字，无半透明橄榄底
    val container = when {
        !enabled -> Color.Transparent
        focused -> PrimaryYellow
        else -> Color.Transparent
    }
    val labelColor = when {
        !enabled -> TextMuted
        focused -> Color.Black
        else -> TextPrimary
    }
    Box(
        modifier = modifier
            .clip(DiscoverCapsuleShape)
            .background(if (enabled) Color(0xFF1E2430) else Color.Transparent)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = if (enabled) TextPrimary else TextMuted
        )
    }
}
