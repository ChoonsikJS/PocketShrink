package com.pocketshrink.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import com.pocketshrink.app.navigation.PocketShrinkNavHost
import com.pocketshrink.app.ui.theme.PocketShrinkTheme
import dagger.hilt.android.AndroidEntryPoint

import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.Settings

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @javax.inject.Inject
    lateinit var archiveProgressManager: com.pocketshrink.app.core.archive.ArchiveProgressManager

    @javax.inject.Inject
    lateinit var archiveRepository: com.pocketshrink.app.domain.repository.ArchiveRepository

    private val hasStoragePermission = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        hasStoragePermission.value = checkRequiredStoragePermissions()

        setContent {
            PocketShrinkTheme {
                val permissionGranted by hasStoragePermission

                val permissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestMultiplePermissions()
                ) {
                    hasStoragePermission.value = checkRequiredStoragePermissions()
                }

                var showAllFilesRationale by remember {
                    mutableStateOf(
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && !Environment.isExternalStorageManager()
                    )
                }

                LaunchedEffect(Unit) {
                    val missing = getMissingPermissions()
                    if (missing.isNotEmpty()) {
                        permissionLauncher.launch(missing)
                    }
                }

                if (showAllFilesRationale) {
                    androidx.compose.material3.AlertDialog(
                        onDismissRequest = { showAllFilesRationale = false },
                        title = {
                            androidx.compose.material3.Text(
                                text = "저장소 권한 안내",
                                style = androidx.compose.material3.MaterialTheme.typography.titleLarge
                            )
                        },
                        text = {
                            androidx.compose.material3.Text(
                                text = "PocketShrink는 대용량 사진 압축(ZIP), 폴더 정리 및 전용 보관함 이동 기능을 안전하게 처리하기 위해 '모든 파일에 대한 접근 권한'이 필요합니다.\n\n안내된 설정 화면에서 권한을 허용해 주세요.",
                                style = androidx.compose.material3.MaterialTheme.typography.bodyMedium
                            )
                        },
                        confirmButton = {
                            androidx.compose.material3.Button(
                                onClick = {
                                    showAllFilesRationale = false
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                        runCatching {
                                            val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                                                data = Uri.parse("package:$packageName")
                                            }
                                            startActivity(intent)
                                        }
                                    }
                                }
                            ) {
                                androidx.compose.material3.Text("설정으로 이동")
                            }
                        },
                        dismissButton = {
                            androidx.compose.material3.TextButton(
                                onClick = { showAllFilesRationale = false }
                            ) {
                                androidx.compose.material3.Text("나중에 하기")
                            }
                        }
                    )
                }

                var showSplash by remember { mutableStateOf(true) }

                Surface(
                    modifier = Modifier.fillMaxSize()
                ) {
                    androidx.compose.runtime.key(permissionGranted) {
                        PocketShrinkNavHost(archiveProgressManager = archiveProgressManager)
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = showSplash,
                        exit = androidx.compose.animation.fadeOut(
                            animationSpec = androidx.compose.animation.core.tween(250)
                        )
                    ) {
                        com.pocketshrink.app.feature.common.PocketShrinkLoadingScreen(
                            onFinished = { showSplash = false }
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val granted = checkRequiredStoragePermissions()
        hasStoragePermission.value = granted
        if (granted) {
            lifecycleScope.launch(Dispatchers.IO) {
                runCatching {
                    archiveRepository.syncArchives()
                }
            }
        }
    }

    private fun checkRequiredStoragePermissions(): Boolean {
        val permissions = getRequiredPermissions()
        val hasMediaPermission = permissions.any { permission ->
            ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED
        }

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            hasMediaPermission || Environment.isExternalStorageManager()
        } else {
            hasMediaPermission
        }
    }

    private fun getMissingPermissions(): Array<String> {
        val missing = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                missing.add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val hasImages = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED
            val hasSelected = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) == PackageManager.PERMISSION_GRANTED
            if (!hasImages && !hasSelected) {
                missing.add(Manifest.permission.READ_MEDIA_IMAGES)
                missing.add(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_IMAGES) != PackageManager.PERMISSION_GRANTED) {
                missing.add(Manifest.permission.READ_MEDIA_IMAGES)
            }
        } else {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                missing.add(Manifest.permission.READ_EXTERNAL_STORAGE)
            }
        }
        return missing.toTypedArray()
    }

    private fun getRequiredPermissions(): Array<String> {
        return when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> {
                arrayOf(
                    Manifest.permission.READ_MEDIA_IMAGES,
                    Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
                    Manifest.permission.POST_NOTIFICATIONS
                )
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
                arrayOf(
                    Manifest.permission.READ_MEDIA_IMAGES,
                    Manifest.permission.POST_NOTIFICATIONS
                )
            }
            else -> {
                arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
            }
        }
    }
}
