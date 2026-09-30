package com.pocketshrink.app.feature.folder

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.automirrored.filled.DriveFileMove
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketshrink.app.domain.model.Folder
import com.pocketshrink.app.ui.theme.ActionButtonShape
import com.pocketshrink.app.ui.theme.BottomSheetShape
import com.pocketshrink.app.ui.theme.CleanMint
import com.pocketshrink.app.ui.theme.DeepAmethyst
import com.pocketshrink.app.ui.theme.OceanBlue
import com.pocketshrink.app.ui.theme.VividCoral

/**
 * 📁 폴더 길게 누름(Long-Press) 컨텍스트 메뉴 바텀시트
 * 5가지 옵션 제공:
 * 1. 스와이프: 이 폴더 안의 사진만 전체 정리 모드로 스와이프
 * 2. 삭제: 폴더 및 내부 사진 삭제
 * 3. 압축: 폴더 전체 사진 ZIP 아카이브 생성
 * 4. 상세정보: 폴더 경로, 사진 수, 총 용량
 * 5. 이동: 다른 대상 폴더 선택 후 [폴더 째로 이동] vs [사진 전부 이동 후 폴더 삭제] 선택
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FolderContextMenuBottomSheet(
    folder: Folder,
    allFolders: List<Folder>,
    onSwipeCleanup: (Folder) -> Unit,
    onDeleteFolder: (Folder) -> Unit,
    onCompressFolder: (Folder) -> Unit,
    onMoveFolderSubfolder: (source: Folder, target: Folder) -> Unit,
    onMergeFolderPhotos: (source: Folder, target: Folder) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var showDetailsDialog by remember { mutableStateOf(false) }
    var showTargetFolderPicker by remember { mutableStateOf(false) }
    var selectedTargetFolder by remember { mutableStateOf<Folder?>(null) }
    var showMoveOptionDialog by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = BottomSheetShape,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            // 헤더: 폴더명 및 기본 요약
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = OceanBlue.copy(alpha = 0.15f),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Folder,
                                    contentDescription = null,
                                    tint = OceanBlue,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = folder.bucketName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${folder.photoCount}장 · ${folder.formattedTotalSize}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                IconButton(onClick = onDismiss) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "닫기")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 1. 스와이프
            FolderMenuItem(
                icon = Icons.Default.Style,
                iconTint = OceanBlue,
                title = "스와이프 정리",
                description = "이 폴더 안의 사진만 틴더식 카드로 정리",
                onClick = {
                    onDismiss()
                    onSwipeCleanup(folder)
                }
            )

            // 2. 압축
            FolderMenuItem(
                icon = Icons.Default.FolderZip,
                iconTint = CleanMint,
                title = "폴더 압축 (.zip)",
                description = "사진들을 압축 파일로 변환하여 기기 용량 절감",
                onClick = {
                    onDismiss()
                    onCompressFolder(folder)
                }
            )

            // 3. 이동
            FolderMenuItem(
                icon = Icons.AutoMirrored.Filled.DriveFileMove,
                iconTint = DeepAmethyst,
                title = "폴더 이동",
                description = "다른 폴더 안으로 이동하거나 사진들을 병합",
                onClick = {
                    showTargetFolderPicker = true
                }
            )

            // 4. 상세정보
            FolderMenuItem(
                icon = Icons.Default.Info,
                iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                title = "상세 정보",
                description = "저장 경로, 사진 수, 총 용량 확인",
                onClick = {
                    showDetailsDialog = true
                }
            )

            // 5. 삭제
            FolderMenuItem(
                icon = Icons.Default.Delete,
                iconTint = VividCoral,
                title = "폴더 삭제",
                description = "폴더와 내부 모든 사진을 완전히 삭제",
                isDestructive = true,
                onClick = {
                    showDeleteConfirmDialog = true
                }
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    // 🔴 1. 삭제 확인 다이얼로그
    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = {
                Text(
                    text = "폴더 삭제",
                    fontWeight = FontWeight.Bold,
                    color = VividCoral
                )
            },
            text = {
                Text("'${folder.bucketName}' 폴더와 폴더 안의 사진 ${folder.photoCount}장이 기기에서 완전히 삭제됩니다.\n계속하시겠습니까?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirmDialog = false
                        onDismiss()
                        onDeleteFolder(folder)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VividCoral,
                        contentColor = Color.White
                    )
                ) {
                    Text("삭제")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text("취소")
                }
            }
        )
    }

    // ℹ️ 2. 상세정보 다이얼로그
    if (showDetailsDialog) {
        AlertDialog(
            onDismissRequest = { showDetailsDialog = false },
            title = {
                Text(
                    text = "폴더 상세정보",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DetailRow("폴더명", folder.bucketName)
                    DetailRow("상대 경로", folder.relativePath)
                    DetailRow("포함된 사진", "${folder.photoCount}장")
                    DetailRow("총 용량", folder.formattedTotalSize)
                    DetailRow("카테고리", folder.customCategoryTag?.name ?: "없음")
                }
            },
            confirmButton = {
                Button(onClick = { showDetailsDialog = false }) {
                    Text("확인")
                }
            }
        )
    }

    // 📂 3. 이동 대상 폴더 선택 바텀시트
    if (showTargetFolderPicker) {
        val targetOptions = allFolders.filter { it.bucketId != folder.bucketId }

        ModalBottomSheet(
            onDismissRequest = { showTargetFolderPicker = false },
            shape = BottomSheetShape,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "이동할 대상 폴더 선택",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(12.dp))

                if (targetOptions.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "이동할 수 있는 다른 폴더가 없습니다.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(targetOptions, key = { it.bucketId }) { target ->
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surface
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedTargetFolder = target
                                        showTargetFolderPicker = false
                                        showMoveOptionDialog = true
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Folder,
                                            contentDescription = null,
                                            tint = OceanBlue,
                                            modifier = Modifier.size(24.dp)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = target.bucketName,
                                                style = MaterialTheme.typography.bodyLarge,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = "${target.photoCount}장 · ${target.formattedTotalSize}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }

    // 🔀 4. 이동 방식 선택 다이얼로그 (A. 폴더 째로 이동 vs B. 사진 전부 이동 후 폴더 삭제)
    if (showMoveOptionDialog && selectedTargetFolder != null) {
        val target = selectedTargetFolder!!
        AlertDialog(
            onDismissRequest = { showMoveOptionDialog = false },
            title = {
                Text(
                    text = "이동 방식 선택",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "'${folder.bucketName}' 폴더를 '${target.bucketName}' 폴더로 이동하는 방법을 선택하세요.",
                        style = MaterialTheme.typography.bodyMedium
                    )

                    // 옵션 A: 폴더 째로 이동
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showMoveOptionDialog = false
                                onDismiss()
                                onMoveFolderSubfolder(folder, target)
                            }
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "📁 1. 폴더 째로 이동 (하위 폴더)",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodyLarge,
                                color = OceanBlue
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "'${target.bucketName}/${folder.bucketName}' 경로로 폴더 구조를 유지하여 이동합니다.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // 옵션 B: 사진 전부 이동 후 폴더 삭제
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showMoveOptionDialog = false
                                onDismiss()
                                onMergeFolderPhotos(folder, target)
                            }
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "🔀 2. 사진 전부 이동 후 폴더 삭제 (병합)",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodyLarge,
                                color = CleanMint
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "내부 사진 ${folder.photoCount}장을 '${target.bucketName}' 폴더로 모두 옮기고 기존 '${folder.bucketName}' 폴더는 삭제합니다.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showMoveOptionDialog = false }) {
                    Text("취소")
                }
            }
        )
    }
}

@Composable
private fun FolderMenuItem(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    description: String,
    isDestructive: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = Color.Transparent,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = iconTint.copy(alpha = 0.12f),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isDestructive) VividCoral else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}
