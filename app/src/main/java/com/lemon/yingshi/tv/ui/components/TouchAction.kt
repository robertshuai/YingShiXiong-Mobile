package com.lemon.yingshi.tv.ui.components

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput

// TV Material 1.0.0-alpha10 handles remote confirmation through its own key listener.
internal fun Modifier.touchTap(onClick: (() -> Unit)?): Modifier =
    if (onClick == null) this else pointerInput(onClick) {
        detectTapGestures(onTap = { onClick() })
    }
