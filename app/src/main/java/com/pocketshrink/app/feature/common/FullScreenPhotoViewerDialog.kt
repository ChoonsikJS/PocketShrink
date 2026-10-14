package com.pocketshrink.app.feature.common

import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.automirrored.filled.DriveFileMove
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.pocketshrink.app.core.util.ClipboardHelper
import com.pocketshrink.app.domain.model.Folder
import com.pocketshrink.app.domain.model.Photo
import com.pocketshrink.app.ui.theme.ActionButtonShape
import com.pocketshrink.app.ui.theme.CleanMint
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 🖼️ 갤러리 스타일 풀스크린 사진 뷰어 다이얼로그
 * - 좌우 스와이프 캐러셀 (HorizontalPager)
 * - 핀치 줌 / 더블 탭 확대
 * - 상단 메타데이터: 파일명 숨김, 00/00 카운터, 간결 경로 · 용량 · 해상도 \n 날짜
 * - 상단 우측 클립보드 복사 버튼
 * - 하단 중앙 무채색 폴더 이동 및 삭제 아이콘 바 (확인 다이얼로그 연동)
 */
@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun FullScreenPhotoViewerDialog(
    // 단일 사진 호환성 파라미터 (ZIP 뷰어 등)
    title: String = "",
    subtitle: String? = null,
    imageUri: Uri? = null,
    imageBitmap: Bitmap? = null,
    isLoading: Boolean = false,
    restoreButtonText: String? = null,
    onRestoreClick: (() -> Unit)? = null,
    onCopyClick: (() -> Unit)? = null,

    // 🌟 신규: 캐러셀 모드 파라미터 (정리하기, 앨범 탭 등)
    photos: List<Photo> = emptyList(),
    initialIndex: Int = 0,
    availableFolders: List<Folder> = emptyList(),
    onMovePhoto: ((photo: Photo, targetFolder: Folder) -> Unit)? = null,
    onDeletePhoto: ((photo: Photo) -> Unit)? = null,
    onCopyPhoto: ((photo: Photo) -> Unit)? = null,

    onDismissRequest: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    var showControls by remember { mutableStateOf(true) }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        if (photos.isNotEmpty()) {
            // ==========================================
            // 🌟 1. 사진 목록 캐러셀 모드 (HorizontalPager)
            // ==========================================
            val currentPhotos = remember(photos) { mutableStateListOf<Photo>().apply { addAll(photos) } }
            if (currentPhotos.isEmpty()) {
                onDismissRequest()
                return@Dialog
            }

            val safeInitialIndex = initialIndex.coerceIn(0, currentPhotos.size - 1)
            val pagerState = rememberPagerState(
                initialPage = safeInitialIndex,
                pageCount = { currentPhotos.size }
            )

            val currentPhoto = currentPhotos.getOrNull(pagerState.currentPage)
            var isCurrentPageZoomed by remember { mutableStateOf(false) }
            val dismissOffsetY = remember { Animatable(0f) }
            var dragDismissDeltaY by remember { mutableFloatStateOf(0f) }
            val bgAlpha by remember {
                derivedStateOf {
                    (1f - ((dismissOffsetY.value + dragDismissDeltaY) / 800f)).coerceIn(0.2f, 1f)
                }
            }

            // 다이얼로그 상태 관리
            var isDeleteConfirmOpen by remember { mutableStateOf(false) }
            var isFolderPickerOpen by remember { mutableStateOf(false) }
            var selectedTargetFolder by remember { mutableStateOf<Folder?>(null) }
            var isMoveConfirmOpen by remember { mutableStateOf(false) }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = bgAlpha))
            ) {
                // 1. 좌우 스와이프 페이저
                HorizontalPager(
                    state = pagerState,
                    userScrollEnabled = !isCurrentPageZoomed && dismissOffsetY.value == 0f && dragDismissDeltaY == 0f,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    val photo = currentPhotos.getOrNull(page)
                    var scale by remember(page) { mutableFloatStateOf(1f) }
                    var offsetX by remember(page) { mutableFloatStateOf(0f) }
                    var offsetY by remember(page) { mutableFloatStateOf(0f) }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clipToBounds()
                            .pointerInput(page) {
                                detectTapGestures(
                                    onDoubleTap = {
                                        if (scale > 1.05f) {
                                            scale = 1f
                                            offsetX = 0f
                                            offsetY = 0f
                                            if (page == pagerState.currentPage) isCurrentPageZoomed = false
                                        } else {
                                            scale = 2.5f
                                            offsetX = 0f
                                            offsetY = 0f
                                            if (page == pagerState.currentPage) isCurrentPageZoomed = true
                                        }
                                    },
                                    onTap = {
                                        showControls = !showControls
                                    }
                                )
                            }
                            .then(
                                if (scale > 1.05f) {
                                    Modifier.pointerInput(page) {
                                        detectTransformGestures { _, pan, zoom, _ ->
                                            val newScale = (scale * zoom).coerceIn(1f, 4f)
                                            scale = newScale
                                            val zoomed = newScale > 1.05f
                                            if (page == pagerState.currentPage && isCurrentPageZoomed != zoomed) {
                                                isCurrentPageZoomed = zoomed
                                            }
                                            if (newScale > 1f) {
                                                val maxOffsetX = (size.width * (newScale - 1f)) / 2f
                                                val maxOffsetY = (size.height * (newScale - 1f)) / 2f
                                                offsetX = (offsetX + pan.x).coerceIn(-maxOffsetX, maxOffsetX)
                                                offsetY = (offsetY + pan.y).coerceIn(-maxOffsetY, maxOffsetY)
                                            } else {
                                                offsetX = 0f
                                                offsetY = 0f
                                            }
                                        }
                                    }
                                } else {
                                    Modifier.pointerInput(page) {
                                        detectDragGestures(
                                            onDrag = { change, dragAmount ->
                                                if (scale <= 1.05f && (dragAmount.y > 0 || (dismissOffsetY.value + dragDismissDeltaY) > 0)) {
                                                    change.consume()
                                                    dragDismissDeltaY = (dragDismissDeltaY + dragAmount.y).coerceAtLeast(-dismissOffsetY.value)
                                                }
                                            },
                                            onDragEnd = {
                                                val totalY = dismissOffsetY.value + dragDismissDeltaY
                                                if (totalY > 250f) {
                                                    dragDismissDeltaY = 0f
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    onDismissRequest()
                                                } else {
                                                    coroutineScope.launch {
                                                        dismissOffsetY.snapTo(totalY)
                                                        dragDismissDeltaY = 0f
                                                        dismissOffsetY.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
                                                    }
                                                }
                                            },
                                            onDragCancel = {
                                                val totalY = dismissOffsetY.value + dragDismissDeltaY
                                                coroutineScope.launch {
                                                    dismissOffsetY.snapTo(totalY)
                                                    dragDismissDeltaY = 0f
                                                    dismissOffsetY.animateTo(0f)
                                                }
                                            }
                                        )
                                    }
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (photo != null) {
                            val fullRequest = remember(photo.uri) {
                                coil.request.ImageRequest.Builder(context)
                                    .data(photo.uri)
                                    .size(2048, 2048)
                                    .precision(coil.size.Precision.INEXACT)
                                    .allowHardware(true)
                                    .crossfade(false)
                                    .build()
                            }
                            AsyncImage(
                                model = fullRequest,
                                contentDescription = photo.fileName,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        val effectiveDismissY = dismissOffsetY.value + dragDismissDeltaY
                                        val dismissScale = (1f - (effectiveDismissY / 2500f)).coerceIn(0.75f, 1f)
                                        scaleX = scale * dismissScale
                                        scaleY = scale * dismissScale
                                        translationX = offsetX
                                        translationY = offsetY + effectiveDismissY
                                    }
                            )
                        }
                    }
                }

                // 2. 상단 헤더 오버레이 (00/00 카운터, 메타데이터, 복사 버튼)
                AnimatedVisibility(
                    visible = showControls,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.align(Alignment.TopCenter)
                ) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = onDismissRequest) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "닫기",
                                    tint = Color.White
                                )
                            }

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 8.dp)
                            ) {
                                val counterTitle = String.format(
                                    Locale.getDefault(),
                                    "%02d / %02d",
                                    pagerState.currentPage + 1,
                                    currentPhotos.size
                                )
                                Text(
                                    text = counterTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1
                                )

                                if (currentPhoto != null) {
                                    val compactPath = formatCompactPath(currentPhoto.filePath, currentPhoto.bucketName)
                                    val formattedSize = formatBytes(currentPhoto.sizeBytes)
                                    val resolution = if (currentPhoto.width > 0 && currentPhoto.height > 0) {
                                        "${currentPhoto.width}×${currentPhoto.height}"
                                    } else ""
                                    val dateStr = SimpleDateFormat("yyyy.MM.dd HH:mm", Locale.getDefault())
                                        .format(Date(currentPhoto.dateTakenEpochMs))

                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "$compactPath · $formattedSize${if (resolution.isNotEmpty()) " · $resolution" else ""}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.65f),
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = dateStr,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.5f),
                                        fontSize = 10.sp,
                                        maxLines = 1
                                    )
                                }
                            }

                            // 상단 우측 복사하기 버튼
                            if (currentPhoto != null) {
                                IconButton(
                                    onClick = {
                                        if (onCopyPhoto != null) {
                                            onCopyPhoto(currentPhoto)
                                        } else if (onCopyClick != null) {
                                            onCopyClick()
                                        } else {
                                            coroutineScope.launch {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                val res = ClipboardHelper.copyUri(context, currentPhoto.uri, currentPhoto.fileName)
                                                if (res is com.pocketshrink.app.core.common.result.AppResult.Success) {
                                                    Toast.makeText(context, "클립보드에 사진이 복사되었습니다.", Toast.LENGTH_SHORT).show()
                                                } else {
                                                    Toast.makeText(context, "클립보드 복사에 실패했습니다.", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ContentCopy,
                                        contentDescription = "클립보드 복사",
                                        tint = Color.White
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. 하단 중앙 미니멀 모노크롬 액션 바 (폴더 이동 & 삭제)
                AnimatedVisibility(
                    visible = showControls && currentPhoto != null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 20.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // 폴더 이동 버튼
                            IconButton(
                                onClick = { isFolderPickerOpen = true },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.DriveFileMove,
                                    contentDescription = "폴더 이동",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            // 구분선 (미세한 점)
                            Box(
                                modifier = Modifier
                                    .size(3.dp)
                                    .background(Color.White.copy(alpha = 0.3f), CircleShape)
                            )

                            // 삭제 버튼
                            IconButton(
                                onClick = { isDeleteConfirmOpen = true },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = "삭제",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                // ==========================================
                // 팝업 다이얼로그 (삭제 / 이동 확인)
                // ==========================================

                // 1) 삭제 재확인 다이얼로그
                if (isDeleteConfirmOpen && currentPhoto != null) {
                    val toDelete = currentPhoto
                    AlertDialog(
                        onDismissRequest = { isDeleteConfirmOpen = false },
                        title = {
                            Text(
                                text = "사진 삭제",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        text = {
                            Text(
                                text = "이 사진을 삭제하시겠습니까?",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    isDeleteConfirmOpen = false
                                    onDeletePhoto?.invoke(toDelete)
                                    currentPhotos.remove(toDelete)
                                    if (currentPhotos.isEmpty()) {
                                        onDismissRequest()
                                    } else if (pagerState.currentPage >= currentPhotos.size) {
                                        coroutineScope.launch {
                                            pagerState.scrollToPage((currentPhotos.size - 1).coerceAtLeast(0))
                                        }
                                    }
                                }
                            ) {
                                Text(
                                    text = "삭제",
                                    color = MaterialTheme.colorScheme.error,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { isDeleteConfirmOpen = false }) {
                                Text("취소")
                            }
                        }
                    )
                }

                // 2) 폴더 선택 다이얼로그
                if (isFolderPickerOpen && currentPhoto != null) {
                    AlertDialog(
                        onDismissRequest = { isFolderPickerOpen = false },
                        title = {
                            Text(
                                text = "이동할 앨범 선택",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        text = {
                            if (availableFolders.isEmpty()) {
                                Text(
                                    text = "이동 가능한 폴더가 없습니다.",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            } else {
                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 280.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    items(availableFolders, key = { it.bucketId }) { folder ->
                                        Surface(
                                            onClick = {
                                                selectedTargetFolder = folder
                                                isFolderPickerOpen = false
                                                isMoveConfirmOpen = true
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Folder,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Text(
                                                    text = folder.name,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Medium,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Text(
                                                    text = "${folder.photoCount}장",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        },
                        confirmButton = {},
                        dismissButton = {
                            TextButton(onClick = { isFolderPickerOpen = false }) {
                                Text("취소")
                            }
                        }
                    )
                }

                // 3) 폴더 이동 재확인 다이얼로그
                if (isMoveConfirmOpen && currentPhoto != null && selectedTargetFolder != null) {
                    val toMove = currentPhoto
                    val target = selectedTargetFolder!!
                    AlertDialog(
                        onDismissRequest = { isMoveConfirmOpen = false },
                        title = {
                            Text(
                                text = "폴더 이동",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        text = {
                            Text(
                                text = "이 사진을 '${target.name}' 폴더로 이동하시겠습니까?",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    isMoveConfirmOpen = false
                                    onMovePhoto?.invoke(toMove, target)
                                    currentPhotos.remove(toMove)
                                    if (currentPhotos.isEmpty()) {
                                        onDismissRequest()
                                    } else if (pagerState.currentPage >= currentPhotos.size) {
                                        coroutineScope.launch {
                                            pagerState.scrollToPage((currentPhotos.size - 1).coerceAtLeast(0))
                                        }
                                    }
                                }
                            ) {
                                Text(
                                    text = "이동",
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { isMoveConfirmOpen = false }) {
                                Text("취소")
                            }
                        }
                    )
                }
            }
        } else {
            // ==========================================
            // 2. 단일 사진 호환성 모드 (ZIP 아카이브 뷰어 등)
            // ==========================================
            var scale by remember { mutableFloatStateOf(1f) }
            var offsetX by remember { mutableFloatStateOf(0f) }
            var offsetY by remember { mutableFloatStateOf(0f) }
            val singleDismissOffsetY = remember { Animatable(0f) }
            var singleDragDismissDeltaY by remember { mutableFloatStateOf(0f) }
            val singleBgAlpha by remember {
                derivedStateOf {
                    (1f - ((singleDismissOffsetY.value + singleDragDismissDeltaY) / 800f)).coerceIn(0.2f, 1f)
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = singleBgAlpha))
                    .clipToBounds()
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onDoubleTap = {
                                if (scale > 1.05f) {
                                    scale = 1f
                                    offsetX = 0f
                                    offsetY = 0f
                                } else {
                                    scale = 2.5f
                                    offsetX = 0f
                                    offsetY = 0f
                                }
                            },
                            onTap = {
                                showControls = !showControls
                            }
                        )
                    }
                    .then(
                        if (scale > 1.05f) {
                            Modifier.pointerInput(Unit) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    val newScale = (scale * zoom).coerceIn(1f, 4f)
                                    scale = newScale
                                    if (newScale > 1f) {
                                        val maxOffsetX = (size.width * (newScale - 1f)) / 2f
                                        val maxOffsetY = (size.height * (newScale - 1f)) / 2f
                                        offsetX = (offsetX + pan.x).coerceIn(-maxOffsetX, maxOffsetX)
                                        offsetY = (offsetY + pan.y).coerceIn(-maxOffsetY, maxOffsetY)
                                    } else {
                                        offsetX = 0f
                                        offsetY = 0f
                                    }
                                }
                            }
                        } else {
                            Modifier.pointerInput(Unit) {
                                detectDragGestures(
                                    onDrag = { change, dragAmount ->
                                        if (scale <= 1.05f && (dragAmount.y > 0 || (singleDismissOffsetY.value + singleDragDismissDeltaY) > 0)) {
                                            change.consume()
                                            singleDragDismissDeltaY = (singleDragDismissDeltaY + dragAmount.y).coerceAtLeast(-singleDismissOffsetY.value)
                                        }
                                    },
                                    onDragEnd = {
                                        val totalY = singleDismissOffsetY.value + singleDragDismissDeltaY
                                        if (totalY > 250f) {
                                            singleDragDismissDeltaY = 0f
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onDismissRequest()
                                        } else {
                                            coroutineScope.launch {
                                                singleDismissOffsetY.snapTo(totalY)
                                                singleDragDismissDeltaY = 0f
                                                singleDismissOffsetY.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
                                            }
                                        }
                                    },
                                    onDragCancel = {
                                        val totalY = singleDismissOffsetY.value + singleDragDismissDeltaY
                                        singleDragDismissDeltaY = 0f
                                        coroutineScope.launch {
                                            singleDismissOffsetY.snapTo(totalY)
                                            singleDismissOffsetY.animateTo(0f)
                                        }
                                    }
                                )
                            }
                        }
                    )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val effectiveDismissY = singleDismissOffsetY.value + singleDragDismissDeltaY
                            val dismissScale = (1f - (effectiveDismissY / 2500f)).coerceIn(0.75f, 1f)
                            scaleX = scale * dismissScale
                            scaleY = scale * dismissScale
                            translationX = offsetX
                            translationY = offsetY + effectiveDismissY
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (imageBitmap != null) {
                        Image(
                            bitmap = imageBitmap.asImageBitmap(),
                            contentDescription = title,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else if (imageUri != null) {
                        val singleRequest = remember(imageUri) {
                            coil.request.ImageRequest.Builder(context)
                                .data(imageUri)
                                .size(2048, 2048)
                                .precision(coil.size.Precision.INEXACT)
                                .allowHardware(true)
                                .crossfade(false)
                                .build()
                        }
                        AsyncImage(
                            model = singleRequest,
                            contentDescription = title,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else if (isLoading) {
                        CircularProgressIndicator(color = CleanMint)
                    }
                }

                // 상단 헤더
                AnimatedVisibility(
                    visible = showControls,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.align(Alignment.TopCenter)
                ) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = onDismissRequest) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "닫기",
                                    tint = Color.White
                                )
                            }

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 8.dp)
                            ) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!subtitle.isNullOrBlank()) {
                                    Text(
                                        text = subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.75f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            if (onCopyClick != null || imageUri != null || imageBitmap != null) {
                                IconButton(
                                    onClick = {
                                        if (onCopyClick != null) {
                                            onCopyClick()
                                        } else if (imageUri != null) {
                                            coroutineScope.launch {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                val res = ClipboardHelper.copyUri(context, imageUri, title.ifBlank { "photo.jpg" })
                                                if (res is com.pocketshrink.app.core.common.result.AppResult.Success) {
                                                    Toast.makeText(context, "클립보드에 사진이 복사되었습니다.", Toast.LENGTH_SHORT).show()
                                                } else {
                                                    Toast.makeText(context, "클립보드 복사에 실패했습니다.", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        } else if (imageBitmap != null) {
                                            coroutineScope.launch {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                val res = ClipboardHelper.copyBitmap(context, imageBitmap)
                                                if (res is com.pocketshrink.app.core.common.result.AppResult.Success) {
                                                    Toast.makeText(context, "클립보드에 사진이 복사되었습니다.", Toast.LENGTH_SHORT).show()
                                                } else {
                                                    Toast.makeText(context, "클립보드 복사에 실패했습니다.", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ContentCopy,
                                        contentDescription = "클립보드 복사",
                                        tint = Color.White
                                    )
                                }
                            }
                        }
                    }
                }

                // 하단 압축 해제 복원 버튼 (ZIP 전용)
                AnimatedVisibility(
                    visible = showControls && restoreButtonText != null && onRestoreClick != null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.align(Alignment.BottomCenter)
                ) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Button(
                                onClick = onRestoreClick!!,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CleanMint,
                                    contentColor = Color.Black
                                ),
                                shape = ActionButtonShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Unarchive,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = restoreButtonText!!,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 📂 경로 간결화 유틸
 * - 1~2단계: "Pictures/1/" 또는 "DCIM/2026/"
 * - 3단계 이상 중첩: "최상위/.../폴더명/"
 */
private fun formatCompactPath(filePath: String, bucketName: String): String {
    val clean = filePath
        .removePrefix("/storage/emulated/0/")
        .removePrefix("/sdcard/")
        .substringBeforeLast('/')
    if (clean.isBlank()) return if (bucketName.isNotBlank()) "$bucketName/" else "Pictures/"
    val parts = clean.split('/').filter { it.isNotBlank() }
    return when {
        parts.isEmpty() -> if (bucketName.isNotBlank()) "$bucketName/" else "Pictures/"
        parts.size == 1 -> "${parts[0]}/"
        parts.size == 2 -> "${parts[0]}/${parts[1]}/"
        else -> "${parts.first()}/.../${parts.last()}/"
    }
}

/**
 * 💾 바이트 단위 변환 유틸
 */
private fun formatBytes(bytes: Long): String {
    return when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> String.format(Locale.getDefault(), "%.1f KB", bytes / 1024.0)
        bytes < 1024 * 1024 * 1024 -> String.format(Locale.getDefault(), "%.1f MB", bytes / (1024.0 * 1024.0))
        else -> String.format(Locale.getDefault(), "%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0))
    }
}
