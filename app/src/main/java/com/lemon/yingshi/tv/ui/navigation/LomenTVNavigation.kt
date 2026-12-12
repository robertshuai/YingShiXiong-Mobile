package com.lemon.yingshi.tv.ui.navigation

import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.lemon.yingshi.tv.domain.service.WatchHistoryItem
import com.lemon.yingshi.tv.ui.components.BottomNavTab
import com.lemon.yingshi.tv.ui.components.MobileBottomNavBar
import com.lemon.yingshi.tv.ui.player.PlayerActivity
import com.lemon.yingshi.tv.ui.screens.detail.DetailScreen
import com.lemon.yingshi.tv.ui.screens.favorites.FavoritesScreen
import com.lemon.yingshi.tv.ui.screens.filter.FilterScreen
import com.lemon.yingshi.tv.ui.screens.home.HomeScreen
import com.lemon.yingshi.tv.ui.screens.home.HomeViewModel
import com.lemon.yingshi.tv.ui.screens.offline.OfflineDownloadsScreen
import com.lemon.yingshi.tv.ui.screens.recentwatching.RecentWatchingScreen
import com.lemon.yingshi.tv.ui.screens.recommended.RecommendedScreen
import com.lemon.yingshi.tv.ui.screens.search.SearchScreen
import com.lemon.yingshi.tv.ui.screens.settings.SettingsScreen
import kotlinx.coroutines.launch

sealed class Screen(val route: String) {
    data object Home : Screen("home")
    data object Search : Screen("search")
    data object Settings : Screen("settings")
    data object OfflineDownloads : Screen("offline_downloads")
    data object Favorites : Screen("favorites")
    data object Detail : Screen("detail/{mediaId}") {
        fun createRoute(mediaId: String) = "detail/$mediaId"
    }
    data object Player : Screen("player/{mediaId}/{episodeId}") {
        fun createRoute(mediaId: String, episodeId: String? = null) =
            "player/$mediaId/${episodeId ?: "null"}"
    }
    data object RecentWatching : Screen("recent_watching")
    data object Recommended : Screen("recommended")
    data object Filter : Screen("filter")
}

private fun isTopLevelRoute(route: String?): Boolean {
    if (route == null) return false
    return BottomNavTab.entries.any { route.startsWith(it.routePrefix) }
}

