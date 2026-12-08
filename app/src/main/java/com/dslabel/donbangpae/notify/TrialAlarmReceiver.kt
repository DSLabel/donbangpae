package com.dslabel.donbangpae.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** 예약된 시각에 울리는 무료체험 만료 알림. */
class TrialAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val name = intent.getStringExtra(TrialAlarmScheduler.EXTRA_SERVICE_NAME) ?: "구독 서비스"
        val id = intent.getStringExtra(TrialAlarmScheduler.EXTRA_SUBSCRIPTION_ID)
        val daysLeft = intent.getIntExtra(TrialAlarmScheduler.EXTRA_DAYS_LEFT, 1)
        NotificationHelper(context).showTrialEnding(name, daysLeft, id)
    }
}

/** 재부팅하면 AlarmManager 예약이 사라진다. 부팅 직후 다시 걸어 준다. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            TrialAlarmScheduler(context).rescheduleAll()
        }
    }
}
