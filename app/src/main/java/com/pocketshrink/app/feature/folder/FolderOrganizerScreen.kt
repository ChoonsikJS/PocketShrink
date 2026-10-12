package com.pocketshrink.app.feature.folder

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import com.pocketshrink.app.domain.model.Photo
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import com.pocketshrink.app.feature.common.FullScreenPhotoViewerDialog
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshContainer
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.pocketshrink.app.core.common.base.UiEvent
import com.pocketshrink.app.core.common.base.UiSideEffect
import com.pocketshrink.app.core.common.base.UiState
import com.pocketshrink.app.domain.model.Archive
import com.pocketshrink.app.domain.model.Folder
import com.pocketshrink.app.domain.model.FolderCategoryTag
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.graphics.Brush
import com.pocketshrink.app.feature.archive.ZipArchiveBar
import com.pocketshrink.app.feature.archive.ZipArchiveCard
import com.pocketshrink.app.ui.theme.ActionButtonShape
import com.pocketshrink.app.ui.theme.BottomSheetShape
import com.pocketshrink.app.ui.theme.CleanMint
import com.pocketshrink.app.ui.theme.CyberAmber
import com.pocketshrink.app.ui.theme.DeepAmethyst
import com.pocketshrink.app.ui.theme.FolderCardShape
import com.pocketshrink.app.ui.theme.OceanBlue
import com.pocketshrink.app.ui.theme.PocketShrinkTheme
import com.pocketshrink.app.ui.theme.VividCoral
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

// ==========================================
// MVI Contract Definitions
// ==========================================

data class FolderOrganizerUiState(
    val folders: List<Folder> = emptyList(),
    val archives: List<Archive> = emptyList(),
    val keptPhotos: List<Photo> = emptyList(),
    val selectedCategory: String = "전체",
    val searchQuery: String = "",
    val isCreateFolderDialogOpen: Boolean = false,
    val hoveredFolderBucketId: String? = null,
    val isDraggingPhotos: Boolean = false,
    val draggedPhotosCount: Int = 0,
    val activeCompressPhotos: List<Photo>? = null,
    val activeCompressFolder: Folder? = null,
    val isLoading: Boolean = false,
    val isCleanupDialogOpen: Boolean = false,
    val pendingCleanupArchiveId: String? = null,
    val pendingCleanupFolder: Folder? = null,
    val isRefreshing: Boolean = false
) : UiState

sealed interface FolderOrganizerUiEvent : UiEvent {
    data object Refresh : FolderOrganizerUiEvent
    data class SelectCategory(val category: String) : FolderOrganizerUiEvent
    data class UpdateSearchQuery(val query: String) : FolderOrganizerUiEvent
    data class ClickFolder(val folder: Folder) : FolderOrganizerUiEvent
    data class ClickArchive(val archive: Archive) : FolderOrganizerUiEvent
    data object OpenCreateFolderDialog : FolderOrganizerUiEvent
    data object DismissCreateFolderDialog : FolderOrganizerUiEvent
    data class CreateFolder(val name: String, val tag: FolderCategoryTag?, val autoCompress: Boolean) : FolderOrganizerUiEvent
    data class PhotoDropToFolder(val targetBucketId: String, val photoCount: Int, val photoIds: List<Long> = emptyList()) : FolderOrganizerUiEvent
    data class DeleteFolder(val bucketId: String, val folderName: String) : FolderOrganizerUiEvent
    data class MoveFolderSubfolder(val sourceBucketId: String, val targetBucketId: String) : FolderOrganizerUiEvent
    data class MergeFolderPhotos(val sourceBucketId: String, val targetBucketId: String) : FolderOrganizerUiEvent
    data class CompressFolder(val folder: Folder) : FolderOrganizerUiEvent
    data object DismissCompressFolder : FolderOrganizerUiEvent
    data class ConfirmArchiveFolder(
        val preset: com.pocketshrink.app.feature.archive.CompressionPreset,
        val archiveName: String,
        val deleteOriginal: Boolean,
        val mergeArchiveId: String? = null
    ) : FolderOrganizerUiEvent
    data class SwipeCleanupFolder(val folder: Folder) : FolderOrganizerUiEvent
    data object OpenArchiveList : FolderOrganizerUiEvent
    data object MinimizeArchiveProgress : FolderOrganizerUiEvent
    data object ExpandArchiveProgress : FolderOrganizerUiEvent
    data class ConfirmFolderCleanup(val archiveId: String, val bucketId: String, val folderName: String) : FolderOrganizerUiEvent
    data object DismissFolderCleanup : FolderOrganizerUiEvent
}

