package com.lemon.yingshi.tv.ui.player

import android.os.Bundle
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.util.Log
import android.view.KeyEvent
import android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import com.lemon.yingshi.tv.R
import com.lemon.yingshi.tv.ui.theme.BackgroundDark
import com.lemon.yingshi.tv.ui.theme.LomenTVTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class PlayerActivity : ComponentActivity() {
    private var globalKeyHandler: ((KeyEvent) -> Boolean)? = null

    companion object {
        const val EXTRA_VIDEO_URL = "extra_video_url"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_EPISODE_TITLE = "extra_episode_title"
        const val EXTRA_MEDIA_ID = "extra_media_id"
        const val EXTRA_EPISODE_ID = "extra_episode_id"
        const val EXTRA_HISTORY_VIDEO_URL = "extra_history_video_url"
        const val EXTRA_START_POSITION = "extra_start_position"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        installCrashProbe()

        window.setBackgroundDrawableResource(R.color.background_dark)

        WindowCompat.setDecorFitsSystemWindows(window, false)

        val videoUrl = intent.getStringExtra(EXTRA_VIDEO_URL) ?: ""
        val title = intent.getStringExtra(EXTRA_TITLE)
        val episodeTitle = intent.getStringExtra(EXTRA_EPISODE_TITLE)
        val mediaId = intent.getStringExtra(EXTRA_MEDIA_ID)
        val episodeId = intent.getStringExtra(EXTRA_EPISODE_ID)
        val startPosition = intent.getLongExtra(EXTRA_START_POSITION, 0L)
        Log.i(
            "PlayerCrashProbe",
            "onCreate playback args: mediaId=$mediaId, episodeId=$episodeId, " +
                "startPosition=$startPosition, videoUrl=${videoUrl.take(240)}"
        )

        setContent {
            LomenTVTheme {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(BackgroundDark)
                ) {
                    PlayerScreen(
                        videoUrl = videoUrl,
                        historyVideoUrl = intent.getStringExtra(EXTRA_HISTORY_VIDEO_URL) ?: videoUrl,
                        title = title,
                        episodeTitle = episodeTitle,
                        mediaId = mediaId,
                        episodeId = episodeId,
                        startPosition = startPosition,
                        window = window,
                        onBackPressed = { finish() },
                        onRotate = {
                            requestedOrientation = if (resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE) {
                                ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                            } else {
                                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                            }
                        },
                        onKeepScreenOnChanged = { keepScreenOn ->
                            if (keepScreenOn) window.addFlags(FLAG_KEEP_SCREEN_ON)
                            else window.clearFlags(FLAG_KEEP_SCREEN_ON)
                        },
                        onRegisterGlobalKeyHandler = { handler ->
                            globalKeyHandler = handler
                        }
                    )
                }
            }
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val handler = globalKeyHandler
        if (handler != null && handler(event)) {
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    private fun installCrashProbe() {
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            val safeIntent = intent
            val mediaId = safeIntent?.getStringExtra(EXTRA_MEDIA_ID)
            val episodeId = safeIntent?.getStringExtra(EXTRA_EPISODE_ID)
            val startPosition = safeIntent?.getLongExtra(EXTRA_START_POSITION, 0L)
            val videoUrl = safeIntent?.getStringExtra(EXTRA_VIDEO_URL)?.take(240)
            Log.e(
                "PlayerCrashProbe",
                "Uncaught exception in PlayerActivity thread=${thread.name}, " +
                    "mediaId=$mediaId, episodeId=$episodeId, startPosition=$startPosition, " +
                    "videoUrl=$videoUrl",
                throwable
            )
            previousHandler?.uncaughtException(thread, throwable)
        }
    }
}
