package com.pocketshrink.app.feature.swipe

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.pocketshrink.app.domain.model.Photo
import com.pocketshrink.app.ui.theme.CleanMint
import com.pocketshrink.app.ui.theme.OceanBlue
import com.pocketshrink.app.ui.theme.PocketColors
import com.pocketshrink.app.ui.theme.PocketShrinkTheme
import com.pocketshrink.app.ui.theme.SwipeCardShape
import com.pocketshrink.app.ui.theme.VividCoral
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * 60fps 틴더식 스와이프 카드 덱 (SwipeCardDeck)
 * 최대 3장의 카드를 계층형으로 렌더링하며 물리 회전/스케일/오프셋 보간을 수행합니다.
 */
@Composable
fun SwipeCardDeck(
    photos: List<Photo>,
    isFolderAssignSheetOpen: Boolean = false,
    onSwipeLeft: (Photo) -> Unit,   // Delete (휴지통)
    onSwipeRight: (Photo) -> Unit,  // Keep (보관 유지)
    onSwipeUp: (Photo) -> Unit,     // Move to Folder (폴더 지정)
    onPhotoClick: ((Photo) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()

    val screenWidth = configuration.screenWidthDp.dp
    val screenWidthPx = with(density) { screenWidth.toPx() }
    val screenHeight = configuration.screenHeightDp.dp
    val screenHeightPx = with(density) { screenHeight.toPx() }
    val horizontalThresholdPx = screenWidthPx * 0.35f
    val verticalThresholdPx = with(density) { -120.dp.toPx() }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        val deckMaxWidth = maxWidth
        val deckMaxHeight = maxHeight

        if (photos.isEmpty()) {
            EmptyDeckPlaceholder()
        } else {
            // 카드의 최대 크기 계산 (안전 뷰포트 내 완벽 바운딩)
            // 가로: 가용 폭의 최대 88%
            // 세로: 가용 높이의 최대 90% (상하단 여백 및 헤더/버튼 침범 방지)
            val targetAspectRatio = 0.72f // 기준 종횡비 (약 3:4.16)
            val maxAllowedW = deckMaxWidth * 0.88f
            val maxAllowedH = deckMaxHeight * 0.90f

            // 가용 영역 안에서 종횡비를 유지하며 쏙 들어가는 카드 치수 결정
            val (cardWidth, cardHeight) = if (maxAllowedW / targetAspectRatio <= maxAllowedH) {
                maxAllowedW to (maxAllowedW / targetAspectRatio)
            } else {
                (maxAllowedH * targetAspectRatio) to maxAllowedH
            }

            // 최대 3장만 스택에 유지 (Z-Index 순서상 역순으로 렌더링: 2 -> 1 -> 0)
            val visibleCards = photos.take(3)
            val topPhoto = visibleCards.first()

            // 최상단 카드의 물리 오프셋 애니메이션 상태
            val offsetX = remember(topPhoto.id) { Animatable(0f) }
            val offsetY = remember(topPhoto.id) { Animatable(0f) }

            // 제스처 드래그 델타 누적 상태 (고빈도 코루틴 생성 원천 차단: PERF-02)
            var dragDeltaX by remember(topPhoto.id) { androidx.compose.runtime.mutableFloatStateOf(0f) }
            var dragDeltaY by remember(topPhoto.id) { androidx.compose.runtime.mutableFloatStateOf(0f) }

            // 임계치 도달 여부 햅틱 트리거 상태 기억
            var hasPassedThreshold by remember(topPhoto.id) { mutableStateOf(false) }

            // 폴더 지정 시트 취소 시 화면 밖으로 날아간 최상단 카드 원위치 복원 (제스처 프리징 방지: SWIPE-01)
            LaunchedEffect(isFolderAssignSheetOpen) {
                if (!isFolderAssignSheetOpen && (offsetY.value != 0f || offsetX.value != 0f)) {
                    hasPassedThreshold = false
                    dragDeltaX = 0f
                    dragDeltaY = 0f
                    kotlinx.coroutines.joinAll(
                        coroutineScope.launch {
                            offsetX.animateTo(
                                targetValue = 0f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            )
                        },
                        coroutineScope.launch {
                            offsetY.animateTo(
                                targetValue = 0f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            )
                        }
                    )
                }
            }

            // 카드 실제 픽셀 크기 (원본 12MP 풀해상도 디코딩 방지 → 디코딩 시간/GC 급감, 0px 방어)
            val cardWidthPx = with(density) { cardWidth.roundToPx() }.coerceAtLeast(1)
            val cardHeightPx = with(density) { cardHeight.roundToPx() }.coerceAtLeast(1)

            // 다음 사진 백그라운드 사전 로드 (4번째 카드 사전 디코딩으로 스와이프 지연 0초 달성)
            val nextUpcomingPhoto = photos.getOrNull(3)
            val currentContext = androidx.compose.ui.platform.LocalContext.current
            LaunchedEffect(nextUpcomingPhoto?.id) {
                if (nextUpcomingPhoto != null) {
                    val preloadRequest = coil.request.ImageRequest.Builder(currentContext)
                        .data(nextUpcomingPhoto.uri)
                        .size(cardWidthPx, cardHeightPx)
                        .memoryCacheKey("photo_${nextUpcomingPhoto.id}")
                        .diskCacheKey("photo_${nextUpcomingPhoto.id}")
                        .allowHardware(true)
                        .build()
                    coil.Coil.imageLoader(currentContext).enqueue(preloadRequest)
                }
            }

            visibleCards.reversed().forEach { photo ->
                androidx.compose.runtime.key(photo.id) {
                    val cardIndex = visibleCards.indexOf(photo)
                    val isTopCard = cardIndex == 0
                    val elevation = if (isTopCard) 6.dp else 2.dp

                    Card(
                        shape = SwipeCardShape,
                        elevation = CardDefaults.cardElevation(defaultElevation = elevation),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF141416)),
                        modifier = Modifier
                            .width(cardWidth)
                            .height(cardHeight)
                            .graphicsLayer {
                                val topTotalX = offsetX.value + dragDeltaX
                                val currentDragProgress = (abs(topTotalX) / horizontalThresholdPx).coerceIn(0f, 1f)
                                val currentTotalX = if (isTopCard) topTotalX else 0f
                                val currentTotalY = if (isTopCard) offsetY.value + dragDeltaY else 0f

                                translationX = currentTotalX
                                translationY = if (isTopCard) {
                                    currentTotalY
                                } else {
                                    with(density) { ((-cardIndex * 6).dp.toPx() * (1f - currentDragProgress)) }
                                }

                                val currentScale = if (isTopCard) {
                                    1.0f
                                } else {
                                    (0.94f - (cardIndex - 1) * 0.06f) + (0.06f * currentDragProgress)
                                }
                                scaleX = currentScale
                                scaleY = currentScale

                                rotationZ = if (isTopCard) {
                                    (currentTotalX / screenWidthPx) * 22f
                                } else {
                                    0f
                                }

                                alpha = if (isTopCard) {
                                    1.0f
                                } else {
                                    (0.85f - (cardIndex - 1) * 0.25f) + (0.15f * currentDragProgress)
                                }
                            }
                            .then(
                                if (isTopCard) {
                                    Modifier
                                        .pointerInput(photo.id) {
                                            detectTapGestures(
                                                onTap = {
                                                    onPhotoClick?.invoke(photo)
                                                }
                                            )
                                        }
                                        .pointerInput(photo.id) {
                                            detectDragGestures(
                                                onDragStart = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                },
                                                onDrag = { change, dragAmount ->
                                                    change.consume()
                                                    val newX = dragDeltaX + dragAmount.x
                                                    val newY = dragDeltaY + dragAmount.y
                                                    dragDeltaX = newX
                                                    dragDeltaY = newY

                                                    // 임계치 도달 시 햅틱 피드백
                                                    val isExceeded = abs(newX) >= horizontalThresholdPx || newY <= verticalThresholdPx
                                                    if (isExceeded && !hasPassedThreshold) {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        hasPassedThreshold = true
                                                    } else if (!isExceeded && hasPassedThreshold) {
                                                        hasPassedThreshold = false
                                                    }
                                                },
                                                onDragEnd = {
                                                    coroutineScope.launch {
                                                        val currentDeltaX = dragDeltaX
                                                        val currentDeltaY = dragDeltaY
                                                        val currentBaseX = offsetX.value
                                                        val currentBaseY = offsetY.value
                                                        val finalX = currentBaseX + currentDeltaX
                                                        val finalY = currentBaseY + currentDeltaY

                                                        dragDeltaX = 0f
                                                        dragDeltaY = 0f
                                                        offsetX.snapTo(finalX)
                                                        offsetY.snapTo(finalY)

                                                        when {
                                                            // 우측 스와이프 (보관) - 140ms 고속 퇴장
                                                            finalX >= horizontalThresholdPx -> {
                                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                                offsetX.animateTo(
                                                                    targetValue = screenWidthPx * 1.5f,
                                                                    animationSpec = tween(
                                                                        durationMillis = 140,
                                                                        easing = androidx.compose.animation.core.FastOutLinearInEasing
                                                                    )
                                                                )
                                                                onSwipeRight(photo)
                                                            }
                                                            // 좌측 스와이프 (삭제) - 140ms 고속 퇴장
                                                            finalX <= -horizontalThresholdPx -> {
                                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                                offsetX.animateTo(
                                                                    targetValue = -screenWidthPx * 1.5f,
                                                                    animationSpec = tween(
                                                                        durationMillis = 140,
                                                                        easing = androidx.compose.animation.core.FastOutLinearInEasing
                                                                    )
                                                                )
                                                                onSwipeLeft(photo)
                                                            }
                                                            // 상단 스와이프 (폴더 이동) - 140ms 고속 퇴장
                                                            finalY <= verticalThresholdPx && abs(finalY) > abs(finalX) -> {
                                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                                offsetY.animateTo(
                                                                    targetValue = -screenHeightPx * 1.2f,
                                                                    animationSpec = tween(
                                                                        durationMillis = 140,
                                                                        easing = androidx.compose.animation.core.FastOutLinearInEasing
                                                                    )
                                                                )
                                                                onSwipeUp(photo)
                                                            }
                                                            // 복귀 (Snap Back)
                                                            else -> {
                                                                hasPassedThreshold = false
                                                                launch {
                                                                    offsetX.animateTo(
                                                                        targetValue = 0f,
                                                                        animationSpec = spring(
                                                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                                                            stiffness = Spring.StiffnessMediumLow
                                                                        )
                                                                    )
                                                                }
                                                                launch {
                                                                    offsetY.animateTo(
                                                                        targetValue = 0f,
                                                                        animationSpec = spring(
                                                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                                                            stiffness = Spring.StiffnessMediumLow
                                                                        )
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                },
                                                onDragCancel = {
                                                    coroutineScope.launch {
                                                        val currentDeltaX = dragDeltaX
                                                        val currentDeltaY = dragDeltaY
                                                        val currentBaseX = offsetX.value
                                                        val currentBaseY = offsetY.value
                                                        val finalX = currentBaseX + currentDeltaX
                                                        val finalY = currentBaseY + currentDeltaY

                                                        dragDeltaX = 0f
                                                        dragDeltaY = 0f
                                                        offsetX.snapTo(finalX)
                                                        offsetY.snapTo(finalY)
                                                        launch {
                                                            offsetX.animateTo(0f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow))
                                                        }
                                                        launch {
                                                            offsetY.animateTo(0f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow))
                                                        }
                                                    }
                                                }
                                            )
                                        }
                                } else Modifier
                            )
                    ) {
                        PhotoCardContent(
                            photo = photo,
                            decodeWidthPx = cardWidthPx,
                            decodeHeightPx = cardHeightPx,
                            offsetXProvider = if (isTopCard) { { offsetX.value + dragDeltaX } } else { { 0f } },
                            offsetYProvider = if (isTopCard) { { offsetY.value + dragDeltaY } } else { { 0f } },
                            horizontalThreshold = horizontalThresholdPx,
                            verticalThreshold = verticalThresholdPx,
                            onPhotoClick = if (isTopCard) onPhotoClick else null
                        )
                    }
                }
            }
        }
    }
}

