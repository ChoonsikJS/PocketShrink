package com.pocketshrink.app.feature.swipe

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.pocketshrink.app.domain.model.Photo
import com.pocketshrink.app.feature.common.FullScreenPhotoViewerDialog
import com.pocketshrink.app.feature.folder.QuickFolderAssignSheet
import com.pocketshrink.app.ui.theme.ActionButtonShape
import com.pocketshrink.app.ui.theme.BottomSheetShape
import com.pocketshrink.app.ui.theme.CleanMint
import com.pocketshrink.app.ui.theme.ElectricViolet
import com.pocketshrink.app.ui.theme.OceanBlue
import com.pocketshrink.app.ui.theme.PocketShrinkTheme
import com.pocketshrink.app.ui.theme.VividCoral

// ==========================================
// Composable Screen
// ==========================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeCleanupScreen(
    uiState: SwipeUiState,
    onEvent: (SwipeUiEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var viewerPhoto by remember { mutableStateOf<Photo?>(null) }

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth().padding(end = 8.dp)
                        ) {
                            Text(
                                text = uiState.sessionTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            // 진행 카운터 뱃지 [ 32 / 120 ]
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            ) {
                                Text(
                                    text = "${uiState.processedCount} / ${uiState.totalCount}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = { onEvent(SwipeUiEvent.RefreshPhotos) }) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "새로고침"
                            )
                        }
                    },
                    actions = {
                        if (uiState.trashedPhotos.isNotEmpty()) {
                            // 삭제 대기 사진 검토 버튼
                            IconButton(onClick = { onEvent(SwipeUiEvent.OpenReviewTrashSheet) }) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "삭제 대기 검토",
                                    tint = VividCoral
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )

                // 세션 진행률 인디케이터
                LinearProgressIndicator(
                    progress = { uiState.progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
        modifier = modifier
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // 1. 메인 카드 스택 덱
            SwipeCardDeck(
                photos = uiState.photos,
                onSwipeLeft = { photo -> onEvent(SwipeUiEvent.SwipeLeft(photo)) },
                onSwipeRight = { photo -> onEvent(SwipeUiEvent.SwipeRight(photo)) },
                onSwipeUp = { photo -> onEvent(SwipeUiEvent.SwipeUp(photo)) },
                onPhotoClick = { photo -> viewerPhoto = photo },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 120.dp, top = 16.dp)
            )

            // 2. 1-Tap Undo 플로팅 알약 바
            uiState.lastUndoRecord?.let { undoRecord ->
                UndoPillBar(
                    isVisible = true,
                    actionType = undoRecord.actionType,
                    message = undoRecord.message,
                    undoKey = undoRecord.timestamp,
                    onUndoClick = { onEvent(SwipeUiEvent.UndoLastAction) },
                    onTimeout = { onEvent(SwipeUiEvent.ClearUndo) },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 104.dp)
                )
            }

            // 3. 하단 퀵 액션 버튼 바
            QuickActionBar(
                onUndoClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onEvent(SwipeUiEvent.UndoLastAction)
                },
                onDeleteClick = {
                    uiState.photos.firstOrNull()?.let { photo ->
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onEvent(SwipeUiEvent.SwipeLeft(photo))
                    }
                },
                onFolderClick = {
                    uiState.photos.firstOrNull()?.let { photo ->
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onEvent(SwipeUiEvent.SwipeUp(photo))
                    }
                },
                onKeepClick = {
                    uiState.photos.firstOrNull()?.let { photo ->
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onEvent(SwipeUiEvent.SwipeRight(photo))
                    }
                },
                canUndo = uiState.lastUndoRecord != null,
                hasActiveCard = uiState.photos.isNotEmpty(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 20.dp)
            )
        }

        // 4. 배치 삭제 검토 바텀시트
        if (uiState.isReviewTrashSheetOpen) {
            BatchTrashReviewBottomSheet(
                trashedPhotos = uiState.trashedPhotos,
                totalTrashedSize = uiState.formattedTrashedSize,
                onConfirmDelete = { selectedIds ->
                    onEvent(SwipeUiEvent.ConfirmBatchDelete(selectedIds))
                },
                onDismiss = { onEvent(SwipeUiEvent.DismissReviewTrashSheet) }
            )
        }

        // 5. 상단 스와이프 연동 퀵 폴더 지정 시트
        if (uiState.isFolderAssignSheetOpen && uiState.activePhotoForFolder != null) {
            QuickFolderAssignSheet(
                photo = uiState.activePhotoForFolder,
                folders = uiState.folders,
                onFolderSelect = { bucketId ->
                    onEvent(SwipeUiEvent.AssignToFolder(bucketId, uiState.activePhotoForFolder))
                },
                onCreateFolderAndAssign = { folderName ->
                    onEvent(SwipeUiEvent.CreateNewFolderAndAssign(folderName, uiState.activePhotoForFolder))
                },
                onDismiss = { onEvent(SwipeUiEvent.DismissFolderAssignSheet) }
            )
        }

        // 6. 사진 탭 시 전체화면 핀치 줌 뷰어 다이얼로그
        viewerPhoto?.let { photo ->
            FullScreenPhotoViewerDialog(
                title = photo.fileName,
                subtitle = "${String.format("%.1f MB", photo.sizeBytes / (1024.0 * 1024.0))} · ${photo.bucketName}",
                imageUri = photo.uri,
                onDismissRequest = { viewerPhoto = null }
            )
        }
    }
}

