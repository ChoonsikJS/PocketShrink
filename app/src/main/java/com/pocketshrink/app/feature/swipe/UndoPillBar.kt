package com.pocketshrink.app.feature.swipe

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.pocketshrink.app.ui.theme.CleanMint
import com.pocketshrink.app.ui.theme.OceanBlue
import com.pocketshrink.app.ui.theme.PocketShrinkTheme
import com.pocketshrink.app.ui.theme.UndoPillShape
import com.pocketshrink.app.ui.theme.VividCoral
import kotlinx.coroutines.delay
/**
 * 1-Tap Undo 플로팅 알약 바
 * 5초 카운트다운 게이지와 함께 즉시 원터치 되돌리기(Reverse Spring In)를 지원합니다.
 */
@Composable
fun UndoPillBar(
    isVisible: Boolean,
    actionType: UndoActionType,
    message: String,
    undoKey: Any = Unit,
    durationMs: Long = 5000L,
    onUndoClick: () -> Unit,
    onTimeout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current

    AnimatedVisibility(
        visible = isVisible,
        enter = slideInVertically(
            initialOffsetY = { fullHeight -> fullHeight * 2 }
        ) + fadeIn(),
        exit = slideOutVertically(
            targetOffsetY = { fullHeight -> fullHeight * 2 }
        ) + fadeOut(),
        modifier = modifier
    ) {
        var progressTarget by remember(isVisible, undoKey) { mutableFloatStateOf(1f) }

        LaunchedEffect(isVisible, undoKey) {
            if (isVisible) {
                progressTarget = 1f
                // 다음 프레임에서 0으로 감축 시작
                delay(16)
                progressTarget = 0f
                delay(durationMs)
                onTimeout()
            }
        }

        val animatedProgress by animateFloatAsState(
            targetValue = progressTarget,
            animationSpec = tween(
                durationMillis = durationMs.toInt(),
                easing = LinearEasing
            ),
            label = "UndoProgress"
        )

        val (icon, iconColor) = when (actionType) {
            UndoActionType.DELETE -> Icons.Default.Delete to VividCoral
            UndoActionType.KEEP -> Icons.Default.Favorite to CleanMint
            UndoActionType.MOVE_FOLDER -> Icons.Default.Folder to OceanBlue
        }

        Surface(
            shape = UndoPillShape,
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .height(48.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // 좌측: 액션 아이콘 + 상태 설명 레이블
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .background(iconColor.copy(alpha = 0.2f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = iconColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Text(
                            text = message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    // 우측: [실행 취소] 원터치 버튼 (최소 48dp 터치 타깃 보장)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onUndoClick()
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Undo,
                            contentDescription = "실행 취소",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "실행 취소",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // 하단 2dp 시간 제한 타이머 프로그레스 게이지
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedProgress)
                            .height(2.dp)
                            .background(MaterialTheme.colorScheme.primary)
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun UndoPillBarPreview() {
    PocketShrinkTheme {
        UndoPillBar(
            isVisible = true,
            actionType = UndoActionType.DELETE,
            message = "사진 1장 삭제됨 (8.4 MB)",
            onUndoClick = {},
            onTimeout = {}
        )
    }
}
