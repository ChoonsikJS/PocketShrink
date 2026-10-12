package com.pocketshrink.app.feature.hub

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshContainer
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.pocketshrink.app.ui.component.FloatingCapsuleProgressBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.pocketshrink.app.domain.model.Folder
import com.pocketshrink.app.domain.model.Photo
import com.pocketshrink.app.ui.theme.ActionButtonShape
import com.pocketshrink.app.ui.theme.CleanMint
import com.pocketshrink.app.ui.theme.DeepAmethyst
import com.pocketshrink.app.ui.theme.OceanBlue
import com.pocketshrink.app.ui.theme.PocketColors
import com.pocketshrink.app.ui.theme.VividCoral

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CleanupHubScreen(
    uiState: CleanupHubUiState,
    onEvent: (CleanupHubUiEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    var folderToDelete by remember { mutableStateOf<Folder?>(null) }
    var previewPhotoIndex by remember { mutableStateOf<Int?>(null) }

    if (folderToDelete != null) {
        val folder = folderToDelete!!
        AlertDialog(
            onDismissRequest = { folderToDelete = null },
            title = { Text("정리할 사진 없음", fontWeight = FontWeight.Bold) },
            text = { Text("'${folder.name}' 폴더에 사진이 0장입니다. 이 폴더를 삭제하시겠습니까?\n(폴더 내 아카이브가 있다면 안전하게 백업 보관함으로 이동됩니다.)") },
            confirmButton = {
                Button(
                    onClick = {
                        val f = folderToDelete
                        folderToDelete = null
                        if (f != null) {
                            onEvent(CleanupHubUiEvent.DeleteFolder(f.bucketId, f.name))
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("폴더 삭제", color = MaterialTheme.colorScheme.onError)
                }
            },
            dismissButton = {
                TextButton(onClick = { folderToDelete = null }) {
                    Text("취소")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "정리하기",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )

                        // 전체 사진 통계 뱃지
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.padding(end = 4.dp)
                        ) {
                            Text(
                                text = "${uiState.totalActivePhotosCount}장 · ${uiState.formattedTotalSize}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
        modifier = modifier.fillMaxSize()
    ) { paddingValues ->
        val pullRefreshState = rememberPullToRefreshState()
        if (pullRefreshState.isRefreshing) {
            LaunchedEffect(true) {
                onEvent(CleanupHubUiEvent.Refresh)
            }
        }
        LaunchedEffect(uiState.isRefreshing) {
            if (!uiState.isRefreshing) {
                pullRefreshState.endRefresh()
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .nestedScroll(pullRefreshState.nestedScrollConnection)
        ) {
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
            // 상단 4개 서브 탭
            PrimaryTabRow(
                selectedTabIndex = uiState.selectedTab.ordinal,
                containerColor = MaterialTheme.colorScheme.background,
                contentColor = MaterialTheme.colorScheme.primary
            ) {
                CleanupHubTab.entries.forEach { tab ->
                    val isSelected = uiState.selectedTab == tab
                    Tab(
                        selected = isSelected,
                        onClick = { onEvent(CleanupHubUiEvent.SelectTab(tab)) },
                        text = {
                            Text(
                                text = tab.title,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 14.sp
                            )
                        }
                    )
                }
            }

            // Sprint 3.1 브랜드 아이덴티티: 무중단 백그라운드 동기화 시 4dp 플로팅 캡슐 미니 프로그레스바 (FEAT-307)
            AnimatedVisibility(visible = uiState.isLoading || uiState.isRefreshing) {
                FloatingCapsuleProgressBar(
                    progress = 0f,
                    isIndeterminate = true,
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp)
                )
            }

            if (uiState.isLoading && uiState.totalActivePhotosCount == 0 && uiState.systemAlbums.isEmpty() && uiState.customFolders.isEmpty()) {
                InitialSyncProgressView(
                    syncProgress = uiState.syncProgress
                )
            } else {
                when (uiState.selectedTab) {
                    CleanupHubTab.RECENT -> {
                        RecentPhotosTabContent(
                            photos = uiState.recentPhotos,
                            totalCount = uiState.totalActivePhotosCount,
                            onStartCleanup = { onEvent(CleanupHubUiEvent.StartRecentCleanup) },
                            onPhotoClick = { idx -> previewPhotoIndex = idx }
                        )
                    }
                    CleanupHubTab.MONTHLY -> {
                        MonthlyPhotosTabContent(
                            monthlyGroups = uiState.monthlyGroups,
                            onStartMonthlyCleanup = { group ->
                                onEvent(CleanupHubUiEvent.StartMonthlyCleanup(group.yearMonthKey, group.title))
                            }
                        )
                    }
                    CleanupHubTab.ALBUMS -> {
                        FolderGridTabContent(
                            folders = uiState.systemAlbums,
                            emptyMessage = "기본 사진첩 앨범이 없습니다.",
                            onFolderClick = { folder ->
                                onEvent(CleanupHubUiEvent.OpenFolderDetail(folder.bucketId, folder.name))
                            },
                            onStartCleanup = { folder ->
                                if (folder.photoCount == 0) {
                                    folderToDelete = folder
                                } else {
                                    onEvent(CleanupHubUiEvent.StartFolderCleanup(folder.bucketId, folder.name))
                                }
                            }
                        )
                    }
                    CleanupHubTab.OTHER_FOLDERS -> {
                        FolderGridTabContent(
                            folders = uiState.customFolders,
                            emptyMessage = "기타 사진 폴더가 없습니다.",
                            onFolderClick = { folder ->
                                onEvent(CleanupHubUiEvent.OpenFolderDetail(folder.bucketId, folder.name))
                            },
                            onStartCleanup = { folder ->
                                if (folder.photoCount == 0) {
                                    folderToDelete = folder
                                } else {
                                    onEvent(CleanupHubUiEvent.StartFolderCleanup(folder.bucketId, folder.name))
                                }
                            }
                        )
                    }
                }
            }
        }

        PullToRefreshContainer(
                state = pullRefreshState,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }
    }

    if (previewPhotoIndex != null) {
        if (uiState.recentPhotos.isEmpty()) {
            previewPhotoIndex = null
        } else {
            val initialIdx = previewPhotoIndex!!.coerceIn(0, uiState.recentPhotos.size - 1)
            com.pocketshrink.app.feature.common.FullScreenPhotoViewerDialog(
                photos = uiState.recentPhotos,
                initialIndex = initialIdx,
                availableFolders = uiState.allFolders,
                onMovePhoto = { photo, targetFolder ->
                    onEvent(CleanupHubUiEvent.MovePhoto(photo, targetFolder))
                },
                onDeletePhoto = { photo ->
                    onEvent(CleanupHubUiEvent.DeletePhoto(photo))
                },
                onCopyPhoto = { photo ->
                    onEvent(CleanupHubUiEvent.CopyPhoto(photo))
                },
                onDismissRequest = { previewPhotoIndex = null }
            )
        }
    }
}

/**
 * 1. 최근 사진 탭 콘텐츠
 */
@Composable
private fun RecentPhotosTabContent(
    photos: List<Photo>,
    totalCount: Int,
    onStartCleanup: () -> Unit,
    onPhotoClick: (Int) -> Unit = {}
) {
    val context = LocalContext.current

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 105.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Hero Card
        item(span = { GridItemSpan(maxLineSpan) }) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    DeepAmethyst.copy(alpha = 0.15f),
                                    OceanBlue.copy(alpha = 0.10f)
                                )
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(DeepAmethyst, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "최근 사진 빠른 정리",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "스마트 스와이프로 불필요한 사진을 빠르게 솎아내세요",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        Button(
                            onClick = onStartCleanup,
                            shape = ActionButtonShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DeepAmethyst,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CleaningServices,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "⚡ 최근 사진 ${photos.size}장 정리 시작",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                    }
                }
            }
        }

        // 최근 사진 미리보기 그리드
        item(span = { GridItemSpan(maxLineSpan) }) {
            Text(
                text = "최근 사진 미리보기 (${photos.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
            )
        }

        itemsIndexed(
            items = photos,
            key = { _, photo -> photo.id }
        ) { index, photo ->
            val thumbnailRequest = remember(photo.uri) {
                ImageRequest.Builder(context)
                    .data(photo.uri)
                    .size(260, 260)
                    .precision(Precision.INEXACT)
                    .allowHardware(true)
                    .crossfade(false)
                    .build()
            }

            Box(
                modifier = Modifier
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onPhotoClick(index) }
            ) {
                AsyncImage(
                    model = thumbnailRequest,
                    contentDescription = photo.fileName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

/**
 * 2. 월별 사진 탭 콘텐츠
 */
@Composable
private fun MonthlyPhotosTabContent(
    monthlyGroups: List<MonthlyPhotoGroup>,
    onStartMonthlyCleanup: (MonthlyPhotoGroup) -> Unit
) {
    if (monthlyGroups.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "정리할 월별 사진이 없습니다.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(monthlyGroups, key = { it.yearMonthKey }) { group ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = group.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "사진 ${group.photoCount}장  ·  ${group.formattedSize}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            FilledTonalButton(
                                onClick = { onStartMonthlyCleanup(group) },
                                shape = ActionButtonShape,
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = DeepAmethyst.copy(alpha = 0.15f),
                                    contentColor = DeepAmethyst
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Text("정리하기", fontWeight = FontWeight.Bold)
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // 미리보기 썸네일 4장
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val context = LocalContext.current
                            group.previewPhotos.forEach { photo ->
                                val thumbnailRequest = remember(photo.uri) {
                                    ImageRequest.Builder(context)
                                        .data(photo.uri)
                                        .size(200, 200)
                                        .precision(Precision.INEXACT)
                                        .allowHardware(true)
                                        .crossfade(false)
                                        .build()
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                ) {
                                    AsyncImage(
                                        model = thumbnailRequest,
                                        contentDescription = photo.fileName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                            repeat((4 - group.previewPhotos.size).coerceAtLeast(0)) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 3. 앨범 & 기타 폴더 탭 콘텐츠 (카드 그리드)
 */
@Composable
private fun FolderGridTabContent(
    folders: List<Folder>,
    emptyMessage: String,
    onFolderClick: (Folder) -> Unit,
    onStartCleanup: (Folder) -> Unit
) {
    if (folders.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = emptyMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 105.dp),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(folders, key = { it.bucketId }) { folder ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onFolderClick(folder) }
                ) {
                    Column(modifier = Modifier.padding(6.dp)) {
                        // 커버 이미지
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                            contentAlignment = Alignment.Center
                        ) {
                            if (folder.coverPhotoUri != null) {
                                val context = LocalContext.current
                                val coverRequest = remember(folder.coverPhotoUri) {
                                    ImageRequest.Builder(context)
                                        .data(folder.coverPhotoUri)
                                        .size(260, 260)
                                        .precision(Precision.INEXACT)
                                        .allowHardware(true)
                                        .crossfade(false)
                                        .build()
                                }
                                AsyncImage(
                                    model = coverRequest,
                                    contentDescription = folder.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "빈 폴더",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = folder.name,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Text(
                            text = "${folder.photoCount}장",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        FilledTonalButton(
                            onClick = { onStartCleanup(folder) },
                            shape = ActionButtonShape,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = DeepAmethyst.copy(alpha = 0.12f),
                                contentColor = DeepAmethyst
                            ),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(28.dp)
                        ) {
                            Text("정리", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

/**
 * 초기 앱 실행 시 기기 사진 인덱싱 진행률을 친절하고 미려하게 안내하는 프로그레스 뷰
 */
@Composable
private fun InitialSyncProgressView(
    syncProgress: com.pocketshrink.app.domain.model.SyncProgress,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // 상단 아이콘 애니메이션
                Surface(
                    shape = CircleShape,
                    color = OceanBlue.copy(alpha = 0.12f),
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            tint = OceanBlue,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = "사진과 앨범을 준비하고 있어요",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(8.dp))

                val statusText = when (syncProgress) {
                    is com.pocketshrink.app.domain.model.SyncProgress.Scanning -> syncProgress.message
                    is com.pocketshrink.app.domain.model.SyncProgress.Saving -> "안전하게 최적화하는 중 (${syncProgress.current} / ${syncProgress.total}장)"
                    is com.pocketshrink.app.domain.model.SyncProgress.Organizing -> syncProgress.message
                    is com.pocketshrink.app.domain.model.SyncProgress.Completed -> "준비가 완료되었습니다!"
                    else -> "기기 내 갤러리 분석 준비 중..."
                }

                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )

                Spacer(modifier = Modifier.height(22.dp))

                // 게이지 바
                val progressFraction = when (syncProgress) {
                    is com.pocketshrink.app.domain.model.SyncProgress.Saving -> syncProgress.percentage
                    else -> null
                }

                if (progressFraction != null) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        LinearProgressIndicator(
                            progress = { progressFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape),
                            color = OceanBlue,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "${(progressFraction * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = OceanBlue
                        )
                    }
                } else {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape),
                        color = OceanBlue,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = "💡 처음 한 번만 최적화되며, 이후에는 0초 만에 열립니다.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
    }
}
