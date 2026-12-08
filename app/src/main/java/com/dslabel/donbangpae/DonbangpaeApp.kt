package com.dslabel.donbangpae

import android.app.Application
import com.dslabel.donbangpae.notify.NotificationHelper

class DonbangpaeApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // 앱이 처음 뜰 때 알림 채널을 만들어 둔다(예약 알림이 채널 없이 오면 조용히 사라진다).
        NotificationHelper(this).ensureChannel()
    }
}
