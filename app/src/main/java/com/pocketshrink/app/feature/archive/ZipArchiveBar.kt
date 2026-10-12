package com.pocketshrink.app.feature.archive

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketshrink.app.domain.model.Archive
import com.pocketshrink.app.ui.theme.ArchiveCardShape
import com.pocketshrink.app.ui.theme.CleanMint
import com.pocketshrink.app.ui.theme.DeepAmethyst
import com.pocketshrink.app.ui.theme.PocketShrinkTheme
import java.text.DecimalFormat

/**
 * 🌟 B안 디자인: 절감률 게이지 강조형 ZIP 아카이브 바 (Bar) 컴포넌트
 * 불필요한 이모지(📸, 💾, 🎉 등)를 모두 제거하고 '📦' 박스 이모지만 유지한 세련된 바 형태입니다.
 */
@Composable
fun ZipArchiveBar(
    archive: Archive,
    onClick: (Archive) -> Unit,
    modifier: Modifier = Modifier
) {
    val hasMeaningfulSavings = archive.compressionRatio >= 0.01f && archive.savedBytes > 0
    val progressFraction = remember(archive.compressionRatio) {
        archive.compressionRatio.coerceIn(0f, 1f)
    }

    val gradientBrush = remember {
        Brush.horizontalGradient(
            colors = listOf(
                DeepAmethyst,
                CleanMint
            )
        )
    }

    Card(
        shape = ArchiveCardShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(ArchiveCardShape)
            .clickable { onClick(archive) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            // 1. 상단 라인: 📦 파일명 + 절감률 뱃지 (유의미한 절감 시에만 뱃지 노출)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "📦 ${archive.fileName}",
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )

                if (hasMeaningfulSavings) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = CleanMint.copy(alpha = 0.15f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, CleanMint.copy(alpha = 0.4f)),
                        modifier = Modifier.padding(start = 8.dp)
                    ) {
                        Text(
                            text = "${archive.formattedRatioPercentage} 절감",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = CleanMint,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // 2. 중간 라인: 수평 그라디언트 절감 게이지 바 (유의미한 절감 시에만 노출)
            if (hasMeaningfulSavings) {
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(MaterialTheme.colorScheme.surface)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progressFraction)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(3.dp))
                            .background(gradientBrush)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
            } else {
                Spacer(modifier = Modifier.height(8.dp))
            }

            // 3. 하단 라인: 보관 장수 + 압축/원본 용량
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${archive.itemCount}장 보관",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                val sizeText = if (hasMeaningfulSavings) {
                    "${formatBarSize(archive.compressedSizeBytes)} (원본 ${formatBarSize(archive.originalTotalSizeBytes)})"
                } else {
                    formatBarSize(archive.compressedSizeBytes)
                }

                Text(
                    text = sizeText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun formatBarSize(bytes: Long): String {
    if (bytes <= 0) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB")
    var digitGroups = (Math.log10(bytes.toDouble()) / Math.log10(1024.0)).toInt()
    if (digitGroups >= units.size) digitGroups = units.size - 1
    val format = DecimalFormat("#,##0.#")
    return "${format.format(bytes / Math.pow(1024.0, digitGroups.toDouble()))} ${units[digitGroups]}"
}

@Preview(showBackground = true)
@Composable
private fun ZipArchiveBarPreview() {
    PocketShrinkTheme(darkTheme = true) {
        Box(modifier = Modifier.padding(16.dp)) {
            ZipArchiveBar(
                archive = Archive(
                    archiveId = "arc_1",
                    fileName = "제주도_2026_아카이브.zip",
                    absolutePath = "/storage/emulated/0/Pictures/제주도여행/제주도_2026_아카이브.zip",
                    bucketId = "jeju_2026",
                    bucketName = "제주도 여행",
                    originalTotalSizeBytes = 380_000_000L,
                    compressedSizeBytes = 145_200_000L,
                    compressionRatio = 0.62f,
                    itemCount = 42,
                    crc32Checksum = 12345678L,
                    createdAtEpochMs = System.currentTimeMillis()
                ),
                onClick = {}
            )
        }
    }
}
