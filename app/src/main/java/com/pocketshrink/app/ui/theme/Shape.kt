package com.pocketshrink.app.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

// ==========================================
// Material 3 Base Shapes
// ==========================================
val PocketShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

// ==========================================
// Component-Specific Shape Tokens
// ==========================================
val SwipeCardShape = RoundedCornerShape(20.dp)
val BottomSheetShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
val ArchiveCardShape = RoundedCornerShape(18.dp)
val FolderCardShape = RoundedCornerShape(16.dp)
val ActionButtonShape = RoundedCornerShape(14.dp)
val TagChipShape = RoundedCornerShape(10.dp)
val UndoPillShape = CircleShape
