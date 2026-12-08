package com.dslabel.donbangpae.notify

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.dslabel.donbangpae.data.Subscription
import com.dslabel.donbangpae.data.SubscriptionStatus
import com.dslabel.donbangpae.data.SubscriptionStore
import com.dslabel.donbangpae.data.TrialCalculator
import java.time.LocalDate
import java.time.ZoneId

/**
 * 무료체험 만료 **24시간 전** 알림을 AlarmManager 에 예약한다.
 *
 * · Android 12+ 에서 정확 알람 권한이 없으면 "대략 알람"으로 내려서라도 잡는다(알림을 놓치는 것보다 낫다).
 * · 기기를 재부팅하면 알람이 사라지므로 [BootReceiver] 가 다시 예약한다.
 */
class TrialAlarmScheduler(private val context: Context) {

    fun schedule(sub: Subscription): Boolean {
        val endEpochDay = sub.trialEndEpochDay ?: return false
        if (sub.status != SubscriptionStatus.TRIAL) return false
        val endDate = LocalDate.ofEpochDay(endEpochDay)
        val trigger = TrialCalculator.alarmAt(endDate, ZoneId.systemDefault()) ?: return false

        val manager = context.getSystemService(AlarmManager::class.java) ?: return false
        val pending = pendingIntent(sub.id, sub.name, daysLeft = TrialCalculator.daysLeft(endDate, LocalDate.now()))

        return try {
            val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || manager.canScheduleExactAlarms()
            if (canExact) {
                manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger.toInstant().toEpochMilli(), pending)
            } else {
                manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger.toInstant().toEpochMilli(), pending)
            }
            Log.i(TAG, "무료체험 알림 예약: ${sub.name} → $trigger")
            true
        } catch (e: SecurityException) {
            Log.w(TAG, "정확 알람 권한 없음, 대략 알람으로 재시도", e)
            runCatching {
                manager.set(AlarmManager.RTC_WAKEUP, trigger.toInstant().toEpochMilli(), pending)
                true
            }.getOrDefault(false)
        }
    }

    fun cancel(subscriptionId: String) {
        val manager = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, TrialAlarmReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            context,
            subscriptionId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        manager.cancel(pending)
    }

    /** 재부팅·앱 업데이트 뒤 남아 있는 모든 무료체험을 다시 예약한다. */
    fun rescheduleAll() {
        val store = SubscriptionStore(context)
        store.loadSubscriptions()
            .filter { it.status == SubscriptionStatus.TRIAL }
            .forEach { schedule(it) }
    }

    private fun pendingIntent(subscriptionId: String, serviceName: String, daysLeft: Int): PendingIntent {
        val intent = Intent(context, TrialAlarmReceiver::class.java).apply {
            putExtra(EXTRA_SERVICE_NAME, serviceName)
            putExtra(EXTRA_SUBSCRIPTION_ID, subscriptionId)
            putExtra(EXTRA_DAYS_LEFT, daysLeft)
        }
        return PendingIntent.getBroadcast(
            context,
            subscriptionId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        private const val TAG = "TrialAlarmScheduler"
        const val EXTRA_SERVICE_NAME = "extra_service_name"
        const val EXTRA_SUBSCRIPTION_ID = "extra_subscription_id"
        const val EXTRA_DAYS_LEFT = "extra_days_left"
    }
}
