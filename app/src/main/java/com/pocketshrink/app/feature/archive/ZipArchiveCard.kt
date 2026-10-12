package com.pocketshrink.app.feature.archive

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.pocketshrink.app.domain.model.Archive
import com.pocketshrink.app.ui.theme.ArchiveCardShape
import com.pocketshrink.app.ui.theme.CleanMint
import com.pocketshrink.app.ui.theme.DeepAmethyst
import com.pocketshrink.app.ui.theme.PocketColors
import com.pocketshrink.app.ui.theme.PocketShrinkTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 🌟 킬러 기능: 폴더 내 2x2 모자이크 프리뷰 및 ZIP 뱃지 카드
 * 일반 사진들과 명확히 구별되는 아카이브 전용 그리드 컴포넌트입니다.
 */
@Composable
fun ZipArchiveCard(
    archive: Archive,
    previewUris: List<String> = emptyList(),
    onClick: (Archive) -> Unit,
    modifier: Modifier = Modifier
) {
    val dateFormat = remember { SimpleDateFormat("yyyy.MM.dd", Locale.getDefault()) }
    val dateText = remember(archive.createdAtEpochMs) {
        dateFormat.format(Date(archive.createdAtEpochMs))
    }

    val glowBorderBrush = remember {
        Brush.linearGradient(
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
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.5.dp,
                brush = glowBorderBrush,
                shape = ArchiveCardShape
            )
            .clip(ArchiveCardShape)
            .clickable { onClick(archive) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            // 1. 카드 상단: ZIP 전용 뱃지 & 생성 일자
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // ZIP 전용 뱃지
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = DeepAmethyst.copy(alpha = 0.2f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, DeepAmethyst.copy(alpha = 0.5f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.FolderZip,
                            contentDescription = null,
                            tint = DeepAmethyst,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "ZIP ARCHIVE",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = DeepAmethyst
                        )
                    }
                }

                // 생성 일자
                Text(
                    text = dateText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 2. 2x2 모자이크 썸네일 프리뷰 영역
            MosaicPreviewGrid(
                previewUris = previewUris,
                totalItemCount = archive.itemCount,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.25f)
            )

            Spacer(modifier = Modifier.height(10.dp))

            // 3. 아카이브 파일명
            Text(
                text = "📦 ${archive.fileName}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(6.dp))

            // 4. 메타데이터 뱃지 필 (사진 수 · 압축 용량 · 절감률)
            val hasMeaningfulSavings = archive.compressionRatio >= 0.01f && archive.savedBytes > 0
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "📸 ${archive.itemCount}장",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = "💾 ${formatSize(archive.compressedSizeBytes)}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    if (hasMeaningfulSavings) {
                        Text(
                            text = "🎉 ${archive.formattedRatioPercentage} 절감",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = CleanMint
                        )
                    }
                }
            }
        }
    }
}

/**
 * 아카이브 내부 사진 4장 2x2 미니 모자이크 격자
 * 마지막 칸은 잔여 장수 오버레이(+N) 제공
 */
@Composable
private fun MosaicPreviewGrid(
    previewUris: List<String>,
    totalItemCount: Int,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                ThumbnailCell(
                    uri = previewUris.getOrNull(0),
                    modifier = Modifier.weight(1f)
                )
                ThumbnailCell(
                    uri = previewUris.getOrNull(1),
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                ThumbnailCell(
                    uri = previewUris.getOrNull(2),
                    modifier = Modifier.weight(1f)
                )
                // 4번째 셀: 남은 사진 수 카운트 오버레이
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                ) {
                    ThumbnailCell(
                        uri = previewUris.getOrNull(3),
                        modifier = Modifier.fillMaxSize()
                    )
                    if (totalItemCount > 4) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xAA0F172A)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "+${totalItemCount - 3}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThumbnailCell(
    uri: String?,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center
    ) {
        if (!uri.isNullOrBlank()) {
            AsyncImage(
                model = uri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Default.Image,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

private fun formatSize(bytes: Long): String {
    return when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> String.format("%.1f KB", bytes / 1024.0)
        bytes < 1024 * 1024 * 1024 -> String.format("%.1f MB", bytes / (1024.0 * 1024.0))
        else -> String.format("%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0))
    }
}

@Preview
@Composable
private fun ZipArchiveCardPreview() {
    PocketShrinkTheme {
        ZipArchiveCard(
            archive = Archive(
                archiveId = "arc_001",
                fileName = "Jeju_Travel_2026.zip",
                absolutePath = "/storage/emulated/0/Pictures/Jeju_Travel_2026.zip",
                bucketId = "jeju_2026",
                bucketName = "제주도 여행",
                originalTotalSizeBytes = 1_450_000_000L,
                compressedSizeBytes = 420_000_000L,
                compressionRatio = 0.71f,
                itemCount = 142,
                crc32Checksum = 12345678L
            ),
            previewUris = emptyList(),
            onClick = {}
        )
    }
}
