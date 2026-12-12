package com.lemon.yingshi.tv.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.compose.AsyncImagePainter
import coil.request.ImageRequest
import com.lemon.yingshi.tv.ui.theme.SurfaceDark
import com.lemon.yingshi.tv.ui.theme.TextMuted

@Composable
fun VodPosterImage(
    posterUrl: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    thumbUrl: String? = null,
    contentScale: ContentScale = ContentScale.Crop,
    showFocusPlayIcon: Boolean = false,
    isFocused: Boolean = false,
    iconSize: Dp = 36.dp,
    /** 详情页头图等全宽大图设为 true，使用高清解码尺寸避免模糊 */
    highRes: Boolean = false,
    crossfade: Boolean = true,
    overlay: @Composable BoxScope.() -> Unit = {}
) {
    val context = LocalContext.current
    val imageUrl = posterUrl?.takeIf { it.isNotBlank() }
        ?: thumbUrl?.takeIf { it.isNotBlank() }

    val decodeWidth = if (highRes) 1080 else 420
    val decodeHeight = if (highRes) 1560 else 630

    var loadState by remember(imageUrl) {
        mutableStateOf<AsyncImagePainter.State>(AsyncImagePainter.State.Empty)
    }

    val request = remember(context, imageUrl, decodeWidth, decodeHeight, crossfade) {
        imageUrl?.let { url ->
            ImageRequest.Builder(context)
                .data(url)
                .size(decodeWidth, decodeHeight)
                .crossfade(if (crossfade) 140 else 0)
                .build()
        }
    }

    Box(modifier = modifier.background(SurfaceDark)) {
        if (request == null || loadState is AsyncImagePainter.State.Error) {
            if (!isFocused) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Movie,
                        contentDescription = null,
                        tint = TextMuted.copy(alpha = 0.45f),
                        modifier = Modifier.size(iconSize)
                    )
                }
            }
        } else {
            if (loadState !is AsyncImagePainter.State.Success) {
                VodPosterSkeleton(modifier = Modifier.fillMaxSize())
            }
            AsyncImage(
                model = request,
                contentDescription = contentDescription,
                modifier = Modifier.fillMaxSize(),
                contentScale = contentScale,
                onState = { loadState = it }
            )
        }

        if (showFocusPlayIcon && isFocused) {
            MediaCardFocusPlayIcon(isFocused = true, iconSize = iconSize)
        }
        overlay()
    }
}

@Composable
fun VodPosterSkeleton(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.background(rememberShimmerBrush())
    )
}
