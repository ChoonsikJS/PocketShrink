package com.pocketshrink.app.feature.common

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * PocketShrink의 시그니처 '슈링크 프레임(Shrink Frame)' 심볼
 *
 * 세라믹 무광 회백색(#F4F4F6)의 폴라로이드 사진 프레임 형상으로,
 * 좌우 중앙 허리 라인이 안쪽으로 부드럽게 조여진(Shrink) 미니멀 아이덴티티 심볼.
 */
@Composable
fun ShrinkFrameSymbol(
    modifier: Modifier = Modifier,
    size: Dp = 100.dp,
    color: Color = Color(0xFFF4F4F6),
    strokeWidthDp: Dp = 8.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = size.toPx()
        val h = size.toPx()
        val stroke = strokeWidthDp.toPx()
        val pinch = w * 0.08f // 좌우 허리가 안쪽으로 조여지는 깊이

        val path = Path().apply {
            // 외곽 프레임: 상단 좌측 둥근 모서리부터 시작
            val corner = w * 0.12f
            moveTo(corner, 0f)
            // 상단 테두리
            lineTo(w - corner, 0f)
            quadraticBezierTo(w, 0f, w, corner)

            // 우측면: 허리 라인에서 안쪽으로 조여짐
            cubicTo(
                w, h * 0.25f,
                w - pinch, h * 0.4f,
                w - pinch, h * 0.5f
            )
            cubicTo(
                w - pinch, h * 0.6f,
                w, h * 0.75f,
                w, h - corner
            )
            quadraticBezierTo(w, h, w - corner, h)

            // 하단 테두리
            lineTo(corner, h)
            quadraticBezierTo(0f, h, 0f, h - corner)

            // 좌측면: 허리 라인에서 안쪽으로 조여짐
            cubicTo(
                0f, h * 0.75f,
                pinch, h * 0.6f,
                pinch, h * 0.5f
            )
            cubicTo(
                pinch, h * 0.4f,
                0f, h * 0.25f,
                0f, corner
            )
            quadraticBezierTo(0f, 0f, corner, 0f)
            close()
        }

        // 외곽선 렌더링
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = stroke)
        )

        // 내부 사진 영역 렌더링 (폴라로이드 스타일: 상단에 사각형 윈도우)
        val innerMarginH = w * 0.24f
        val innerMarginTop = h * 0.20f
        val innerWidth = w - (innerMarginH * 2)
        val innerHeight = h * 0.42f
        val innerCorner = CornerRadius(innerWidth * 0.15f)

        drawRoundRect(
            color = color,
            topLeft = Offset(innerMarginH, innerMarginTop),
            size = Size(innerWidth, innerHeight),
            cornerRadius = innerCorner,
            style = Fill
        )

        // 하단 미니 액센트 바 (세라믹 도트)
        val dotRadius = stroke * 0.8f
        drawCircle(
            color = color.copy(alpha = 0.8f),
            radius = dotRadius,
            center = Offset(w * 0.5f, h * 0.78f)
        )
    }
}