/**
 * 개별 사진 카드 내부 콘텐츠 및 방향별 반응형 시각 피드백 오버레이
 */
@Composable
private fun PhotoCardContent(
    photo: Photo,
    decodeWidthPx: Int,
    decodeHeightPx: Int,
    offsetXProvider: () -> Float,
    offsetYProvider: () -> Float,
    horizontalThreshold: Float,
    verticalThreshold: Float,
    onPhotoClick: ((Photo) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val imageRequest = remember(photo.id, photo.uri, decodeWidthPx, decodeHeightPx) {
        coil.request.ImageRequest.Builder(context)
            .data(photo.uri)
            .size(decodeWidthPx, decodeHeightPx)
            .crossfade(false)
            .memoryCacheKey("photo_${photo.id}")
            .diskCacheKey("photo_${photo.id}")
            .allowHardware(true)
            .build()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF141416))
    ) {
        // 1. 미디어 이미지 (고속 하드웨어 가속 및 메모리 캐시 키 보장)
        AsyncImage(
            model = imageRequest,
            contentDescription = photo.fileName,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )

        // 2. 하단 그라디언트 딤 및 메타데이터 정보 바
        CardMetadataBar(
            photo = photo,
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        // 3. 리액티브 제스처 피드백 오버레이 (Left / Right / Up)
        SwipeDirectionOverlay(
            offsetXProvider = offsetXProvider,
            offsetYProvider = offsetYProvider,
            horizontalThreshold = horizontalThreshold,
            verticalThreshold = verticalThreshold
        )
    }
}

