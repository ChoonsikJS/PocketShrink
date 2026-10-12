package com.pocketshrink.app.navigation

import android.widget.Toast
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import com.pocketshrink.app.core.archive.ArchiveProgressManager
import com.pocketshrink.app.feature.archive.ArchiveFloatingMiniBar
import com.pocketshrink.app.feature.archive.ArchiveProgressDialog
import com.pocketshrink.app.feature.archive.ArchiveListScreen
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Screenshot
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Screenshot
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.pocketshrink.app.feature.archive.ZipViewerScreen
import com.pocketshrink.app.feature.archive.ZipViewerUiSideEffect
import com.pocketshrink.app.feature.archive.ZipViewerViewModel
import com.pocketshrink.app.feature.folder.FolderDetailScreen
import com.pocketshrink.app.feature.folder.FolderDetailUiSideEffect
import com.pocketshrink.app.feature.folder.FolderDetailViewModel
import com.pocketshrink.app.feature.folder.FolderOrganizerScreen
import com.pocketshrink.app.feature.folder.FolderOrganizerUiSideEffect
import com.pocketshrink.app.feature.folder.FolderOrganizerViewModel
import com.pocketshrink.app.feature.hub.CleanupHubScreen
import com.pocketshrink.app.feature.hub.CleanupHubUiSideEffect
import com.pocketshrink.app.feature.hub.CleanupHubViewModel
import com.pocketshrink.app.feature.swipe.SwipeCleanupScreen
import com.pocketshrink.app.feature.swipe.SwipeUiSideEffect
import com.pocketshrink.app.feature.swipe.SwipeViewModel

import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Settings
import com.pocketshrink.app.feature.settings.SettingsScreen
import com.pocketshrink.app.feature.settings.SettingsUiSideEffect
import com.pocketshrink.app.feature.settings.SettingsViewModel

sealed class Screen(
    val route: String,
    val title: String,
    val selectedIcon: ImageVector? = null,
    val unselectedIcon: ImageVector? = null
) {
    // 1. 정리하기 (신규 메인 허브: 최근/월별/앨범/기타 4탭)
    data object CleanupHub : Screen(
        route = "cleanup_hub",
        title = "정리하기",
        selectedIcon = Icons.Filled.CleaningServices,
        unselectedIcon = Icons.Outlined.CleaningServices
    )

    // 2. Album (기존 정리함)
    data object FolderOrganizer : Screen(
        route = "folder_organizer",
        title = "Album",
        selectedIcon = Icons.Filled.PhotoLibrary,
        unselectedIcon = Icons.Outlined.PhotoLibrary
    )

    // 3. 스크린샷 정리
    data object SwipeScreenshots : Screen(
        route = "swipe_screenshots",
        title = "스크린샷 정리",
        selectedIcon = Icons.Filled.Screenshot,
        unselectedIcon = Icons.Outlined.Screenshot
    )

    // 4. 설정
    data object Settings : Screen(
        route = "settings",
        title = "설정",
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings
    )

    // 전체 사진 스와이프 정리 (허브에서 최근 사진 정리 클릭 시)
    data object SwipeAll : Screen(
        route = "swipe_all",
        title = "전체 정리",
        selectedIcon = Icons.Filled.Style,
        unselectedIcon = Icons.Outlined.Style
    )

    // 월별 스와이프 정리
    data object MonthSwipeCleanup : Screen(
        route = "month_swipe_cleanup/{yearMonth}?title={title}",
        title = "월별 사진 정리"
    ) {
        fun createRoute(yearMonth: String, title: String) =
            "month_swipe_cleanup/$yearMonth?title=$title"
    }

    // 폴더 상세 열람 화면
    data object FolderDetail : Screen(
        route = "folder_detail/{bucketId}?folderName={folderName}",
        title = "폴더 상세"
    ) {
        fun createRoute(bucketId: String, folderName: String): String {
            val encodedBucketId = runCatching { java.net.URLEncoder.encode(bucketId, "UTF-8") }.getOrDefault(bucketId)
            val encodedFolderName = runCatching { java.net.URLEncoder.encode(folderName, "UTF-8") }.getOrDefault(folderName)
            return "folder_detail/$encodedBucketId?folderName=$encodedFolderName"
        }
    }

    // ZIP 아카이브 내부 뷰어 화면
    data object ZipViewer : Screen(
        route = "zip_viewer/{archiveId}",
        title = "아카이브 뷰어"
    ) {
        fun createRoute(archiveId: String) = "zip_viewer/$archiveId"
    }

    // 특정 폴더 전용 스와이프 정리 화면
    data object FolderSwipeCleanup : Screen(
        route = "folder_swipe_cleanup/{bucketId}?folderName={folderName}",
        title = "폴더 정리"
    ) {
        fun createRoute(bucketId: String, folderName: String): String {
            val encodedBucketId = runCatching { java.net.URLEncoder.encode(bucketId, "UTF-8") }.getOrDefault(bucketId)
            val encodedFolderName = runCatching { java.net.URLEncoder.encode(folderName, "UTF-8") }.getOrDefault(folderName)
            return "folder_swipe_cleanup/$encodedBucketId?folderName=$encodedFolderName"
        }
    }

    // 압축 보관함 전용 목록 화면
    data object ArchiveList : Screen(
        route = "archive_list",
        title = "압축 보관함"
    )
}

