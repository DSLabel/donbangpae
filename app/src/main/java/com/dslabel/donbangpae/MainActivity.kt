package com.dslabel.donbangpae

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import com.dslabel.donbangpae.notify.NotificationHelper
import com.dslabel.donbangpae.ui.DonbangpaeRoot

class MainActivity : ComponentActivity() {

    private val viewModel: DonbangpaeViewModel by viewModels()

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* 거부해도 앱은 그대로 동작 */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        NotificationHelper(this).ensureChannel()
        askNotificationPermission()
        setContent {
            DonbangpaeRoot(viewModel)
        }
    }

    /** Android 13+ 는 알림 권한을 따로 받아야 예약 알림이 도착한다. */
    private fun askNotificationPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) return
        notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    companion object {
        const val EXTRA_OPEN_TRIAL_ID = "extra_open_trial_id"
    }
}
