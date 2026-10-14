package com.pocketshrink.app.core.archive

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.pocketshrink.app.MainActivity
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 아카이브 압축 진행 상태 알림 처리를 위한 인터페이스
 */
interface ArchiveNotificationHandler {
    fun updateProgress(
        folderName: String,
        current: Int,
        total: Int,
        percentage: Float,
        currentFileName: String
    )
    fun showCompleted(archiveName: String, savedBytes: Long)
    fun showFailed(archiveName: String, errorMessage: String)
    fun cancel()
}

/**
 * 🔔 아카이브 압축 백그라운드 진행 상황 시스템 알림창(Notification) 관리자
 */
@Singleton
class ArchiveNotificationHelper @Inject constructor(
    @ApplicationContext private val context: Context
) : ArchiveNotificationHandler {

    companion object {
        const val CHANNEL_ID = "pocketshrink_archive_channel"
        const val CHANNEL_NAME = "아카이브 압축 진행 알림"
        const val NOTIFICATION_ID = 202610
    }

    private val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager

    init {
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "사진 아카이브 압축 및 백그라운드 처리 진행 상태를 실시간 표시합니다."
                setShowBadge(false)
                enableVibration(false)
            }
            notificationManager?.createNotificationChannel(channel)
        }
    }

    private fun createContentIntent(): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        return PendingIntent.getActivity(context, 0, intent, flags)
    }

    /**
     * 포그라운드 서비스 및 알림창용 Notification 객체 생성
     */
    fun buildProgressNotification(
        folderName: String,
        current: Int,
        total: Int,
        percentage: Float,
        currentFileName: String
    ): android.app.Notification {
        val pctInt = (percentage * 100).toInt().coerceIn(0, 100)
        val shortFileName = if (currentFileName.isNotBlank()) currentFileName.substringAfterLast('/') else "준비 중..."

        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle("📦 [$folderName] 사진 압축 중 ($current/$total)")
            .setContentText("$pctInt% 완료 · $shortFileName")
            .setProgress(100, pctInt, false)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(createContentIntent())
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    /**
     * 압축 진행 중 실시간 진행률 알림 갱신 (Ongoing / Non-dismissible)
     */
    override fun updateProgress(
        folderName: String,
        current: Int,
        total: Int,
        percentage: Float,
        currentFileName: String
    ) {
        val notification = buildProgressNotification(folderName, current, total, percentage, currentFileName)
        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        }
    }

    /**
     * 압축 완료 알림 표시
     */
    override fun showCompleted(archiveName: String, savedBytes: Long) {
        val formattedSaved = formatBytes(savedBytes)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle("🎉 아카이브 압축 완료")
            .setContentText("[$archiveName] 생성이 완료되어 $formattedSaved 절감되었습니다.")
            .setProgress(0, 0, false)
            .setOngoing(false)
            .setAutoCancel(true)
            .setContentIntent(createContentIntent())
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        }
    }

    /**
     * 압축 실패 알림 표시
     */
    override fun showFailed(archiveName: String, errorMessage: String) {
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_notify_error)
            .setContentTitle("⚠️ 아카이브 압축 실패")
            .setContentText("[$archiveName] 압축 중 오류가 발생했습니다: $errorMessage")
            .setProgress(0, 0, false)
            .setOngoing(false)
            .setAutoCancel(true)
            .setContentIntent(createContentIntent())
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        }
    }

    /**
     * 알림 제거
     */
    override fun cancel() {
        runCatching {
            notificationManager?.cancel(NOTIFICATION_ID)
        }
    }

    private fun formatBytes(bytes: Long): String {
        return when {
            bytes < 1024 -> "$bytes B"
            bytes < 1024 * 1024 -> String.format(java.util.Locale.US, "%.1f KB", bytes / 1024.0)
            bytes < 1024 * 1024 * 1024 -> String.format(java.util.Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
            else -> String.format(java.util.Locale.US, "%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0))
        }
    }
}