// 개편된 하단 탭 메뉴: [정리하기] - [앨범] - [스크린샷 정리] - [설정]
val bottomNavItems = listOf(
    Screen.CleanupHub,
    Screen.FolderOrganizer,
    Screen.SwipeScreenshots,
    Screen.Settings
)

fun NavHostController.safePopBackStack() {
    if (currentBackStackEntry?.lifecycle?.currentState?.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED) == true) {
        popBackStack()
    }
}

/**
 * PocketShrink 메인 Navigation Host
 */
@Composable
fun PocketShrinkNavHost(
    modifier: Modifier = Modifier,
    archiveProgressManager: ArchiveProgressManager? = null,
    navController: NavHostController = rememberNavController(),
    startDestination: String = Screen.CleanupHub.route
) {
    val archiveProgressState by archiveProgressManager?.progressState?.collectAsStateWithLifecycle()
        ?: androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(com.pocketshrink.app.core.archive.ArchiveProgressState()) }

    val context = LocalContext.current
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val shouldShowNav = bottomNavItems.any { it.route == currentRoute }
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val isWideScreen = screenWidthDp >= 600

    Row(modifier = modifier.fillMaxSize()) {
        // 대화면/태블릿 (폭 >= 600dp) 좌측 NavigationRail
        if (shouldShowNav && isWideScreen) {
            NavigationRail(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                header = {
                    Spacer(modifier = Modifier.height(16.dp))
                },
                modifier = Modifier.fillMaxHeight()
            ) {
                bottomNavItems.forEach { screen ->
                    val isSelected = currentRoute == screen.route
                    NavigationRailItem(
                        selected = isSelected,
                        onClick = {
                            if (currentRoute != screen.route) {
                                navController.navigate(screen.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = if (isSelected) screen.selectedIcon!! else screen.unselectedIcon!!,
                                contentDescription = screen.title
                            )
                        },
                        label = { Text(screen.title) },
                        colors = NavigationRailItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    )
                }
            }
        }

        Scaffold(
            bottomBar = {
                // 스마트폰 세로 모드 (폭 < 600dp) 하단 NavigationBar
                if (shouldShowNav && !isWideScreen) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        tonalElevation = 0.dp,
                        modifier = Modifier.height(64.dp)
                    ) {
                        bottomNavItems.forEach { screen ->
                            val isSelected = currentRoute == screen.route
                            NavigationBarItem(
                                selected = isSelected,
                                onClick = {
                                    if (currentRoute != screen.route) {
                                        navController.navigate(screen.route) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (isSelected) screen.selectedIcon!! else screen.unselectedIcon!!,
                                        contentDescription = screen.title
                                    )
                                },
                                label = { Text(screen.title) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                )
                            )
                        }
                    }
                }
            },
            containerColor = MaterialTheme.colorScheme.background,
            modifier = Modifier.weight(1f)
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                NavHost(
                    navController = navController,
                    startDestination = startDestination,
                    modifier = Modifier.fillMaxSize(),
                enterTransition = {
                    fadeIn(animationSpec = tween(220))
                },
                exitTransition = {
                    fadeOut(animationSpec = tween(220))
                }
            ) {
            // 0. 정리하기 (메인 허브: 최근/월별/앨범/기타 4탭)
            composable(Screen.CleanupHub.route) {
                val viewModel: CleanupHubViewModel = hiltViewModel()
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                LaunchedEffect(viewModel) {
                    viewModel.sideEffect.collect { effect ->
                        when (effect) {
                            is CleanupHubUiSideEffect.NavigateToRecentCleanup -> {
                                navController.navigate(Screen.SwipeAll.route)
                            }
                            is CleanupHubUiSideEffect.NavigateToMonthCleanup -> {
                                navController.navigate(
                                    Screen.MonthSwipeCleanup.createRoute(effect.yearMonthKey, effect.title)
                                )
                            }
                            is CleanupHubUiSideEffect.NavigateToFolderCleanup -> {
                                navController.navigate(
                                    Screen.FolderSwipeCleanup.createRoute(effect.bucketId, effect.folderName)
                                )
                            }
                            is CleanupHubUiSideEffect.NavigateToFolderDetail -> {
                                navController.navigate(
                                    Screen.FolderDetail.createRoute(effect.bucketId, effect.folderName)
                                )
                            }
                            is CleanupHubUiSideEffect.ShowToast -> {
                                Toast.makeText(context, effect.message, Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }

                CleanupHubScreen(
                    uiState = uiState,
                    onEvent = viewModel::onEvent
                )
            }

            // 1. 앨범 (기존 정리함 - 폴더 및 아카이브 모음)
            composable(Screen.FolderOrganizer.route) {
                val viewModel: FolderOrganizerViewModel = hiltViewModel()
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                LaunchedEffect(viewModel) {
                    viewModel.sideEffect.collect { effect ->
                        when (effect) {
                            is FolderOrganizerUiSideEffect.NavigateToFolderDetail -> {
                                navController.navigate(
                                    Screen.FolderDetail.createRoute(effect.bucketId, effect.folderName)
                                )
                            }
                            is FolderOrganizerUiSideEffect.NavigateToArchiveViewer -> {
                                navController.navigate(Screen.ZipViewer.createRoute(effect.archiveId))
                            }
                            is FolderOrganizerUiSideEffect.NavigateToFolderSwipe -> {
                                navController.navigate(
                                    Screen.FolderSwipeCleanup.createRoute(effect.bucketId, effect.folderName)
                                )
                            }
                            is FolderOrganizerUiSideEffect.NavigateToArchiveList -> {
                                navController.navigate(Screen.ArchiveList.route)
                            }
                            is FolderOrganizerUiSideEffect.ShowBackupNotification -> {
                                Toast.makeText(context, effect.message, Toast.LENGTH_LONG).show()
                            }
                            is FolderOrganizerUiSideEffect.ShowToast -> {
                                Toast.makeText(context, effect.message, Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }

                val archiveProgressState by viewModel.archiveProgressManager.progressState.collectAsStateWithLifecycle()
                FolderOrganizerScreen(
                    uiState = uiState,
                    archiveProgressState = archiveProgressState,
                    onEvent = viewModel::onEvent,
                    onNavigateToSwipe = {
                        navController.navigate(Screen.SwipeAll.route)
                    }
                )
            }

            // 2. 메인 사진 전체 정리 화면
            composable(Screen.SwipeAll.route) {
                val viewModel: SwipeViewModel = hiltViewModel()
                LaunchedEffect(Unit) {
                    viewModel.setScreenshotMode(false)
                }
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                LaunchedEffect(viewModel) {
                    viewModel.sideEffect.collect { effect ->
                        when (effect) {
                            is SwipeUiSideEffect.NavigateBack -> {
                                navController.safePopBackStack()
                            }
                            is SwipeUiSideEffect.ShowToast -> {
                                Toast.makeText(context, effect.message, Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }

                SwipeCleanupScreen(
                    uiState = uiState,
                    onEvent = viewModel::onEvent
                )
            }

            // 3. 스크린샷 전용 정리 화면
            composable(Screen.SwipeScreenshots.route) {
                val viewModel: SwipeViewModel = hiltViewModel()
                LaunchedEffect(Unit) {
                    viewModel.setScreenshotMode(true)
                }
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                LaunchedEffect(viewModel) {
                    viewModel.sideEffect.collect { effect ->
                        when (effect) {
                            is SwipeUiSideEffect.NavigateBack -> {
                                navController.safePopBackStack()
                            }
                            is SwipeUiSideEffect.ShowToast -> {
                                Toast.makeText(context, effect.message, Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }

                SwipeCleanupScreen(
                    uiState = uiState,
                    onEvent = viewModel::onEvent
                )
            }

            // 4. 폴더 상세 열람 화면
            composable(
                route = Screen.FolderDetail.route,
                arguments = listOf(
                    navArgument("bucketId") { type = NavType.StringType },
                    navArgument("folderName") {
                        type = NavType.StringType
                        defaultValue = "폴더"
                    }
                )
            ) {
                val viewModel: FolderDetailViewModel = hiltViewModel()
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                LaunchedEffect(viewModel) {
                    viewModel.sideEffect.collect { effect ->
                        when (effect) {
                            is FolderDetailUiSideEffect.NavigateBack -> {
                                navController.popBackStack()
                            }
                            is FolderDetailUiSideEffect.NavigateToArchive -> {
                                navController.navigate(Screen.ZipViewer.createRoute(effect.archiveId))
                            }
                            is FolderDetailUiSideEffect.ShowToast -> {
                                Toast.makeText(context, effect.message, Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }

                val archiveProgressState by viewModel.archiveProgressManager.progressState.collectAsStateWithLifecycle()
                FolderDetailScreen(
                    uiState = uiState,
                    archiveProgressState = archiveProgressState,
                    onEvent = viewModel::onEvent
                )
            }

            // 5. ZIP 아카이브 내부 뷰어 화면
            composable(
                route = Screen.ZipViewer.route,
                arguments = listOf(navArgument("archiveId") { type = NavType.StringType })
            ) {
                val viewModel: ZipViewerViewModel = hiltViewModel()
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                LaunchedEffect(viewModel) {
                    viewModel.sideEffect.collect { effect ->
                        when (effect) {
                            is ZipViewerUiSideEffect.NavigateBack -> {
                                navController.popBackStack()
                            }
                            is ZipViewerUiSideEffect.ShowToast -> {
                                Toast.makeText(context, effect.message, Toast.LENGTH_SHORT).show()
                            }
                            is ZipViewerUiSideEffect.ShareFile -> {
                                Toast.makeText(context, "공유: ${effect.path}", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }

                ZipViewerScreen(
                    uiState = uiState,
                    onEvent = viewModel::onEvent,
                    onLoadThumbnail = viewModel::loadEntryThumbnail
                )
            }

            // 6. 특정 폴더 전용 스와이프 정리 화면
            composable(
                route = Screen.FolderSwipeCleanup.route,
                arguments = listOf(
                    navArgument("bucketId") { type = NavType.StringType },
                    navArgument("folderName") {
                        type = NavType.StringType
                        defaultValue = "폴더"
                    }
                )
            ) { backStackEntry ->
                val bucketId = backStackEntry.arguments?.getString("bucketId") ?: ""
                val folderName = backStackEntry.arguments?.getString("folderName") ?: "폴더"
                val viewModel: SwipeViewModel = hiltViewModel()
                LaunchedEffect(bucketId) {
                    viewModel.setFolderCleanupMode(bucketId, folderName)
                }
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                LaunchedEffect(viewModel) {
                    viewModel.sideEffect.collect { effect ->
                        when (effect) {
                            is SwipeUiSideEffect.NavigateBack -> {
                                navController.safePopBackStack()
                            }
                            is SwipeUiSideEffect.ShowToast -> {
                                Toast.makeText(context, effect.message, Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }

                SwipeCleanupScreen(
                    uiState = uiState,
                    onEvent = viewModel::onEvent
                )
            }

            // 7. 월별 사진 스와이프 정리 화면
            composable(
                route = Screen.MonthSwipeCleanup.route,
                arguments = listOf(
                    navArgument("yearMonth") { type = NavType.StringType },
                    navArgument("title") {
                        type = NavType.StringType
                        defaultValue = "월별 사진 정리"
                    }
                )
            ) { backStackEntry ->
                val yearMonth = backStackEntry.arguments?.getString("yearMonth") ?: ""
                val title = backStackEntry.arguments?.getString("title") ?: "월별 사진 정리"
                val viewModel: SwipeViewModel = hiltViewModel()
                LaunchedEffect(yearMonth) {
                    viewModel.setMonthCleanupMode(yearMonth, title)
                }
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                LaunchedEffect(viewModel) {
                    viewModel.sideEffect.collect { effect ->
                        when (effect) {
                            is SwipeUiSideEffect.NavigateBack -> {
                                navController.safePopBackStack()
                            }
                            is SwipeUiSideEffect.ShowToast -> {
                                Toast.makeText(context, effect.message, Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }

                SwipeCleanupScreen(
                    uiState = uiState,
                    onEvent = viewModel::onEvent
                )
            }

            // 8. 압축 보관함 전용 화면 (우측 슬라이드 인/아웃)
            composable(
                route = Screen.ArchiveList.route,
                enterTransition = { slideInHorizontally(initialOffsetX = { it }, animationSpec = tween(300)) },
                exitTransition = { slideOutHorizontally(targetOffsetX = { it }, animationSpec = tween(300)) },
                popEnterTransition = { slideInHorizontally(initialOffsetX = { -it }, animationSpec = tween(300)) },
                popExitTransition = { slideOutHorizontally(targetOffsetX = { it }, animationSpec = tween(300)) }
            ) {
                val viewModel: FolderOrganizerViewModel = hiltViewModel()
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                LaunchedEffect(viewModel) {
                    viewModel.sideEffect.collect { effect ->
                        when (effect) {
                            is FolderOrganizerUiSideEffect.ShowToast -> {
                                Toast.makeText(context, effect.message, Toast.LENGTH_SHORT).show()
                            }
                            is FolderOrganizerUiSideEffect.ShowBackupNotification -> {
                                Toast.makeText(context, effect.message, Toast.LENGTH_LONG).show()
                            }
                            else -> Unit
                        }
                    }
                }

                ArchiveListScreen(
                    archives = uiState.archives,
                    totalSavedBytes = uiState.archives.sumOf { (it.originalTotalSizeBytes - it.compressedSizeBytes).coerceAtLeast(0L) },
                    folders = uiState.folders,
                    onArchiveClick = { archive ->
                        navController.navigate(Screen.ZipViewer.createRoute(archive.archiveId))
                    },
                    onNavigateBack = { navController.popBackStack() },
                    onRestoreArchive = { archive, customName ->
                        viewModel.restoreArchive(archive, customName)
                    }
                )
            }

            // 9. 설정 화면
            composable(Screen.Settings.route) {
                val viewModel: SettingsViewModel = hiltViewModel()
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                LaunchedEffect(viewModel) {
                    viewModel.sideEffect.collect { effect ->
                        when (effect) {
                            is SettingsUiSideEffect.ShowToast -> {
                                Toast.makeText(context, effect.message, Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }

                SettingsScreen(
                    uiState = uiState,
                    onEvent = viewModel::onEvent
                )
            }
        }

        // 🌟 전역 ZIP 압축 하단 플로팅 미니바 (어느 화면에서나 백그라운드 진행률 표시 및 탭 복원)
        if (archiveProgressManager != null) {
            ArchiveFloatingMiniBar(
                state = archiveProgressState,
                onExpand = { archiveProgressManager.setMinimized(false) },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp)
            )
        }
    }

    // 🌟 전역 ZIP 압축 진행 모달 다이얼로그 (화면 중앙 팝업)
    if (archiveProgressManager != null) {
        ArchiveProgressDialog(
            state = archiveProgressState,
            onMinimize = { archiveProgressManager.setMinimized(true) }
        )
    }
}
    }
}
