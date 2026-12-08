package com.dslabel.donbangpae.ui

import android.content.Intent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dslabel.donbangpae.DonbangpaeViewModel
import kotlinx.coroutines.launch

private data class TabItem(val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)

private val tabs = listOf(
    TabItem("홈", Icons.Filled.Home),
    TabItem("구독", Icons.Filled.List),
    TabItem("문자", Icons.Filled.Email),
    TabItem("무료체험", Icons.Filled.Notifications),
    TabItem("절약", Icons.Filled.Star)
)

@Composable
fun DonbangpaeRoot(vm: DonbangpaeViewModel) {
    val subs by vm.subscriptions.collectAsStateWithLifecycle()
    val bigFont by vm.bigFont.collectAsStateWithLifecycle()
    val phoneBill by vm.phoneBill.collectAsStateWithLifecycle()
    val plan by vm.plan.collectAsStateWithLifecycle()
    val completedActions by vm.completedActions.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val toast: (String) -> Unit = { message ->
        scope.launch { snackbarHostState.showSnackbar(message) }
    }
    val share = {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, vm.shareSummary())
        }
        runCatching { context.startActivity(Intent.createChooser(intent, "성적표 공유")) }
            .onFailure { toast("공유할 앱을 찾지 못했습니다") }
        Unit
    }

    DonbangpaeTheme(bigFont = bigFont) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    tabs.forEachIndexed { index, item ->
                        NavigationBarItem(
                            selected = tab == index,
                            onClick = { tab = index },
                            icon = { Icon(item.icon, contentDescription = item.label) },
                            label = { Text(item.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                            )
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(Modifier.padding(innerPadding)) {
                when (tab) {
                    0 -> HomeScreen(
                        subs = subs,
                        plan = plan,
                        completedActions = completedActions,
                        onNavigate = { tab = it },
                        onShare = share,
                        toast = toast
                    )
                    1 -> SubscriptionScreen(vm, subs, toast)
                    2 -> PasteScreen(vm, toast, onDone = { tab = 1 })
                    3 -> TrialScreen(vm, subs, plan, toast, onOpenPlans = { tab = 4 })
                    else -> SavingsScreen(
                        vm = vm,
                        plan = plan,
                        bigFont = bigFont,
                        completedActions = completedActions,
                        phoneBillValue = phoneBill,
                        toast = toast
                    )
                }
            }
        }
    }
}
