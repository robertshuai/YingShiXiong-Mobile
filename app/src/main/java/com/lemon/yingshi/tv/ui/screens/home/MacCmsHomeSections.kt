package com.lemon.yingshi.tv.ui.screens.home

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lemon.yingshi.tv.data.remote.model.MacCmsVodItem
import com.lemon.yingshi.tv.domain.model.MediaType
import com.lemon.yingshi.tv.domain.model.mapMacCmsTypeName
import com.lemon.yingshi.tv.ui.components.VodPosterImage
import com.lemon.yingshi.tv.ui.components.bounceClick
import com.lemon.yingshi.tv.ui.components.rememberShimmerBrush
import com.lemon.yingshi.tv.ui.theme.AccentBlue
import com.lemon.yingshi.tv.ui.theme.AccentOrange
import com.lemon.yingshi.tv.ui.theme.AccentPink
import com.lemon.yingshi.tv.ui.theme.AccentPurple
import com.lemon.yingshi.tv.ui.theme.CardBorderSubtle
import com.lemon.yingshi.tv.ui.theme.OnPrimaryDark
import com.lemon.yingshi.tv.ui.theme.PrimaryYellow
import com.lemon.yingshi.tv.ui.theme.SecondaryGreen
import com.lemon.yingshi.tv.ui.theme.SurfaceDark
import com.lemon.yingshi.tv.ui.theme.TextMuted
import com.lemon.yingshi.tv.ui.theme.TextPrimary

fun accentColorForCategory(typeName: String): Color {
    return when (mapMacCmsTypeName(typeName)) {
        MediaType.TV_SHOW -> SecondaryGreen
        MediaType.ANIME -> AccentOrange
        MediaType.MOVIE -> PrimaryYellow
        MediaType.VARIETY -> AccentPink
        MediaType.CONCERT -> AccentPurple
        MediaType.DOCUMENTARY -> AccentBlue
        else -> PrimaryYellow
    }
}

@Composable
fun MacCmsVodRow(
    items: List<MacCmsVodItem>,
    onItemClick: (MacCmsVodItem) -> Unit,
    showMore: Boolean,
    moreLabel: String,
    onMoreClick: () -> Unit,
    currentRowFocusRequesters: List<FocusRequester>? = null,
    headerFocusRequesters: List<FocusRequester> = emptyList(),
    isFirstContentRow: Boolean = false,
    onFocusedColumnChanged: (Int) -> Unit = {},
    showTopVersionBadge: Boolean = false,
    topVersionBadgeFocusRequester: FocusRequester? = null,
    upRowFocusRequesters: List<FocusRequester>? = null,
    downRowFocusRequesters: List<FocusRequester>? = null,
    showSkeleton: Boolean = false,
    skeletonCount: Int = HOME_SKELETON_CARD_COUNT,
    contentStartPadding: Dp = 16.dp,
    contentEndPadding: Dp = 16.dp
) {
    if (showSkeleton) {
        MacCmsSkeletonRow(
            cardCount = skeletonCount,
            contentStartPadding = contentStartPadding,
            contentEndPadding = contentEndPadding
        )
        return
    }

    val displayCount = items.size.coerceAtMost(HOME_MACCMS_MAX_ITEMS)
    val totalItems = displayCount + if (showMore) 1 else 0

    LazyRow(
        contentPadding = PaddingValues(start = contentStartPadding, end = contentEndPadding),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(count = totalItems, key = { index ->
            if (index < displayCount) "cms_${items[index].vodId}" else "more_$moreLabel"
        }) { index ->
            if (index < displayCount) {
                val vod = items[index]
                MacCmsVodCard(
                    vod = vod,
                    onClick = { onItemClick(vod) },
                    cardWidth = 116.dp,
                    cardHeight = 174.dp
                )
            } else {
                MoreMediaCard(
                    label = moreLabel,
                    onClick = onMoreClick,
                    width = 116.dp,
                    height = 174.dp
                )
            }
        }
    }
}

@Composable
fun MacCmsSkeletonRow(
    cardCount: Int = HOME_SKELETON_CARD_COUNT,
    contentStartPadding: Dp = 16.dp,
    contentEndPadding: Dp = 16.dp
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = contentStartPadding, end = contentEndPadding),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        repeat(cardCount) {
            MacCmsSkeletonCard(modifier = Modifier.weight(1f))
        }
    }
}

@Composable
fun MacCmsSkeletonCard(modifier: Modifier = Modifier) {
    val shimmer = rememberShimmerBrush()
    Column(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(12.dp))
                .background(shimmer)
                .border(0.5.dp, CardBorderSubtle, RoundedCornerShape(12.dp))
        )
        Spacer(modifier = Modifier.height(7.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth(0.82f)
                .height(13.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(shimmer)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth(0.5f)
                .height(10.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(shimmer)
        )
    }
}

@Composable
fun RecommendedSkeletonSection() {
    MacCmsSkeletonRow(cardCount = HOME_ROW_VISIBLE_CARDS)
}

@Composable
fun MacCmsVodCard(
    vod: MacCmsVodItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    /** true：宽度由外层 weight/fill 决定，高度按 2:3 海报比 */
    fillWidth: Boolean = false,
    cardWidth: Dp = 120.dp,
    cardHeight: Dp = 180.dp,
    showSubtitle: Boolean = true
) {
    val cardShape = RoundedCornerShape(12.dp)
    val subtitleText = remember(vod.vodYear, vod.typeName, vod.vodArea) {
        listOfNotNull(
            vod.vodYear?.trim()?.takeIf { it.isNotBlank() && it != "0" },
            vod.typeName?.trim()?.takeIf { it.isNotBlank() }
        ).joinToString(" · ")
    }
    val validScore = remember(vod.vodScore) {
        vod.vodScore?.toFloatOrNull()?.takeIf { it > 0.1f && it <= 10f }?.let {
            String.format("%.1f", it)
        }
    }

    Column(
        modifier = modifier
            .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier.width(cardWidth))
            .bounceClick(pressedScale = 0.95f, onClick = onClick)
    ) {
        val posterModifier = if (fillWidth) {
            Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
        } else {
            Modifier
                .width(cardWidth)
                .height(cardHeight)
        }
        Box(
            modifier = posterModifier
                .clip(cardShape)
                .background(SurfaceDark)
                .border(0.6.dp, CardBorderSubtle, cardShape)
        ) {
            VodPosterImage(
                posterUrl = vod.vodPic,
                thumbUrl = vod.vodPicThumb,
                contentDescription = vod.vodName,
                modifier = Modifier.fillMaxSize(),
                crossfade = true,
                overlay = {
                    // 底部渐变暗角，保证更新集数与标签清晰可读
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .align(Alignment.BottomCenter)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.78f)
                                    )
                                )
                            )
                    )

                    if (validScore != null) {
                        Box(
                            modifier = Modifier
                                .padding(6.dp)
                                .align(Alignment.TopStart)
                                .clip(RoundedCornerShape(6.dp))
                                .background(PrimaryYellow.copy(alpha = 0.94f))
                                .padding(horizontal = 5.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = validScore,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = OnPrimaryDark,
                                maxLines = 1
                            )
                        }
                    }

                    val remarks = vod.vodRemarks?.trim()
                    if (!remarks.isNullOrBlank()) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(horizontal = 6.dp, vertical = 5.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(Color.Black.copy(alpha = 0.62f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = remarks,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White.copy(alpha = 0.95f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            )
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = vod.vodName,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (showSubtitle && subtitleText.isNotBlank()) {
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = subtitleText,
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
