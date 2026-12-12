package com.lemon.yingshi.tv.ui.screens.favorites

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.lemon.yingshi.tv.ui.components.MobileEmptyState
import com.lemon.yingshi.tv.ui.components.MobilePageTopBar
import com.lemon.yingshi.tv.ui.components.bounceClick
import com.lemon.yingshi.tv.ui.screens.home.HOME_ROW_VISIBLE_CARDS
import com.lemon.yingshi.tv.ui.screens.recentwatching.MobileFavoritePosterCard
import com.lemon.yingshi.tv.ui.screens.settings.ConfirmDialog
import com.lemon.yingshi.tv.ui.theme.BackgroundDark
import com.lemon.yingshi.tv.ui.theme.CardBorderSubtle
import com.lemon.yingshi.tv.ui.theme.SurfaceVariant
import com.lemon.yingshi.tv.ui.theme.TextSecondary

@Composable
fun FavoritesScreen(
    onNavigateBack: () -> Unit,
    onNavigateToDetail: (String) -> Unit,
    viewModel: FavoritesViewModel = hiltViewModel()
) {
    val favorites by viewModel.favorites.collectAsState()
    var showClearConfirm by remember { mutableStateOf(false) }
    val columns = HOME_ROW_VISIBLE_CARDS
    val rows = remember(favorites) { favorites.chunked(columns) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundDark)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            MobilePageTopBar(
                title = "我的收藏",
                subtitle = if (favorites.isNotEmpty()) "共收藏 ${favorites.size} 部影片" else null,
                onNavigateBack = onNavigateBack,
                actions = {
                    if (favorites.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(SurfaceVariant)
                                .border(0.5.dp, CardBorderSubtle, RoundedCornerShape(50))
                                .bounceClick(pressedScale = 0.92f) { showClearConfirm = true }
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

            if (favorites.isEmpty()) {
                MobileEmptyState(
                    title = "暂无收藏内容",
                    subtitle = "在影片详情页点击「收藏」，即可添加到这里",
                    icon = Icons.Default.FavoriteBorder
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 6.dp, bottom = 36.dp)
                ) {
                    itemsIndexed(
                        items = rows,
                        key = { idx, row -> "fav_page_row_${idx}_${row.firstOrNull()?.mediaId ?: idx}" }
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
                                    onClick = { onNavigateToDetail(item.mediaId) },
                                    onRemove = { viewModel.removeFavorite(item) },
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
        }

        if (showClearConfirm) {
            ConfirmDialog(
                title = "清空收藏夹",
                message = "确定要清空所有已收藏的影片吗？",
                onConfirm = {
                    viewModel.clearAllFavorites()
                    showClearConfirm = false
                },
                onDismiss = { showClearConfirm = false }
            )
        }
    }
}
