package com.pocketshrink.app.feature.archive

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.window.Dialog
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.pocketshrink.app.core.common.base.UiEvent
import com.pocketshrink.app.core.common.base.UiSideEffect
import com.pocketshrink.app.core.common.base.UiState
import com.pocketshrink.app.domain.model.Archive
import com.pocketshrink.app.domain.model.ArchiveItem
import com.pocketshrink.app.ui.theme.ActionButtonShape
import com.pocketshrink.app.ui.theme.CleanMint
import com.pocketshrink.app.ui.theme.DeepAmethyst
import com.pocketshrink.app.ui.theme.PocketShrinkTheme
import kotlinx.coroutines.launch

// ==========================================
// MVI Contract Definitions
// ==========================================

data class ZipViewerUiState(
    val archive: Archive? = null,
    val items: List<ArchiveItem> = emptyList(),
    val selectedItemIds: Set<String> = emptySet(),
    val selectedCategoryFilter: String = "전체",
    val previewItem: ArchiveItem? = null,
    val isLoading: Boolean = false,
    val isSelectionMode: Boolean = false
) : UiState {
    val totalOriginalSize: Long
        get() = archive?.originalTotalSizeBytes ?: 0L

    val compressedSize: Long
        get() = archive?.compressedSizeBytes ?: 0L

    val ratioPercentage: String
        get() = archive?.formattedRatioPercentage ?: "0%"
}

sealed interface ZipViewerUiEvent : UiEvent {
    data class ToggleItemSelection(val itemId: String) : ZipViewerUiEvent
    data class ClickItem(val item: ArchiveItem) : ZipViewerUiEvent
    data object DismissPreview : ZipViewerUiEvent
    data object SelectAll : ZipViewerUiEvent
    data object ClearSelection : ZipViewerUiEvent
    data class SetCategoryFilter(val category: String) : ZipViewerUiEvent
    data object RestoreSelectedPhotos : ZipViewerUiEvent
    data object RestoreAllPhotos : ZipViewerUiEvent
    data class CopyEntryToClipboard(val entryName: String) : ZipViewerUiEvent
    data object ShareArchive : ZipViewerUiEvent
    data object NavigateBack : ZipViewerUiEvent
}

sealed interface ZipViewerUiSideEffect : UiSideEffect {
    data object NavigateBack : ZipViewerUiSideEffect
    data class ShowToast(val message: String) : ZipViewerUiSideEffect
    data class ShareFile(val path: String) : ZipViewerUiSideEffect
}

// ==========================================
// Screen Composable
// ==========================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ZipViewerScreen(
    uiState: ZipViewerUiState,
    onEvent: (ZipViewerUiEvent) -> Unit,
    onLoadThumbnail: suspend (entryName: String, reqWidth: Int, reqHeight: Int) -> android.graphics.Bitmap? = { _, _, _ -> null },
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var isSelectionMode by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "📦 ${uiState.archive?.fileName ?: "아카이브 뷰어"}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${uiState.items.size}장의 사진  ·  ${formatBytes(uiState.compressedSize)} (압축률 ${uiState.ratioPercentage})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { onEvent(ZipViewerUiEvent.NavigateBack) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "뒤로가기"
                        )
                    }
                },
                actions = {
                    if (isSelectionMode || uiState.selectedItemIds.isNotEmpty()) {
                        IconButton(onClick = {
                            onEvent(ZipViewerUiEvent.ClearSelection)
                            isSelectionMode = false
                        }) {
                            Text(
                                text = "취소",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else if (uiState.items.isNotEmpty()) {
                        IconButton(onClick = { isSelectionMode = true }) {
                            Text(
                                text = "선택",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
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
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // 1. 무압축 스트리밍 썸네일 그리드 (적응형 레이아웃: 폰 3열 ~ 태블릿/폴더블 자동 확장)
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 105.dp),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 100.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(uiState.items, key = { it.archiveItemId }) { item ->
                        val isSelected = uiState.selectedItemIds.contains(item.archiveItemId)
                        ZipThumbnailItem(
                            item = item,
                            isSelected = isSelected,
                            onLoadThumbnail = onLoadThumbnail,
                            onClick = {
                                if (isSelectionMode || uiState.selectedItemIds.isNotEmpty()) {
                                    onEvent(ZipViewerUiEvent.ToggleItemSelection(item.archiveItemId))
                                } else {
                                    onEvent(ZipViewerUiEvent.ClickItem(item))
                                }
                            },
                            onToggleSelection = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                isSelectionMode = true
                                onEvent(ZipViewerUiEvent.ToggleItemSelection(item.archiveItemId))
                            }
                        )
                    }
                }
            }

            // 3. 🌟 플로팅 하단 복원 바 (선택된 사진이 있을 때만 슬라이드 업)
            AnimatedVisibility(
                visible = uiState.selectedItemIds.isNotEmpty(),
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(16.dp)
            ) {
                if (uiState.selectedItemIds.size == 1) {
                    val singleSelectedId = uiState.selectedItemIds.first()
                    val singleItem = uiState.items.find { it.archiveItemId == singleSelectedId }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                if (singleItem != null) {
                                    onEvent(ZipViewerUiEvent.CopyEntryToClipboard(singleItem.entryName))
                                }
                            },
                            shape = ActionButtonShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DeepAmethyst,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "📋 복사",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Button(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onEvent(ZipViewerUiEvent.RestoreSelectedPhotos)
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar("1장의 원본이 앨범으로 성공적으로 복원되었습니다!")
                                }
                            },
                            shape = ActionButtonShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CleanMint,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1.8f)
                                .height(52.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Unarchive,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "📂 복원 (Unzip)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else {
                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onEvent(ZipViewerUiEvent.RestoreSelectedPhotos)
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar("${uiState.selectedItemIds.size}장의 원본이 앨범으로 성공적으로 복원되었습니다!")
                            }
                        },
                        shape = ActionButtonShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CleanMint,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Unarchive,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "📂 선택한 ${uiState.selectedItemIds.size}장 원본 폴더로 복원 (Unzip)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // 4. 선택이 없을 때 노출되는 기본 하단 액션 바
            if (uiState.selectedItemIds.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onEvent(ZipViewerUiEvent.RestoreAllPhotos)
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar("전체 사진 압축 해제가 시작되었습니다.")
                                }
                            },
                            shape = ActionButtonShape,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Unarchive,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "전체 압축 풀기",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        Button(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onEvent(ZipViewerUiEvent.ShareArchive)
                            },
                            shape = ActionButtonShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DeepAmethyst,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "아카이브 공유",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }

        // 5. 기본 갤러리 스타일 풀스크린 사진 뷰어 다이얼로그
        if (uiState.previewItem != null) {
            val previewItem = uiState.previewItem
            val previewBitmap by produceState<android.graphics.Bitmap?>(initialValue = null, key1 = previewItem.entryName) {
                value = onLoadThumbnail(previewItem.entryName, 1080, 1920)
            }

            com.pocketshrink.app.feature.common.FullScreenPhotoViewerDialog(
                title = previewItem.entryName,
                subtitle = "${formatBytes(previewItem.uncompressedSizeBytes)}  ·  ${previewItem.width}x${previewItem.height}",
                imageBitmap = previewBitmap,
                isLoading = previewBitmap == null,
                restoreButtonText = "📂 이 사진 원본 복원하기 (Unzip)",
                onRestoreClick = {
                    onEvent(ZipViewerUiEvent.DismissPreview)
                    onEvent(ZipViewerUiEvent.ToggleItemSelection(previewItem.archiveItemId))
                    onEvent(ZipViewerUiEvent.RestoreSelectedPhotos)
                },
                onCopyClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onEvent(ZipViewerUiEvent.CopyEntryToClipboard(previewItem.entryName))
                },
                onDismissRequest = { onEvent(ZipViewerUiEvent.DismissPreview) }
            )
        }
    }
}