sealed interface FolderOrganizerUiSideEffect : UiSideEffect {
    data class NavigateToFolderDetail(val bucketId: String, val folderName: String = "") : FolderOrganizerUiSideEffect
    data class NavigateToArchiveViewer(val archiveId: String) : FolderOrganizerUiSideEffect
    data class NavigateToFolderSwipe(val bucketId: String, val folderName: String) : FolderOrganizerUiSideEffect
    data object NavigateToArchiveList : FolderOrganizerUiSideEffect
    data class ShowBackupNotification(val message: String) : FolderOrganizerUiSideEffect
    data class ShowToast(val message: String) : FolderOrganizerUiSideEffect
}

// ==========================================
// Screen Composable
// ==========================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FolderOrganizerScreen(
    uiState: FolderOrganizerUiState,
    archiveProgressState: com.pocketshrink.app.core.archive.ArchiveProgressState = com.pocketshrink.app.core.archive.ArchiveProgressState(),
    onEvent: (FolderOrganizerUiEvent) -> Unit,
    onNavigateToSwipe: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var isSearchExpanded by remember { mutableStateOf(false) }
    var isArchiveSheetOpen by remember { mutableStateOf(false) }
    var isKeptViewerOpen by remember { mutableStateOf(false) }
    var contextMenuFolder by remember { mutableStateOf<Folder?>(null) }
    var emptyFolderToDelete by remember { mutableStateOf<Folder?>(null) }

    val query = uiState.searchQuery.trim()
    val filteredFolders = remember(uiState.folders, query) {
        if (query.isEmpty()) uiState.folders
        else uiState.folders.filter { it.bucketName.contains(query, ignoreCase = true) }
    }

    val filteredArchives = remember(uiState.archives, query) {
        if (query.isEmpty()) uiState.archives
        else uiState.archives.filter {
            it.fileName.contains(query, ignoreCase = true) ||
            it.bucketName.contains(query, ignoreCase = true)
        }
    }

    val totalSavedBytes = remember(filteredArchives) {
        filteredArchives.sumOf { (it.originalTotalSizeBytes - it.compressedSizeBytes).coerceAtLeast(0L) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    if (isSearchExpanded) {
                        OutlinedTextField(
                            value = uiState.searchQuery,
                            onValueChange = { onEvent(FolderOrganizerUiEvent.UpdateSearchQuery(it)) },
                            placeholder = { Text("폴더명 검색...", style = MaterialTheme.typography.bodyMedium) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = "검색",
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            trailingIcon = {
                                if (uiState.searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { onEvent(FolderOrganizerUiEvent.UpdateSearchQuery("")) }) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "지우기",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(20.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                focusedBorderColor = Color.Transparent,
                                unfocusedBorderColor = Color.Transparent
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        )
                    } else {
                        Text(
                            text = "Album",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                actions = {
                    IconButton(onClick = {
                        isSearchExpanded = !isSearchExpanded
                        if (!isSearchExpanded) {
                            onEvent(FolderOrganizerUiEvent.UpdateSearchQuery(""))
                        }
                    }) {
                        Icon(
                            imageVector = if (isSearchExpanded) Icons.Default.Close else Icons.Default.Search,
                            contentDescription = if (isSearchExpanded) "검색 닫기" else "폴더 검색",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(onClick = { onEvent(FolderOrganizerUiEvent.OpenCreateFolderDialog) }) {
                        Icon(
                            imageVector = Icons.Default.CreateNewFolder,
                            contentDescription = "새 폴더 만들기",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
        modifier = modifier
    ) { paddingValues ->
        val pullRefreshState = rememberPullToRefreshState()
        if (pullRefreshState.isRefreshing) {
            LaunchedEffect(true) {
                onEvent(FolderOrganizerUiEvent.Refresh)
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
            // 폴더 및 ZIP 아카이브 그리드 (적응형 레이아웃: 폰 3열 ~ 태블릿/폴더블 확장)
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 105.dp),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 80.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (filteredFolders.isEmpty() && filteredArchives.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 56.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (query.isNotEmpty()) "'$query' 검색 결과가 없습니다." else "생성된 폴더가 없습니다.\n우측 상단 버튼을 눌러 새 폴더를 만들어보세요.",
                                style = MaterialTheme.typography.bodyLarge,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    // 🌟 Sprint 3.1 브랜드 아이덴티티: 보관된 사진 N장 모음 캡슐 배너 (FEAT-302)
                    if (uiState.keptPhotos.isNotEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            KeptPhotosBanner(
                                keptCount = uiState.keptPhotos.size,
                                onClick = { isKeptViewerOpen = true }
                            )
                        }
                    }

                    // 스택된 형태의 압축 보관함 축약 배너 (사진 폴더가 최상단에 보이도록 축약 표시)
                    if (filteredArchives.isNotEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            StackedArchiveBanner(
                                archiveCount = filteredArchives.size,
                                totalSavedBytes = totalSavedBytes,
                                onClick = {
                                    onEvent(FolderOrganizerUiEvent.OpenArchiveList)
                                }
                            )
                        }
                    }

                    // 일반 폴더 카드들
                    items(filteredFolders, key = { it.bucketId }) { folder ->
                        val isHovered = uiState.hoveredFolderBucketId == folder.bucketId
                        FolderCard(
                            folder = folder,
                            isHovered = isHovered,
                            onClick = { onEvent(FolderOrganizerUiEvent.ClickFolder(folder)) },
                            onLongClick = { contextMenuFolder = folder }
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

        // 🌟 폴더 길게 누름(Long-Press) 컨텍스트 메뉴 바텀시트 (5가지 옵션)
        if (contextMenuFolder != null) {
            FolderContextMenuBottomSheet(
                folder = contextMenuFolder!!,
                allFolders = uiState.folders,
                onSwipeCleanup = { folder ->
                    contextMenuFolder = null
                    if (folder.photoCount == 0) {
                        emptyFolderToDelete = folder
                    } else {
                        onEvent(FolderOrganizerUiEvent.SwipeCleanupFolder(folder))
                    }
                },
                onDeleteFolder = { folder ->
                    contextMenuFolder = null
                    onEvent(FolderOrganizerUiEvent.DeleteFolder(folder.bucketId, folder.bucketName))
                },
                onCompressFolder = { folder ->
                    contextMenuFolder = null
                    onEvent(FolderOrganizerUiEvent.CompressFolder(folder))
                },
                onMoveFolderSubfolder = { source, target ->
                    contextMenuFolder = null
                    onEvent(FolderOrganizerUiEvent.MoveFolderSubfolder(source.bucketId, target.bucketId))
                },
                onMergeFolderPhotos = { source, target ->
                    contextMenuFolder = null
                    onEvent(FolderOrganizerUiEvent.MergeFolderPhotos(source.bucketId, target.bucketId))
                },
                onDismiss = { contextMenuFolder = null }
            )
        }

        // 🌟 폴더 압축용 ZipArchiveBottomSheet
        if (uiState.activeCompressPhotos != null && uiState.activeCompressFolder != null) {
            val folder = uiState.activeCompressFolder!!
            val photos = uiState.activeCompressPhotos!!
            val rawParent = photos.firstOrNull()?.filePath?.let { java.io.File(it).parent }
            val targetFolderPath = when {
                rawParent != null && rawParent != "/storage/emulated/0" && rawParent != "/sdcard" && rawParent.isNotBlank() -> rawParent
                else -> "/storage/emulated/0/Pictures/${folder.bucketName.ifBlank { "Pictures" }}"
            }
            val folderArchives = uiState.archives.filter { it.bucketId == folder.bucketId }
            com.pocketshrink.app.feature.archive.ZipArchiveBottomSheet(
                selectedPhotos = photos,
                targetFolderName = folder.bucketName,
                targetFolderPath = targetFolderPath,
                existingArchives = folderArchives,
                onConfirmArchive = { preset, archiveName, deleteOriginal, mergeArchiveId ->
                    onEvent(FolderOrganizerUiEvent.ConfirmArchiveFolder(preset, archiveName, deleteOriginal, mergeArchiveId))
                },
                onDismiss = { onEvent(FolderOrganizerUiEvent.DismissCompressFolder) }
            )
        }

        // 🌟 스택된 압축 보관함 진입 시 아카이브 목록 전용 바텀시트
        if (isArchiveSheetOpen && filteredArchives.isNotEmpty()) {
            key(isArchiveSheetOpen) {
                ArchiveListBottomSheet(
                    archives = filteredArchives,
                    totalSavedBytes = totalSavedBytes,
                    onArchiveClick = { archive ->
                        isArchiveSheetOpen = false
                        onEvent(FolderOrganizerUiEvent.ClickArchive(archive))
                    },
                    onDismiss = { isArchiveSheetOpen = false }
                )
            }
        }

        // 새 폴더 생성 다이얼로그
        if (uiState.isCreateFolderDialogOpen) {
            CreateFolderDialog(
                onConfirm = { name, tag, autoCompress ->
                    onEvent(FolderOrganizerUiEvent.CreateFolder(name, tag, autoCompress))
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar("새 앨범 [$name]이 생성되었습니다.")
                    }
                },
                onDismiss = { onEvent(FolderOrganizerUiEvent.DismissCreateFolderDialog) }
            )
        }

        // 빈 폴더 삭제 확인 다이얼로그 (아카이브는 자동 백업)
        if (emptyFolderToDelete != null) {
            val folder = emptyFolderToDelete!!
            AlertDialog(
                onDismissRequest = { emptyFolderToDelete = null },
                title = { Text("정리할 사진 없음", fontWeight = FontWeight.Bold) },
                text = { Text("'${folder.bucketName}' 폴더에 사진이 0장입니다. 이 폴더를 삭제하시겠습니까?\n(폴더 내 아카이브가 있다면 안전하게 백업 보관함으로 이동됩니다.)") },
                confirmButton = {
                    Button(
                        onClick = {
                            val f = emptyFolderToDelete
                            emptyFolderToDelete = null
                            if (f != null) {
                                onEvent(FolderOrganizerUiEvent.DeleteFolder(f.bucketId, f.bucketName))
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = VividCoral)
                    ) {
                        Text("삭제")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { emptyFolderToDelete = null }) {
                        Text("취소")
                    }
                }
            )
        }

        // 🌟 보관된 사진 전체화면 뷰어 다이얼로그 (FEAT-302)
        if (isKeptViewerOpen && uiState.keptPhotos.isNotEmpty()) {
            FullScreenPhotoViewerDialog(
                photos = uiState.keptPhotos,
                initialIndex = 0,
                onDismissRequest = { isKeptViewerOpen = false }
            )
        }

        // 🌟 폴더 전수 압축 시 팟샤 보관함 이동 & 빈 폴더 삭제 확인 다이얼로그
        if (uiState.isCleanupDialogOpen && uiState.pendingCleanupArchiveId != null && uiState.pendingCleanupFolder != null) {
            val folder = uiState.pendingCleanupFolder
            FolderCleanupConfirmDialog(
                folderName = folder.bucketName,
                onConfirmMoveAndCleanup = {
                    onEvent(
                        FolderOrganizerUiEvent.ConfirmFolderCleanup(
                            archiveId = uiState.pendingCleanupArchiveId,
                            bucketId = folder.bucketId,
                            folderName = folder.bucketName
                        )
                    )
                },
                onDismiss = {
                    onEvent(FolderOrganizerUiEvent.DismissFolderCleanup)
                }
            )
        }
    }
}

/**
 * 드래그앤드롭 자석 효과(Magnetic Hover)를 지원하는 폴더 카드
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun FolderCard(
    folder: Folder,
    isHovered: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val scale by animateFloatAsState(
        targetValue = if (isHovered) 1.05f else 1.0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "FolderScale"
    )

    val borderColor = if (isHovered) CleanMint else Color.Transparent

    Card(
        shape = FolderCardShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        border = BorderStroke(if (isHovered) 2.dp else 0.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isHovered) 8.dp else 2.dp),
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(FolderCardShape)
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                }
            )
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            // 커버 썸네일 박스
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center
            ) {
                if (!folder.coverPhotoUri.isNullOrBlank()) {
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
                        contentDescription = folder.bucketName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "빈 폴더",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = folder.bucketName,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(2.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${folder.photoCount}장",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = folder.formattedTotalSize,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * 새 폴더 생성 다이얼로그 (Create Folder Dialog)
 */
@Composable
fun CreateFolderDialog(
    onConfirm: (name: String, tag: FolderCategoryTag?, autoCompress: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var folderName by remember { mutableStateOf("") }
    var autoCompress by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.CreateNewFolder,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "새 폴더 만들기",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "폴더 이름",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = folderName,
                    onValueChange = { folderName = it },
                    placeholder = { Text("예: 2026_여행_사진") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(14.dp))

                // 자동 인폴더 압축 제안 활성화 체크박스
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { autoCompress = !autoCompress }
                        .padding(vertical = 4.dp)
                ) {
                    Checkbox(
                        checked = autoCompress,
                        onCheckedChange = { autoCompress = it }
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        Text(
                            text = "자동 인폴더 압축 제안",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "사진이 100장을 넘으면 용량 절감을 제안합니다.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(folderName, null, autoCompress) },
                enabled = folderName.isNotBlank(),
                shape = ActionButtonShape
            ) {
                Text("폴더 생성")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("취소")
            }
        },
        shape = RoundedCornerShape(18.dp)
    )
}

/**
 * 용량 포맷팅 헬퍼 함수
 */
private fun formatBytes(bytes: Long): String {
    return when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> String.format("%.1f KB", bytes / 1024.0)
        bytes < 1024 * 1024 * 1024 -> String.format("%.2f MB", bytes / (1024.0 * 1024.0))
        else -> String.format("%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0))
    }
}

/**
 * 🌟 Sprint 3.1 브랜드 아이덴티티: 앨범 상단 보관된 사진 모음 캡슐 배너 (FEAT-302)
 */
@Composable
fun KeptPhotosBanner(
    keptCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current

    Surface(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.5.dp, CleanMint.copy(alpha = 0.5f)),
        shadowElevation = 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .background(
                            Brush.linearGradient(
                                listOf(CleanMint, Color(0xFF00BFA5))
                            ),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "보관된 사진",
                        tint = Color.Black,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "보관된 사진",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = CircleShape,
                            color = CleanMint.copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = "${keptCount}장",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = CleanMint,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "스와이프에서 안전하게 남겨둔 사진 모음",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                contentDescription = "보기",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

/**
 * 🌟 스택된 형태의 압축 보관함 축약 배너 (StackedArchiveBanner)
 * 여러 아카이브를 겹쳐진 카드 스택 디자인으로 컴팩트하게 표시합니다.
 */
@Composable
fun StackedArchiveBanner(
    archiveCount: Int,
    totalSavedBytes: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        // 뒤쪽 스택 레이어 2 (가장 작은 배경 카드)
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = DeepAmethyst.copy(alpha = 0.12f),
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .height(72.dp)
                .align(Alignment.TopCenter)
                .padding(top = 0.dp)
        ) {}

        // 뒤쪽 스택 레이어 1 (중간 배경 카드)
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = DeepAmethyst.copy(alpha = 0.22f),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .height(72.dp)
                .align(Alignment.TopCenter)
                .padding(top = 4.dp)
        ) {}

        // 전면 메인 아카이브 카드
        Surface(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.5.dp, DeepAmethyst.copy(alpha = 0.6f)),
            shadowElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(top = 8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .background(
                                Brush.linearGradient(
                                    listOf(DeepAmethyst, Color(0xFF6D28D9))
                                ),
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Archive,
                            contentDescription = "압축 보관함",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "📦 압축 보관함",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = DeepAmethyst.copy(alpha = 0.2f)
                            ) {
                                Text(
                                    text = "${archiveCount}개",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = DeepAmethyst,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        val bannerSubtext = if (totalSavedBytes > 0) {
                            "총 ${formatBytes(totalSavedBytes)} 절감 · 탭하여 아카이브 모아보기"
                        } else {
                            "탭하여 아카이브 모아보기"
                        }
                        Text(
                            text = bannerSubtext,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                    contentDescription = "열기",
                    tint = DeepAmethyst,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

/**
 * 🌟 압축 보관함 전용 바텀시트
 * 스택 배너 클릭 시 진입하여 아카이브 목록만 집중적으로 확인/열람합니다.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArchiveListBottomSheet(
    archives: List<Archive>,
    totalSavedBytes: Long,
    onArchiveClick: (Archive) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = BottomSheetShape,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(DeepAmethyst.copy(alpha = 0.2f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Archive,
                            contentDescription = null,
                            tint = DeepAmethyst,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "📦 압축 보관함 (${archives.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        val sheetSubtext = if (totalSavedBytes > 0) {
                            "총 ${formatBytes(totalSavedBytes)} 용량 절감 중"
                        } else {
                            "보관된 아카이브 목록"
                        }
                        Text(
                            text = sheetSubtext,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                IconButton(onClick = onDismiss) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "닫기")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 32.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(archives, key = { it.archiveId }) { archive ->
                    ZipArchiveBar(
                        archive = archive,
                        onClick = { onArchiveClick(archive) }
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun FolderOrganizerScreenPreview() {
    PocketShrinkTheme {
        FolderOrganizerScreen(
            uiState = FolderOrganizerUiState(
                folders = listOf(
                    Folder("1", "카메라 롤", "DCIM/Camera", 1280, 4_800_000_000L, null),
                    Folder("2", "제주도 여행", "Pictures/Jeju", 142, 1_450_000_000L, null, FolderCategoryTag.TRIP)
                ),
                archives = listOf(
                    Archive("arc_1", "Jeju_2026.zip", "", "2", "제주도 여행", 1_450_000_000L, 420_000_000L, 0.71f, 142, 0L)
                )
            ),
            onEvent = {}
        )
    }
}