@Composable
fun LomenTVNavigation(
    navController: NavHostController = rememberNavController()
) {
    val context = LocalContext.current
    val navScope = rememberCoroutineScope()
    var isLaunchingPlayer by remember { mutableStateOf(false) }
    /** 追剧页内部子标签：0 = 观看历史，1 = 我的收藏 */
    var historyInitialTab by remember { mutableIntStateOf(0) }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showBottomBar = isTopLevelRoute(currentRoute)

    /**
     * 统一一级底部 Tab 跳转：
     * - 切换到「首页」：直接 popBackStack 回到常驻根栈 Home，永不死锁、完整保留首页滚动位置
     * - 切换到其它四个一级页：保持栈结构恒为 [Home, TargetTab]，避免 saveState/restoreState 自锁导致菜单失效
     */
    fun switchBottomTab(tab: BottomNavTab, subTabForHistory: Int = 0) {
        if (tab == BottomNavTab.HISTORY) {
            historyInitialTab = subTabForHistory
        }
        if (tab == BottomNavTab.HOME) {
            if (currentRoute == Screen.Home.route) return
            val popped = navController.popBackStack(Screen.Home.route, inclusive = false)
            if (!popped) {
                navController.navigate(Screen.Home.route) {
                    popUpTo(0) { inclusive = true }
                    launchSingleTop = true
                }
            }
            return
        }

        val targetRoute = when (tab) {
            BottomNavTab.HOME -> Screen.Home.route
            BottomNavTab.FILTER -> Screen.Filter.route
            BottomNavTab.HISTORY -> Screen.RecentWatching.route
            BottomNavTab.OFFLINE_DOWNLOADS -> Screen.OfflineDownloads.route
            BottomNavTab.SETTINGS -> Screen.Settings.route
        }
        if (currentRoute == targetRoute) return

        navController.navigate(targetRoute) {
            popUpTo(Screen.Home.route) {
                inclusive = false
            }
            launchSingleTop = true
        }
    }

    fun launchHistoryPlayback(
        homeViewModel: HomeViewModel,
        historyItem: WatchHistoryItem,
        onFallbackToDetail: (String) -> Unit
    ) {
        if (isLaunchingPlayer) return
        isLaunchingPlayer = true
        navScope.launch {
            try {
                val playbackInfo = homeViewModel.getPlaybackInfo(
                    historyItem.mediaId,
                    historyItem.episodeId
                )
                if (playbackInfo != null && !playbackInfo.videoPath.isNullOrBlank()) {
                    val intent = Intent(context, PlayerActivity::class.java).apply {
                        putExtra(PlayerActivity.EXTRA_VIDEO_URL, playbackInfo.videoPath)
                        putExtra(PlayerActivity.EXTRA_TITLE, playbackInfo.title)
                        putExtra(PlayerActivity.EXTRA_EPISODE_TITLE, playbackInfo.episodeTitle)
                        putExtra(PlayerActivity.EXTRA_MEDIA_ID, playbackInfo.mediaId)
                        putExtra(PlayerActivity.EXTRA_EPISODE_ID, playbackInfo.episodeId)
                        putExtra(PlayerActivity.EXTRA_START_POSITION, playbackInfo.startPosition)
                    }
                    context.startActivity(intent)
                } else if (historyItem.mediaId.isNotBlank()) {
                    onFallbackToDetail(historyItem.mediaId)
                } else {
                    Toast.makeText(context, "未找到该播放记录的视频源", Toast.LENGTH_SHORT).show()
                }
            } finally {
                isLaunchingPlayer = false
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            NavHost(
                navController = navController,
                startDestination = Screen.Home.route,
                enterTransition = {
                    val fromTop = isTopLevelRoute(initialState.destination.route)
                    val toTop = isTopLevelRoute(targetState.destination.route)
                    if (fromTop && toTop) {
                        fadeIn(animationSpec = tween(150))
                    } else {
                        slideIntoContainer(
                            towards = AnimatedContentTransitionScope.SlideDirection.Start,
                            animationSpec = tween(250, easing = FastOutSlowInEasing),
                            initialOffset = { it / 4 }
                        ) + fadeIn(animationSpec = tween(200))
                    }
                },
                exitTransition = {
                    val fromTop = isTopLevelRoute(initialState.destination.route)
                    val toTop = isTopLevelRoute(targetState.destination.route)
                    if (fromTop && toTop) {
                        fadeOut(animationSpec = tween(130))
                    } else {
                        slideOutOfContainer(
                            towards = AnimatedContentTransitionScope.SlideDirection.Start,
                            animationSpec = tween(250, easing = FastOutSlowInEasing),
                            targetOffset = { it / 10 }
                        ) + fadeOut(animationSpec = tween(170))
                    }
                },
                popEnterTransition = {
                    val fromTop = isTopLevelRoute(initialState.destination.route)
                    val toTop = isTopLevelRoute(targetState.destination.route)
                    if (fromTop && toTop) {
                        fadeIn(animationSpec = tween(150))
                    } else {
                        slideIntoContainer(
                            towards = AnimatedContentTransitionScope.SlideDirection.End,
                            animationSpec = tween(240, easing = FastOutSlowInEasing),
                            initialOffset = { it / 10 }
                        ) + fadeIn(animationSpec = tween(190))
                    }
                },
                popExitTransition = {
                    val fromTop = isTopLevelRoute(initialState.destination.route)
                    val toTop = isTopLevelRoute(targetState.destination.route)
                    if (fromTop && toTop) {
                        fadeOut(animationSpec = tween(130))
                    } else {
                        slideOutOfContainer(
                            towards = AnimatedContentTransitionScope.SlideDirection.End,
                            animationSpec = tween(240, easing = FastOutSlowInEasing),
                            targetOffset = { it / 3 }
                        ) + fadeOut(animationSpec = tween(170))
                    }
                }
            ) {
                composable(Screen.Home.route) {
                    val homeViewModel: HomeViewModel = hiltViewModel()

                    HomeScreen(
                        onNavigateToDetail = { mediaId ->
                            navController.navigate(Screen.Detail.createRoute(mediaId)) {
                                launchSingleTop = true
                            }
                        },
                        onNavigateToSearch = {
                            navController.navigate(Screen.Search.route) {
                                launchSingleTop = true
                            }
                        },
                        onNavigateToSettings = {
                            switchBottomTab(BottomNavTab.SETTINGS)
                        },
                        onNavigateToRecentWatching = {
                            switchBottomTab(BottomNavTab.HISTORY, subTabForHistory = 0)
                        },
                        onNavigateToFavorites = {
                            switchBottomTab(BottomNavTab.HISTORY, subTabForHistory = 1)
                        },
                        onNavigateToOfflineDownloads = {
                            switchBottomTab(BottomNavTab.OFFLINE_DOWNLOADS)
                        },
                        onNavigateToRecommended = {
                            navController.navigate(Screen.Recommended.route) {
                                launchSingleTop = true
                            }
                        },
                        onNavigateToFilter = { _, _ ->
                            switchBottomTab(BottomNavTab.FILTER)
                        },
                        onPlayFromHistory = { historyItem ->
                            launchHistoryPlayback(
                                homeViewModel = homeViewModel,
                                historyItem = historyItem,
                                onFallbackToDetail = { mediaId ->
                                    navController.navigate(Screen.Detail.createRoute(mediaId))
                                }
                            )
                        }
                    )
                }

                composable(Screen.Search.route) {
                    SearchScreen(
                        onNavigateBack = {
                            navController.popBackStack()
                        },
                        onNavigateToDetail = { mediaId ->
                            navController.navigate(Screen.Detail.createRoute(mediaId)) {
                                launchSingleTop = true
                            }
                        }
                    )
                }

                composable(Screen.Settings.route) {
                    SettingsScreen(
                        onNavigateBack = {
                            switchBottomTab(BottomNavTab.HOME)
                        }
                    )
                }

                composable(Screen.OfflineDownloads.route) {
                    OfflineDownloadsScreen()
                }

                composable(Screen.Favorites.route) {
                    FavoritesScreen(
                        onNavigateBack = {
                            navController.popBackStack()
                        },
                        onNavigateToDetail = { mediaId ->
                            navController.navigate(Screen.Detail.createRoute(mediaId)) {
                                launchSingleTop = true
                            }
                        }
                    )
                }

                composable(
                    route = Screen.Detail.route,
                    arguments = listOf(
                        navArgument("mediaId") { type = NavType.StringType }
                    )
                ) { backStackEntry ->
                    val mediaId = backStackEntry.arguments?.getString("mediaId") ?: ""
                    DetailScreen(
                        mediaId = mediaId,
                        onNavigateBack = {
                            navController.popBackStack()
                        },
                        onPlayClick = { videoUrl, title, episodeTitle, playMediaId, episodeId, startPosition ->
                            val intent = Intent(context, PlayerActivity::class.java).apply {
                                putExtra(PlayerActivity.EXTRA_VIDEO_URL, videoUrl)
                                putExtra(PlayerActivity.EXTRA_TITLE, title)
                                putExtra(PlayerActivity.EXTRA_EPISODE_TITLE, episodeTitle)
                                putExtra(PlayerActivity.EXTRA_MEDIA_ID, playMediaId)
                                putExtra(PlayerActivity.EXTRA_EPISODE_ID, episodeId)
                                putExtra(PlayerActivity.EXTRA_START_POSITION, startPosition)
                            }
                            context.startActivity(intent)
                        }
                    )
                }

                composable(Screen.RecentWatching.route) {
                    val homeViewModel: HomeViewModel = hiltViewModel()
                    RecentWatchingScreen(
                        initialTab = historyInitialTab,
                        onNavigateBack = {
                            switchBottomTab(BottomNavTab.HOME)
                        },
                        onNavigateToDetail = { mediaId ->
                            navController.navigate(Screen.Detail.createRoute(mediaId)) {
                                launchSingleTop = true
                            }
                        },
                        onPlayFromHistory = { historyItem ->
                            launchHistoryPlayback(
                                homeViewModel = homeViewModel,
                                historyItem = historyItem,
                                onFallbackToDetail = { mediaId ->
                                    navController.navigate(Screen.Detail.createRoute(mediaId))
                                }
                            )
                        }
                    )
                }

                composable(Screen.Recommended.route) {
                    RecommendedScreen(
                        onNavigateBack = {
                            navController.popBackStack()
                        },
                        onNavigateToDetail = { mediaId ->
                            navController.navigate(Screen.Detail.createRoute(mediaId)) {
                                launchSingleTop = true
                            }
                        }
                    )
                }

                composable(Screen.Filter.route) {
                    FilterScreen(
                        onNavigateBack = {
                            switchBottomTab(BottomNavTab.HOME)
                        },
                        onNavigateToDetail = { mediaId ->
                            navController.navigate(Screen.Detail.createRoute(mediaId)) {
                                launchSingleTop = true
                            }
                        }
                    )
                }
            }
        }

        if (showBottomBar) {
            MobileBottomNavBar(
                currentRoute = currentRoute,
                onSelectTab = { tab ->
                    switchBottomTab(tab, subTabForHistory = 0)
                }
            )
        }
    }
}
