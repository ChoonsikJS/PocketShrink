package com.pocketshrink.app.feature.archive

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.RadioButton
import com.pocketshrink.app.core.zip.ZipArchiveNamingUtils
import com.pocketshrink.app.domain.model.Archive
import com.pocketshrink.app.domain.model.Photo
import com.pocketshrink.app.ui.theme.ActionButtonShape
import com.pocketshrink.app.ui.theme.BottomSheetShape
import com.pocketshrink.app.ui.theme.CleanMint
import com.pocketshrink.app.ui.theme.DeepAmethyst
import com.pocketshrink.app.ui.theme.OceanBlue
import com.pocketshrink.app.ui.theme.PocketColors
import com.pocketshrink.app.ui.theme.PocketShrinkTheme
import com.pocketshrink.app.ui.theme.VividCoral
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 압축 프리셋 모드
 */
enum class CompressionPreset(
    val title: String,
    val description: String,
    val estimatedRatio: Float,
    val isRecommended: Boolean = false
) {
    STANDARD_ZIP(
        title = "무손실 원본 보관",
        description = "100% 무손실 원본 보존 · 단일 파일 묶음 정리 (용량 절감 없음)",
        estimatedRatio = 0.0f,
        isRecommended = false
    ),
    SMART_LIGHTWEIGHT(
        title = "스마트 경량화 (Q92)",
        description = "초고화질 Q92 최적화 · 디테일 보존 및 ~89% 대폭 절감",
        estimatedRatio = 0.89f,
        isRecommended = true
    )
}