/**
 * 카드 하단 메타데이터 바 (파일명, 용량, 촬영일, 버킷명)
 */
@Composable
private fun CardMetadataBar(
    photo: Photo,
    modifier: Modifier = Modifier
) {
    val dateFormat = remember { SimpleDateFormat("yyyy.MM.dd", Locale.getDefault()) }
    val dateString = remember(photo.dateTakenEpochMs) {
        dateFormat.format(Date(photo.dateTakenEpochMs))
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color(0xB3000000),
                        Color(0xF2000000)
                    )
                )
            )
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Column {
            Text(
                text = photo.fileName,
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${photo.formattedSize}  ·  $dateString",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFCBD5E1)
                )
                if (photo.bucketName.isNotBlank()) {
                    Text(
                        text = "  ·  ${photo.bucketName}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

/**
 * 스와이프 제스처 방향별 실시간 비주얼 피드백 및 스탬프 뱃지 (Draw Phase 최적화)
 */
@Composable
private fun BoxScope.SwipeDirectionOverlay(
    offsetXProvider: () -> Float,
    offsetYProvider: () -> Float,
    horizontalThreshold: Float,
    verticalThreshold: Float
) {
    // 그라디언트 브러시 인스턴스는 1회만 캐싱 생성 (매 드래그마다 생성 방지)
    val keepBrush = remember {
        Brush.radialGradient(
            colors = listOf(CleanMint.copy(alpha = 0.7f), Color.Transparent)
        )
    }
    val trashBrush = remember {
        Brush.radialGradient(
            colors = listOf(VividCoral.copy(alpha = 0.7f), Color.Transparent)
        )
    }
    val moveBrush = remember {
        Brush.verticalGradient(
            colors = listOf(OceanBlue.copy(alpha = 0.8f), Color.Transparent)
        )
    }

    // ▶ 1. 우측: 보관 (KEEP) - Clean Mint
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                val offX = offsetXProvider()
                val offY = offsetYProvider()
                val isUp = offY < -30f && abs(offY) > abs(offX)
                val isRight = offX > 20f && !isUp
                alpha = if (isRight) {
                    (offX / horizontalThreshold).coerceIn(0f, 0.85f)
                } else 0f
            }
            .background(keepBrush)
    )
    Box(
        modifier = Modifier
            .align(Alignment.TopStart)
            .padding(20.dp)
            .rotate(12f)
            .graphicsLayer {
                val offX = offsetXProvider()
                val offY = offsetYProvider()
                val isUp = offY < -30f && abs(offY) > abs(offX)
                val isRight = offX > 20f && !isUp
                val progress = if (isRight) (offX / horizontalThreshold).coerceIn(0f, 1f) else 0f
                val stampScale = (progress * 1.2f).coerceIn(0.5f, 1.1f)
                scaleX = stampScale
                scaleY = stampScale
                alpha = progress
            }
            .border(3.dp, CleanMint, RoundedCornerShape(12.dp))
            .background(CleanMint.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.Favorite,
                contentDescription = "보관",
                tint = CleanMint,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "보관",
                style = MaterialTheme.typography.titleMedium,
                color = CleanMint,
                fontWeight = FontWeight.Bold
            )
        }
    }

    // ◀ 2. 좌측: 삭제 (TRASH) - Vivid Coral
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                val offX = offsetXProvider()
                val offY = offsetYProvider()
                val isUp = offY < -30f && abs(offY) > abs(offX)
                val isLeft = offX < -20f && !isUp
                alpha = if (isLeft) {
                    (abs(offX) / horizontalThreshold).coerceIn(0f, 0.85f)
                } else 0f
            }
            .background(trashBrush)
    )
    Box(
        modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(20.dp)
            .rotate(-12f)
            .graphicsLayer {
                val offX = offsetXProvider()
                val offY = offsetYProvider()
                val isUp = offY < -30f && abs(offY) > abs(offX)
                val isLeft = offX < -20f && !isUp
                val progress = if (isLeft) (abs(offX) / horizontalThreshold).coerceIn(0f, 1f) else 0f
                val stampScale = (progress * 1.2f).coerceIn(0.5f, 1.1f)
                scaleX = stampScale
                scaleY = stampScale
                alpha = progress
            }
            .border(3.dp, VividCoral, RoundedCornerShape(12.dp))
            .background(VividCoral.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = "삭제",
                tint = VividCoral,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "삭제",
                style = MaterialTheme.typography.titleMedium,
                color = VividCoral,
                fontWeight = FontWeight.Bold
            )
        }
    }

    // ▲ 3. 상단: 폴더 이동 (MOVE TO FOLDER) - Ocean Blue
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                val offX = offsetXProvider()
                val offY = offsetYProvider()
                val isUp = offY < -30f && abs(offY) > abs(offX)
                alpha = if (isUp) {
                    (abs(offY) / abs(verticalThreshold)).coerceIn(0f, 0.85f)
                } else 0f
            }
            .background(moveBrush)
    )
    Box(
        modifier = Modifier
            .align(Alignment.Center)
            .graphicsLayer {
                val offX = offsetXProvider()
                val offY = offsetYProvider()
                val isUp = offY < -30f && abs(offY) > abs(offX)
                val progress = if (isUp) (abs(offY) / abs(verticalThreshold)).coerceIn(0f, 1f) else 0f
                val pillScale = (progress * 1.15f).coerceIn(0.7f, 1.15f)
                scaleX = pillScale
                scaleY = pillScale
                alpha = progress
            }
            .border(2.5.dp, OceanBlue, CircleShape)
            .background(OceanBlue.copy(alpha = 0.6f), CircleShape)
            .padding(horizontal = 22.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.Folder,
                contentDescription = "폴더 이동",
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "폴더 이동",
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/**
 * 사진 정리가 모두 끝났을 때 노출되는 플레이스홀더
 */
@Composable
private fun EmptyDeckPlaceholder() {
    Surface(
        shape = SwipeCardShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier
            .fillMaxWidth(0.88f)
            .aspectRatio(0.72f)
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.Image,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "정리할 사진이 없습니다!",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "모든 사진 검토가 완료되었습니다 🎉",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SwipeCardDeckPreview() {
    PocketShrinkTheme {
        SwipeCardDeck(
            photos = emptyList(),
            onSwipeLeft = {},
            onSwipeRight = {},
            onSwipeUp = {}
        )
    }
}
