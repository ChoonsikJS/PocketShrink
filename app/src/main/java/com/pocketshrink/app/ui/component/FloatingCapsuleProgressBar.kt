package com.pocketshrink.app.ui.component

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Sprint 3.1 브랜드 아이덴티티: 4dp 플로팅 캡슐 미니 프로그레스바 (FEAT-307)
 *
 * 상단 16dp 여백의 플로팅 캡슐 바.
 * 트랙: 다크 옵시디언(#1E1E24)
 * 프로그레스: 세라믹 회백색(#F4F4F6) -> 클린 민트(#00E5A3) 그라디언트 + 스프링 모션.
 */
@Composable
fun FloatingCapsuleProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 4.dp,
    trackColor: Color = Color(0xFF1E1E24),
    startColor: Color = Color(0xFFF4F4F6),
    endColor: Color = Color(0xFF00E5A3),
    horizontalPadding: Dp = 16.dp,
    isIndeterminate: Boolean = false
) {
    val animatedProgressState = animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "FloatingCapsuleProgressAnimation"
    )

    val shape = RoundedCornerShape(height / 2)
    val gradientColors = androidx.compose.runtime.remember(startColor, endColor) { listOf(startColor, endColor) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding, vertical = 4.dp)
            .height(height)
            .clip(shape)
            .background(trackColor)
    ) {
        if (isIndeterminate) {
            val infiniteTransition = rememberInfiniteTransition(label = "IndeterminateShimmer")
            val offsetFraction by infiniteTransition.animateFloat(
                initialValue = -0.3f,
                targetValue = 1.3f,
                animationSpec = infiniteRepeatable(
                    animation = tween(1200, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "IndeterminateOffset"
            )
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(0.4f)
                    .graphicsLayer {
                        translationX = size.width * (offsetFraction * 2.5f)
                    }
                    .clip(shape)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(startColor.copy(alpha = 0.2f), startColor, endColor)
                        )
                    )
            )
        } else {
            // draw 단계에서만 진행값을 읽어 스프링 애니메이션 중 리컴포지션/레이아웃 방지 (객체 할당 0회)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        val p = animatedProgressState.value
                        if (p > 0f) {
                            val w = size.width * p
                            drawRoundRect(
                                brush = Brush.horizontalGradient(
                                    colors = gradientColors,
                                    startX = 0f,
                                    endX = size.width
                                ),
                                size = Size(w, size.height),
                                cornerRadius = CornerRadius(size.height / 2f)
                            )
                        }
                    }
            )
        }
    }
}