/**
 * 🌟 킬러 기능: 인폴더 ZIP 압축 설정 모달 바텀시트
 * 예상 절감 용량 실시간 시뮬레이터와 프리셋 선택을 제공합니다.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ZipArchiveBottomSheet(
    selectedPhotos: List<Photo>,
    targetFolderName: String,
    targetFolderPath: String,
    existingArchives: List<Archive> = emptyList(),
    onConfirmArchive: (preset: CompressionPreset, archiveName: String, deleteOriginal: Boolean, mergeArchiveId: String?) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptic = LocalHapticFeedback.current

    val totalOriginalBytes = remember(selectedPhotos) { selectedPhotos.sumOf { it.sizeBytes } }
    val initialArchiveName = remember(targetFolderName) {
        val dateSuffix = SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date())
        val sanitized = targetFolderName.replace(" ", "_").ifBlank { "Archive" }
        "${sanitized}_archive_$dateSuffix.zip"
    }

    var isMergeMode by remember(existingArchives) { mutableStateOf(existingArchives.isNotEmpty()) }
    var selectedMergeArchive by remember(existingArchives) { mutableStateOf(existingArchives.firstOrNull()) }

    val defaultBranchName = remember(targetFolderName, existingArchives) {
        val existingNames = existingArchives.map { it.fileName }
        val baseName = existingArchives.firstOrNull()?.fileName ?: initialArchiveName
        ZipArchiveNamingUtils.generateNumberedArchiveName(baseName, existingNames)
    }

    var selectedPreset by remember { mutableStateOf(CompressionPreset.SMART_LIGHTWEIGHT) }
    var archiveName by remember(isMergeMode, selectedMergeArchive) {
        mutableStateOf(if (isMergeMode && selectedMergeArchive != null) selectedMergeArchive!!.fileName else defaultBranchName)
    }
    var deleteOriginals by remember { mutableStateOf(true) }

    val estimatedSavedBytes = (totalOriginalBytes * selectedPreset.estimatedRatio).toLong()
    val estimatedCompressedBytes = (totalOriginalBytes - estimatedSavedBytes).coerceAtLeast(0L)

    fun formatBytes(bytes: Long): String {
        return when {
            bytes < 1024 -> "$bytes B"
            bytes < 1024 * 1024 -> String.format("%.1f KB", bytes / 1024.0)
            bytes < 1024 * 1024 * 1024 -> String.format("%.2f MB", bytes / (1024.0 * 1024.0))
            else -> String.format("%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0))
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = BottomSheetShape,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // 1. 헤더 영역
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(DeepAmethyst.copy(alpha = 0.2f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Archive,
                            contentDescription = null,
                            tint = DeepAmethyst,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "📦 폴더 내 압축 아카이브 생성",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                IconButton(onClick = onDismiss) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "닫기")
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 대상 폴더 및 선택 장수 안내 바
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "대상 폴더: $targetFolderPath",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "선택된 사진: 총 ${selectedPhotos.size}장 (${formatBytes(totalOriginalBytes)})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 기존 아카이브 감지 시 병합 vs 신규 분기 선택 카드
            if (existingArchives.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = OceanBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "기존 아카이브 발견 (${existingArchives.size}개)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // 옵션 1: 기존 아카이브 병합
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isMergeMode) DeepAmethyst.copy(alpha = 0.15f) else Color.Transparent,
                            border = BorderStroke(
                                width = if (isMergeMode) 1.5.dp else 1.dp,
                                color = if (isMergeMode) DeepAmethyst else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    isMergeMode = true
                                    archiveName = selectedMergeArchive?.fileName ?: initialArchiveName
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = isMergeMode,
                                    onClick = {
                                        isMergeMode = true
                                        archiveName = selectedMergeArchive?.fileName ?: initialArchiveName
                                    }
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "기존 아카이브에 병합 (추천)",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "기존 압축 사진을 유지하면서 새 사진을 추가합니다.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    selectedMergeArchive?.let { arc ->
                                        Text(
                                            text = "대상: ${arc.fileName} (${arc.itemCount}장 보관 중)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CleanMint,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // 옵션 2: 새 아카이브 개별 생성 (분기)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (!isMergeMode) DeepAmethyst.copy(alpha = 0.15f) else Color.Transparent,
                            border = BorderStroke(
                                width = if (!isMergeMode) 1.5.dp else 1.dp,
                                color = if (!isMergeMode) DeepAmethyst else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    isMergeMode = false
                                    archiveName = defaultBranchName
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = !isMergeMode,
                                    onClick = {
                                        isMergeMode = false
                                        archiveName = defaultBranchName
                                    }
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "새 아카이브로 개별 생성",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "기존과 별도로 '$defaultBranchName'을 생성합니다.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 1. [아카이브 파일명 입력]
            Text(
                text = if (isMergeMode) "병합 대상 아카이브" else "아카이브 파일명",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(6.dp))

            OutlinedTextField(
                value = archiveName,
                onValueChange = { if (!isMergeMode) archiveName = it },
                enabled = !isMergeMode,
                singleLine = true,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = null,
                        tint = if (isMergeMode) MaterialTheme.colorScheme.onSurfaceVariant else DeepAmethyst
                    )
                },
                supportingText = if (isMergeMode) {
                    { Text("기존 아카이브에 사진들이 안전하게 추가 병합됩니다.", color = CleanMint) }
                } else null,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    focusedBorderColor = DeepAmethyst,
                    unfocusedBorderColor = Color.Transparent
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 2. [압축 프리셋 선택]
            Text(
                text = "압축 프리셋 선택",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CompressionPreset.entries.forEach { preset ->
                    val isSelected = preset == selectedPreset
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) DeepAmethyst.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant,
                        border = androidx.compose.foundation.BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) DeepAmethyst else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedPreset = preset
                            }
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = preset.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) DeepAmethyst else MaterialTheme.colorScheme.onSurface
                                )
                                if (preset.isRecommended) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = CleanMint.copy(alpha = 0.2f)
                                    ) {
                                        Text(
                                            text = "추천",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CleanMint,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = preset.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 투명한 품질/손실 안내 캡션
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = if (selectedPreset == CompressionPreset.SMART_LIGHTWEIGHT) DeepAmethyst else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (selectedPreset == CompressionPreset.SMART_LIGHTWEIGHT) {
                            "※ 스마트 경량화는 시각적 디테일을 보존하는 미세 손실 압축입니다. 100% 비트 원본 보관이 필요할 땐 '무손실 원본 보관'을 선택하세요."
                        } else {
                            "※ 사진(JPG/PNG)은 이미 압축된 파일이므로 무손실 ZIP 보관 시 파일 용량이 거의 줄어들지 않습니다."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 3. [안전 옵션: 원본 사진 처리]
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "압축 완료 후 원본 사진 안전 휴지통 이동",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "권장: 즉시 실질 저장 공간이 확보됩니다.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Switch(
                            checked = deleteOriginals,
                            onCheckedChange = { deleteOriginals = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = CleanMint
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = null,
                            tint = CleanMint,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "CRC32 체크섬 무결성 검증 완료 후에만 안전하게 이동됩니다.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // 4. 메인 압축 실행 CTA 버튼 (용량 절감액 결합)
            Button(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    val mergeId = if (isMergeMode) selectedMergeArchive?.archiveId else null
                    onConfirmArchive(selectedPreset, archiveName, deleteOriginals, mergeId)
                },
                shape = ActionButtonShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Transparent
                ),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                PocketColors.ZipGradientStart,
                                PocketColors.ZipGradientEnd
                            )
                        ),
                        ActionButtonShape
                    )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Archive,
                        contentDescription = null,
                        tint = Color.White
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    val ctaText = when {
                        isMergeMode -> "📦 기존 아카이브에 병합하고 보관하기"
                        selectedPreset == CompressionPreset.STANDARD_ZIP || estimatedSavedBytes <= 0L -> "📦 원본 100% 무손실 보관하기"
                        else -> "📦 압축 시 ${formatBytes(estimatedSavedBytes)} 절감하고 보관하기"
                    }
                    Text(
                        text = ctaText,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Preview
@Composable
private fun ZipArchiveBottomSheetPreview() {
    PocketShrinkTheme {
        ZipArchiveBottomSheet(
            selectedPhotos = emptyList(),
            targetFolderName = "제주도 여행 2026",
            targetFolderPath = "/DCIM/Camera/제주도여행_2026",
            onConfirmArchive = { _, _, _, _ -> },
            onDismiss = {}
        )
    }
}
