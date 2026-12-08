package com.dslabel.donbangpae.notify

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.dslabel.donbangpae.MainActivity
import com.dslabel.donbangpae.R

/**
 * 무료체험 만료 알림. 채널 하나("무료체험 만료")에 모아 두면 사용자가 앱 설정에서
 * 이 알림만 끌 수 있어서 좋다.
 */
class NotificationHelper(private val context: Context) {

    fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_TRIAL,
                "무료체험 만료 알림",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "무료체험이 끝나기 하루 전에 알려 드립니다."
                enableVibration(true)
            }
            context.getSystemService(NotificationManager::class.java)
                ?.createNotificationChannel(channel)
        }
    }

    fun showTrialEnding(serviceName: String, daysLeft: Int, subscriptionId: String? = null) {
        ensureChannel()
        val open = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_TRIAL_ID, subscriptionId)
        }
        val pending = PendingIntent.getActivity(
            context,
            subscriptionId?.hashCode() ?: PREVIEW_REQUEST_CODE,
            open,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val body = when {
            daysLeft > 1 -> "${daysLeft}일 뒤 무료체험이 끝나고 결제가 시작됩니다."
            daysLeft == 1 -> "내일 무료체험이 끝나고 결제가 시작됩니다."
            daysLeft == 0 -> "오늘 무료체험이 끝나고 결제가 시작됩니다."
            else -> "무료체험이 끝나 결제가 시작되었습니다."
        }
        val notification = NotificationCompat.Builder(context, CHANNEL_TRIAL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("🛡️ $serviceName 무료체험 곧 끝나요")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText("$body\n지금 해지하면 0원. 돈방패가 해지 가이드를 열어 드립니다."))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()
        notifySafely(NOTIFICATION_ID_TRIAL, notification)
    }

    /** 설정 화면의 "알림 미리보기" — 실제로 지금 울리는 알림. */
    fun showPreview(serviceName: String = "넷플릭스") {
        showTrialEnding(serviceName, 1)
    }

    private fun notifySafely(id: Int, notification: android.app.Notification) {
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return
        try {
            manager.notify(id, notification)
        } catch (_: SecurityException) {
            // Android 13+ 에서 알림 권한을 거부한 경우 — 조용히 넘어간다(앱이 죽지는 않게).
        }
    }

    companion object {
        const val CHANNEL_TRIAL = "trial_expiry"
        const val NOTIFICATION_ID_TRIAL = 1001
        private const val PREVIEW_REQUEST_CODE = 9001
    }
}