/**
 * 하단 4개 원형 퀵 조작 버튼 바 (되돌리기 48dp, 삭제 60dp, 폴더이동 48dp, 보관 60dp)
 */
@Composable
private fun QuickActionBar(
    onUndoClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onFolderClick: () -> Unit,
    onKeepClick: () -> Unit,
    canUndo: Boolean,
    hasActiveCard: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // [ ↩️ ] 되돌리기 (48dp)
        Surface(
            shape = CircleShape,
            color = if (canUndo) ElectricViolet.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceContainerHighest,
            border = if (canUndo) androidx.compose.foundation.BorderStroke(1.5.dp, ElectricViolet) else null,
            shadowElevation = if (canUndo) 6.dp else 2.dp,
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable(enabled = canUndo, onClick = onUndoClick)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Undo,
                    contentDescription = "되돌리기",
                    tint = if (canUndo) ElectricViolet else MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // [ 🗑️ ] 삭제 (60dp)
        Surface(
            shape = CircleShape,
            color = VividCoral.copy(alpha = 0.15f),
            border = androidx.compose.foundation.BorderStroke(2.dp, VividCoral),
            shadowElevation = 6.dp,
            modifier = Modifier
                .size(60.dp)
                .clip(CircleShape)
                .clickable(enabled = hasActiveCard, onClick = onDeleteClick)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "삭제하기",
                    tint = VividCoral,
                    modifier = Modifier.size(28.dp)
                )
            }
        }

        // [ 📁 ] 폴더지정 (48dp)
        Surface(
            shape = CircleShape,
            color = OceanBlue.copy(alpha = 0.15f),
            border = androidx.compose.foundation.BorderStroke(1.5.dp, OceanBlue),
            shadowElevation = 4.dp,
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable(enabled = hasActiveCard, onClick = onFolderClick)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Folder,
                    contentDescription = "폴더 이동",
                    tint = OceanBlue,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // [ 💚 ] 보관 유지 (60dp)
        Surface(
            shape = CircleShape,
            color = CleanMint.copy(alpha = 0.15f),
            border = androidx.compose.foundation.BorderStroke(2.dp, CleanMint),
            shadowElevation = 6.dp,
            modifier = Modifier
                .size(60.dp)
                .clip(CircleShape)
                .clickable(enabled = hasActiveCard, onClick = onKeepClick)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Favorite,
                    contentDescription = "보관하기",
                    tint = CleanMint,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}

/**
 * 삭제 대기 사진 일괄 검토 바텀시트
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BatchTrashReviewBottomSheet(
    trashedPhotos: List<Photo>,
    totalTrashedSize: String,
    onConfirmDelete: (List<Long>) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val distinctTrashed = remember(trashedPhotos) { trashedPhotos.distinctBy { it.id } }
    val selectedPhotoIds = remember(distinctTrashed) { mutableStateListOf<Long>().apply { addAll(distinctTrashed.map { it.id }) } }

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
            // 헤더 영역
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "🗑️ 삭제 대기 사진 검토",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "총 ${selectedPhotoIds.size}장의 사진  ·  $totalTrashedSize 확보 예정",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(onClick = onDismiss) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "닫기")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 다중 선택 그리드
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp)
            ) {
                items(distinctTrashed, key = { it.id }) { photo ->
                    val isSelected = selectedPhotoIds.contains(photo.id)
                    Box(
                        modifier = Modifier
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) VividCoral else MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable {
                                if (isSelected) selectedPhotoIds.remove(photo.id)
                                else selectedPhotoIds.add(photo.id)
                            }
                    ) {
                        AsyncImage(
                            model = photo.uri,
                            contentDescription = photo.fileName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )

                        // 선택 체크 표시 오버레이
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .size(22.dp)
                                .background(
                                    if (isSelected) VividCoral else Color(0x66000000),
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }

                        // 용량 뱃지
                        Surface(
                            shape = RoundedCornerShape(topEnd = 6.dp),
                            color = Color(0x99000000),
                            modifier = Modifier.align(Alignment.BottomStart)
                        ) {
                            Text(
                                text = photo.formattedSize,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 안내 정보
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        MaterialTheme.colorScheme.surfaceVariant,
                        RoundedCornerShape(10.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "안드로이드 시스템 휴지통으로 안전하게 이동됩니다.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 메인 액션 버튼 (휴지통 이동)
            Button(
                onClick = { onConfirmDelete(selectedPhotoIds.toList()) },
                enabled = selectedPhotoIds.isNotEmpty(),
                shape = ActionButtonShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = VividCoral,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Icon(imageVector = Icons.Default.Delete, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${selectedPhotoIds.size}장 휴지통으로 이동 ($totalTrashedSize 즉시 확보)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

// ==========================================
// Preview Provider
// ==========================================

@Preview(showBackground = true)
@Composable
private fun SwipeCleanupScreenPreview() {
    PocketShrinkTheme {
        SwipeCleanupScreen(
            uiState = SwipeUiState(
                sessionTitle = "스크린샷 정리",
                totalCount = 120,
                processedCount = 32,
                photos = emptyList()
            ),
            onEvent = {}
        )
    }
}
