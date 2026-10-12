package com.pocketshrink.app.core.archive

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.content.ContextCompat
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 🚀 백그라운드 아카이브 압축 보장 포그라운드 서비스
 * 앱이 홈 화면으로 내려가거나 화면이 꺼져도 OS에 의해 작업이 중단되지 않고
 * 끝까지 안정적으로 압축을 완료하도록 보장합니다.
 */
@AndroidEntryPoint
class ArchiveCompressionService : Service() {

    @Inject
    lateinit var notificationHelper: ArchiveNotificationHelper

    @Inject
    lateinit var progressManager: ArchiveProgressManager

    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    companion object {
        const val ACTION_START_COMPRESSION = "com.pocketshrink.app.action.START_COMPRESSION"
        const val ACTION_STOP_COMPRESSION = "com.pocketshrink.app.action.STOP_COMPRESSION"
        const val EXTRA_FOLDER_NAME = "extra_folder_name"
        const val EXTRA_TOTAL_COUNT = "extra_total_count"

        fun start(context: Context, folderName: String, totalCount: Int) {
            val intent = Intent(context, ArchiveCompressionService::class.java).apply {
                action = ACTION_START_COMPRESSION
                putExtra(EXTRA_FOLDER_NAME, folderName)
                putExtra(EXTRA_TOTAL_COUNT, totalCount)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            runCatching {
                context.stopService(Intent(context, ArchiveCompressionService::class.java))
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        observeProgressState()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP_COMPRESSION -> {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            else -> {
                val folderName = intent?.getStringExtra(EXTRA_FOLDER_NAME) ?: "보관소"
                val totalCount = intent?.getIntExtra(EXTRA_TOTAL_COUNT, 1) ?: 1

                val initialNotification = notificationHelper.buildProgressNotification(
                    folderName = folderName,
                    current = 0,
                    total = totalCount,
                    percentage = 0f,
                    currentFileName = "압축 시작 중..."
                )

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(
                        ArchiveNotificationHelper.NOTIFICATION_ID,
                        initialNotification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                    )
                } else {
                    startForeground(ArchiveNotificationHelper.NOTIFICATION_ID, initialNotification)
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun observeProgressState() {
        serviceScope.launch {
            var hasStarted = false
            progressManager.progressState.collect { state ->
                if (state.isCompressing) {
                    hasStarted = true
                } else if (hasStarted) {
                    // 실제로 압축이 시작된 이후에 종료(성공 완료 또는 취소/실패)되었을 때만 서비스 종료
                    if (state.completedArchiveName != null) {
                        stopForeground(STOP_FOREGROUND_DETACH)
                    } else {
                        stopForeground(STOP_FOREGROUND_REMOVE)
                    }
                    stopSelf()
                }
            }
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }
}
