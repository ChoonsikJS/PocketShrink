package com.pocketshrink.app.feature.common

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp

/**
 * Sprint 3.1 브랜드 아이덴티티: 0.6초 스프링 팝 로딩 화면 (FEAT-306)
 *
 * 불필요한 텍스트를 완전히 배제한 퓨어 블랙 배경과
 * 세라믹 무광 회백색 슈링크 프레임의 쫀득한 0.6초 펄스 모션.
 */
@Composable
fun PocketShrinkLoadingScreen(
    modifier: Modifier = Modifier,
    onFinished: (() -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current
    val scale = remember { Animatable(1.0f) }

    LaunchedEffect(Unit) {
        // Phase 1: 0ms -> 240ms 안쪽으로 수축 (1.0f -> 0.86f)
        scale.animateTo(
            targetValue = 0.86f,
            animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing)
        )
        // 수축 지점에서 가벼운 햅틱 틱
        runCatching {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }

        // Phase 2: 240ms -> 600ms 스프링 바운스 후 1.0f 안착
        scale.animateTo(
            targetValue = 1.0f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessLow
            )
        )

        onFinished?.invoke()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        ShrinkFrameSymbol(
            modifier = Modifier.scale(scale.value),
            size = 110.dp,
            color = Color(0xFFF4F4F6),
            strokeWidthDp = 7.dp
        )
    }
}