/**
 * ZIP 아카이브 내부 개별 사진 썸네일 그리드 아이템
 */
@Composable
private fun ZipThumbnailItem(
    item: ArchiveItem,
    isSelected: Boolean,
    onLoadThumbnail: suspend (entryName: String, reqWidth: Int, reqHeight: Int) -> android.graphics.Bitmap?,
    onClick: () -> Unit,
    onToggleSelection: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bitmap by produceState<android.graphics.Bitmap?>(initialValue = null, key1 = item.entryName) {
        value = onLoadThumbnail(item.entryName, 250, 250)
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(
                width = if (isSelected) 2.5.dp else 0.5.dp,
                color = if (isSelected) CleanMint else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onClick)
    ) {
        // 실제 비트맵 또는 플레이스홀더 렌더링
        if (bitmap != null) {
            Image(
                bitmap = bitmap!!.asImageBitmap(),
                contentDescription = item.entryName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Image,
                    contentDescription = item.entryName,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                    modifier = Modifier.size(32.dp)
                )
            }
        }

        // 선택 상태 오버레이 및 체크 아이콘
        if (isSelected) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CleanMint.copy(alpha = 0.25f))
            )
        }

        // 우측 상단 체크 뱃지 (클릭 시 선택 토글)
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(6.dp)
                .size(24.dp)
                .background(
                    if (isSelected) CleanMint else Color(0x66000000),
                    CircleShape
                )
                .clickable(onClick = onToggleSelection),
            contentAlignment = Alignment.Center
        ) {
            if (isSelected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "선택됨",
                    tint = Color.White,
                    modifier = Modifier.size(15.dp)
                )
            }
        }

        // 좌측 하단 무압축 원본 크기 뱃지
        Surface(
            shape = RoundedCornerShape(topEnd = 6.dp),
            color = Color(0x99000000),
            modifier = Modifier.align(Alignment.BottomStart)
        ) {
            Text(
                text = formatBytes(item.uncompressedSizeBytes),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
            )
        }
    }
}

private fun formatBytes(bytes: Long): String {
    return when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> String.format("%.1f KB", bytes / 1024.0)
        bytes < 1024 * 1024 * 1024 -> String.format("%.1f MB", bytes / (1024.0 * 1024.0))
        else -> String.format("%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0))
    }
}

@Preview(showBackground = true)
@Composable
private fun ZipViewerScreenPreview() {
    PocketShrinkTheme {
        ZipViewerScreen(
            uiState = ZipViewerUiState(
                archive = Archive(
                    archiveId = "arc_001",
                    fileName = "Jeju_Travel_2026.zip",
                    absolutePath = "/path/to/archive.zip",
                    bucketId = "jeju_2026",
                    bucketName = "제주도 여행",
                    originalTotalSizeBytes = 1_450_000_000L,
                    compressedSizeBytes = 420_000_000L,
                    compressionRatio = 0.71f,
                    itemCount = 142,
                    crc32Checksum = 0L
                ),
                items = listOf(
                    ArchiveItem("1", "arc_001", "IMG_001.jpg", 1L, 2_800_000L, 800_000L, 0L, "image/jpeg", 1920, 1080, 0L),
                    ArchiveItem("2", "arc_001", "IMG_002.jpg", 2L, 3_100_000L, 900_000L, 0L, "image/jpeg", 1920, 1080, 0L),
                    ArchiveItem("3", "arc_001", "IMG_003.jpg", 3L, 4_200_000L, 1_200_000L, 0L, "image/jpeg", 1920, 1080, 0L)
                ),
                selectedItemIds = setOf("2")
            ),
            onEvent = {}
        )
    }
}
