package com.pocketshrink.app.feature.folder

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.pocketshrink.app.domain.model.Photo
import com.pocketshrink.app.feature.archive.ZipArchiveBar
import com.pocketshrink.app.feature.archive.ZipArchiveBottomSheet
import com.pocketshrink.app.ui.theme.ActionButtonShape
import com.pocketshrink.app.ui.theme.CleanMint
import com.pocketshrink.app.ui.theme.OceanBlue
import com.pocketshrink.app.ui.theme.VividCoral

/**
 * 📁 폴더 상세 열람 화면 (Folder Detail Screen)
 * 선택한 폴더 내의 사진 목록과 ZIP 압축 아카이브를 열람하고,
 * 사진 선택 시 하단 플로팅 듀얼 액션 바([🗑️ 삭제] / [📦 압축])를 통해 원하는 작업을 수행할 수 있습니다.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun FolderDetailScreen(
    uiState: FolderDetailUiState,
    archiveProgressState: com.pocketshrink.app.core.archive.ArchiveProgressState = com.pocketshrink.app.core.archive.ArchiveProgressState(),
    onEvent: (FolderDetailUiEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var viewingPhotoIndex by remember { mutableStateOf<Int?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = uiState.folderName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "사진 ${uiState.photos.size}장" +
                                    if (uiState.archives.isNotEmpty()) " · 아카이브 ${uiState.archives.size}개" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { onEvent(FolderDetailUiEvent.NavigateBack) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "뒤로가기"
                        )
                    }
                },
                actions = {
                    if (uiState.isSelectionMode) {
                        TextButton(onClick = { onEvent(FolderDetailUiEvent.ClearSelection) }) {
                            Text("취소")
                        }
                        if (uiState.selectedPhotoIds.size == uiState.photos.size && uiState.photos.isNotEmpty()) {
                            TextButton(onClick = { onEvent(FolderDetailUiEvent.ClearSelection) }) {
                                Text("선택 해제")
                            }
                        } else if (uiState.photos.isNotEmpty()) {
                            TextButton(onClick = { onEvent(FolderDetailUiEvent.SelectAllPhotos) }) {
                                Text("전체 선택")
                            }
                        }
                    } else if (uiState.photos.isNotEmpty()) {
                        TextButton(onClick = { onEvent(FolderDetailUiEvent.ToggleSelectionMode) }) {
                            Text("선택")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
        modifier = modifier
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (uiState.isLoading && uiState.photos.isEmpty() && uiState.archives.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = OceanBlue)
                }
            } else {
                val context = LocalContext.current
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 105.dp),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 12.dp,
                        bottom = if (uiState.selectedPhotoIds.isNotEmpty()) 88.dp else 16.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // 1. 해당 폴더 내 ZIP 아카이브 바 목록 (존재할 경우)
                    if (uiState.archives.isNotEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Text(
                                text = "보관된 압축 아카이브 (${uiState.archives.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                        }

                        items(
                            uiState.archives,
                            key = { "archive_${it.archiveId}" },
                            span = { GridItemSpan(maxLineSpan) }
                        ) { archive ->
                            ZipArchiveBar(
                                archive = archive,
                                onClick = { onEvent(FolderDetailUiEvent.ClickArchive(archive.archiveId)) },
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }

                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Spacer(modifier = Modifier.height(10.dp))
                        }
                    }

                    // 2. 사진 목록 헤더
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "사진 목록 (${uiState.photos.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            if (uiState.selectedPhotoIds.isNotEmpty()) {
                                Text(
                                    text = "${uiState.selectedPhotoIds.size}장 선택됨",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CleanMint,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // 3. 사진 그리드 렌더링
                    if (uiState.photos.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "폴더에 사진이 없습니다.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        itemsIndexed(
                            items = uiState.photos,
                            key = { _, photo -> photo.id }
                        ) { index, photo ->
                            val isSelected = photo.id in uiState.selectedPhotoIds
                            val thumbnailRequest = remember(photo.uri) {
                                ImageRequest.Builder(context)
                                    .data(photo.uri)
                                    .size(280, 280) // 썸네일 디코딩 크기 제약으로 OOM 및 GC 정체 해소
                                    .precision(Precision.INEXACT)
                                    .allowHardware(true)
                                    .crossfade(100)
                                    .build()
                            }

                            Box(
                                modifier = Modifier
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .combinedClickable(
                                        onClick = {
                                            if (uiState.isSelectionMode) {
                                                onEvent(FolderDetailUiEvent.TogglePhotoSelection(photo.id))
                                            } else {
                                                viewingPhotoIndex = index
                                            }
                                        },
                                        onLongClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            if (!uiState.isSelectionMode) {
                                                onEvent(FolderDetailUiEvent.TogglePhotoSelection(photo.id))
                                            }
                                        }
                                    )
                            ) {
                                AsyncImage(
                                    model = thumbnailRequest,
                                    contentDescription = photo.fileName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )

                                // 다중 선택 체크 인디케이터
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp)
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "선택됨",
                                            tint = CleanMint,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    } else if (uiState.isSelectionMode) {
                                        Icon(
                                            imageVector = Icons.Outlined.Circle,
                                            contentDescription = "선택 안 됨",
                                            tint = Color.White.copy(alpha = 0.7f),
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. 플로팅 듀얼 액션 바 (선택된 사진이 있을 때 하단 노출)
            AnimatedVisibility(
                visible = uiState.selectedPhotoIds.isNotEmpty(),
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(16.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shadowElevation = 8.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // 1. 선택 삭제 버튼
                        Button(
                            onClick = { showDeleteConfirmDialog = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VividCoral.copy(alpha = 0.15f),
                                contentColor = VividCoral
                            ),
                            shape = ActionButtonShape,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${uiState.selectedPhotoIds.size}장 삭제",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }

                        // 2. 압축 버튼
                        Button(
                            onClick = { onEvent(FolderDetailUiEvent.OpenZipSheet) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CleanMint,
                                contentColor = Color.Black
                            ),
                            shape = ActionButtonShape,
                            modifier = Modifier
                                .weight(1.2f)
                                .height(48.dp)
                        ) {
                            Text(
                                text = "📦 ${uiState.selectedPhotoIds.size}장 압축",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }

            // 🌟 하단 미니 플로팅 캡슐 바 (백그라운드 압축 진행 상태)
            com.pocketshrink.app.feature.archive.ArchiveFloatingMiniBar(
                state = archiveProgressState,
                onExpand = { onEvent(FolderDetailUiEvent.ExpandArchiveProgress) },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }

        // 5. 사진 삭제 확인 다이얼로그
        if (showDeleteConfirmDialog) {
            AlertDialog(
                onDismissRequest = { showDeleteConfirmDialog = false },
                title = {
                    Text(
                        text = "사진 삭제",
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Text("선택한 ${uiState.selectedPhotoIds.size}장의 사진을 안전 휴지통으로 이동하시겠습니까?")
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showDeleteConfirmDialog = false
                            onEvent(FolderDetailUiEvent.DeleteSelectedPhotos)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = VividCoral,
                            contentColor = Color.White
                        )
                    ) {
                        Text("삭제")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteConfirmDialog = false }) {
                        Text("취소")
                    }
                }
            )
        }

        // 6. 인폴더 ZIP 압축 바텀시트
        if (uiState.isZipSheetOpen && uiState.selectedPhotos.isNotEmpty()) {
            val firstPhoto = uiState.selectedPhotos.firstOrNull()
            val rawParent = firstPhoto?.filePath?.let { java.io.File(it).parent }
            val targetFolderPath = when {
                rawParent != null && rawParent != "/storage/emulated/0" && rawParent != "/sdcard" && rawParent.isNotBlank() -> rawParent
                else -> "/storage/emulated/0/Pictures/${uiState.folderName.ifBlank { "Pictures" }}"
            }
            ZipArchiveBottomSheet(
                selectedPhotos = uiState.selectedPhotos,
                targetFolderName = uiState.folderName,
                targetFolderPath = targetFolderPath,
                existingArchives = uiState.archives,
                onConfirmArchive = { preset, archiveName, deleteOriginal, mergeArchiveId ->
                    onEvent(FolderDetailUiEvent.ConfirmArchive(preset, archiveName, deleteOriginal, mergeArchiveId))
                },
                onDismiss = { onEvent(FolderDetailUiEvent.DismissZipSheet) }
            )
        }

        // 7. 기본 사진 뷰어 다이얼로그 (전체화면 캐러셀)
        if (viewingPhotoIndex != null && uiState.photos.isNotEmpty()) {
            val initialIdx = viewingPhotoIndex!!.coerceIn(0, uiState.photos.size - 1)
            com.pocketshrink.app.feature.common.FullScreenPhotoViewerDialog(
                photos = uiState.photos,
                initialIndex = initialIdx,
                availableFolders = uiState.folders,
                onMovePhoto = { photo, targetFolder ->
                    onEvent(FolderDetailUiEvent.MovePhoto(photo, targetFolder))
                },
                onDeletePhoto = { photo ->
                    onEvent(FolderDetailUiEvent.DeletePhoto(photo))
                },
                onCopyPhoto = { photo ->
                    onEvent(FolderDetailUiEvent.CopyPhoto(photo))
                },
                onDismissRequest = { viewingPhotoIndex = null }
            )
        }

        // 🌟 실시간 ZIP 압축 진행 다이얼로그 (백그라운드 전환 지원)
        com.pocketshrink.app.feature.archive.ArchiveProgressDialog(
            state = archiveProgressState,
            onMinimize = { onEvent(FolderDetailUiEvent.MinimizeArchiveProgress) }
        )

        // 🌟 폴더 전수 압축 시 팟샤 보관함 이동 & 빈 폴더 삭제 확인 다이얼로그
        if (uiState.isCleanupDialogOpen && uiState.pendingCleanupArchiveId != null) {
            FolderCleanupConfirmDialog(
                folderName = uiState.folderName,
                onConfirmMoveAndCleanup = {
                    onEvent(FolderDetailUiEvent.ConfirmFolderCleanup(uiState.pendingCleanupArchiveId))
                },
                onDismiss = {
                    onEvent(FolderDetailUiEvent.DismissFolderCleanup)
                }
            )
        }
    }
}
