package com.pocketshrink.app.feature.archive

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketshrink.app.domain.model.Archive
import com.pocketshrink.app.domain.model.Folder
import com.pocketshrink.app.ui.theme.ActionButtonShape
import com.pocketshrink.app.ui.theme.CleanMint
import com.pocketshrink.app.ui.theme.DeepAmethyst
import com.pocketshrink.app.ui.theme.OceanBlue

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArchiveListScreen(
    archives: List<Archive>,
    totalSavedBytes: Long,
    folders: List<Folder> = emptyList(),
    onArchiveClick: (Archive) -> Unit,
    onNavigateBack: () -> Unit,
    onRestoreArchive: ((Archive, String?) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var selectedRestoreArchive by remember { mutableStateOf<Archive?>(null) }
    var isCustomFolderDialogOpen by remember { mutableStateOf(false) }
    var isExistingFolderPickerOpen by remember { mutableStateOf(false) }
    var customFolderName by remember { mutableStateOf("") }

    val formattedSaved = remember(totalSavedBytes) {
        when {
            totalSavedBytes >= 1024 * 1024 * 1024 -> String.format("%.2f GB", totalSavedBytes / (1024.0 * 1024.0 * 1024.0))
            totalSavedBytes >= 1024 * 1024 -> String.format("%.1f MB", totalSavedBytes / (1024.0 * 1024.0))
            else -> String.format("%d KB", totalSavedBytes / 1024)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "압축 보관함",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val subtitleText = if (totalSavedBytes > 0) {
                            "총 ${archives.size}개 · $formattedSaved 절감"
                        } else {
                            "총 ${archives.size}개 보관 중"
                        }
                        Text(
                            text = subtitleText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "뒤로가기",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
        modifier = modifier
    ) { innerPadding ->
        if (archives.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Archive,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "생성된 압축 보관함이 없습니다",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(archives, key = { it.archiveId }) { archive ->
                    val isBackup = archive.bucketId == "backup_archive" || archive.absolutePath.contains("backup_archive")
                    Surface(
                        onClick = { onArchiveClick(archive) },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .background(DeepAmethyst.copy(alpha = 0.15f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Archive,
                                    contentDescription = null,
                                    tint = DeepAmethyst,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            val isBackup = archive.bucketId == "backup_archive" || archive.absolutePath.contains("backup_archive")
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "${archive.archiveName}.zip",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (isBackup) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f)
                                        ) {
                                            Text(
                                                text = "안전백업",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.error,
                                                fontSize = 10.sp,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(3.dp))

                                val savedRatio = if (archive.originalTotalSizeBytes > 0) {
                                    ((archive.originalTotalSizeBytes - archive.compressedSizeBytes).toDouble() / archive.originalTotalSizeBytes * 100).toInt()
                                } else 0

                                val itemText = if (savedRatio > 0) {
                                    "${archive.photoCount}장 · ${archive.formattedCompressedSize} (절감 $savedRatio%)"
                                } else {
                                    "${archive.photoCount}장 · ${archive.formattedCompressedSize}"
                                }

                                Text(
                                    text = itemText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 12.sp
                                )
                            }

                            if (isBackup) {
                                IconButton(onClick = { selectedRestoreArchive = archive }) {
                                    Icon(
                                        imageVector = Icons.Default.Unarchive,
                                        contentDescription = "압축 풀기",
                                        tint = CleanMint
                                    )
                                }
                            } else {
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // 백업 아카이브 압축 풀기 분기 다이얼로그 (기존 폴더 vs 새 폴더)
    if (selectedRestoreArchive != null && !isCustomFolderDialogOpen && !isExistingFolderPickerOpen) {
        val target = selectedRestoreArchive!!
        AlertDialog(
            onDismissRequest = { selectedRestoreArchive = null },
            title = {
                Text(
                    text = "압축 풀기 옵션",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "[${target.archiveName}.zip]의 압축을 어디에 푸시겠습니까?",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        isExistingFolderPickerOpen = true
                    }
                ) {
                    Text("기존 폴더에 풀기")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        isCustomFolderDialogOpen = true
                    }
                ) {
                    Text("새 폴더(앨범)에 풀기")
                }
            }
        )
    }

    // 🌟 기존 폴더(앨범) 선택 다이얼로그
    if (isExistingFolderPickerOpen && selectedRestoreArchive != null) {
        val target = selectedRestoreArchive!!
        AlertDialog(
            onDismissRequest = { isExistingFolderPickerOpen = false },
            title = {
                Text(
                    text = "압축을 풀 앨범 선택",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                if (folders.isEmpty()) {
                    Text(
                        text = "현재 존재하는 폴더가 없습니다. 기본 폴더로 복원하시겠습니까?",
                        style = MaterialTheme.typography.bodyMedium
                    )
                } else {
                    Column {
                        Text(
                            text = "사진을 복원할 앨범을 선택하세요:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 280.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(folders, key = { it.bucketId }) { folder ->
                                Surface(
                                    onClick = {
                                        val toRestore = selectedRestoreArchive
                                        isExistingFolderPickerOpen = false
                                        selectedRestoreArchive = null
                                        if (toRestore != null) {
                                            onRestoreArchive?.invoke(toRestore, folder.bucketName)
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Folder,
                                            contentDescription = null,
                                            tint = OceanBlue,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = folder.bucketName,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${folder.photoCount}장",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (folders.isEmpty()) {
                    Button(
                        onClick = {
                            val toRestore = selectedRestoreArchive
                            isExistingFolderPickerOpen = false
                            selectedRestoreArchive = null
                            if (toRestore != null) {
                                onRestoreArchive?.invoke(toRestore, null)
                            }
                        },
                        shape = ActionButtonShape
                    ) {
                        Text("기본 복원")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { isExistingFolderPickerOpen = false }) {
                    Text("취소")
                }
            }
        )
    }

    // 새 폴더명 입력 다이얼로그
    if (isCustomFolderDialogOpen && selectedRestoreArchive != null) {
        AlertDialog(
            onDismissRequest = { isCustomFolderDialogOpen = false },
            title = {
                Text(
                    text = "새 앨범 이름 지정",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column {
                    Text(
                        text = "압축을 풀 새 폴더(앨범) 이름을 입력하세요:",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = customFolderName,
                        onValueChange = { customFolderName = it },
                        singleLine = true,
                        placeholder = { Text("예: 복원사진") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val toRestore = selectedRestoreArchive
                        val name = customFolderName.ifBlank { "복원사진" }
                        isCustomFolderDialogOpen = false
                        selectedRestoreArchive = null
                        customFolderName = ""
                        if (toRestore != null) {
                            onRestoreArchive?.invoke(toRestore, name)
                        }
                    },
                    shape = ActionButtonShape
                ) {
                    Text("확인")
                }
            },
            dismissButton = {
                TextButton(onClick = { isCustomFolderDialogOpen = false }) {
                    Text("취소")
                }
            }
        )
    }
}
