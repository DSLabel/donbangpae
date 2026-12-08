package com.dslabel.donbangpae.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import com.dslabel.donbangpae.DonbangpaeViewModel
import com.dslabel.donbangpae.data.GrowthPolicy
import com.dslabel.donbangpae.data.Plan
import com.dslabel.donbangpae.data.Subscription
import com.dslabel.donbangpae.data.SubscriptionStatus
import com.dslabel.donbangpae.data.TrialCalculator
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * 무료체험 등록 + D-day 알림.
 *
 * 첫 무료체험 알림은 무료로 바로 걸린다. 두 번째부터는 Pro(월 1,500원) 안내를 띄우되,
 * 결제 연동 전이므로 "이번엔 무료로 등록"을 고를 수 있게 해 둔다(기능을 인질로 잡지 않는다).
 */
@Composable
fun TrialScreen(vm: DonbangpaeViewModel, subs: List<Subscription>, plan: Plan, toast: (String) -> Unit, onOpenPlans: () -> Unit) {
    val context = LocalContext.current
    val notificationsOn = remember { NotificationManagerCompat.from(context).areNotificationsEnabled() }
    val today = LocalDate.now()

    var serviceName by rememberSaveable { mutableStateOf("") }
    var daysBefore by rememberSaveable { mutableIntStateOf(0) }
    var trialDays by rememberSaveable { mutableIntStateOf(7) }
    var amount by rememberSaveable { mutableStateOf("") }
    var showProDialog by remember { mutableStateOf(false) }
    var pendingAdd by remember { mutableStateOf(false) }

    val start = today.minusDays(daysBefore.toLong())
    val end = TrialCalculator.endDate(start, trialDays)
    val alarmMoment = end.minusDays(1).atTime(LocalTime.of(TrialCalculator.DEFAULT_ALARM_HOUR, 0))
    val trials = subs.filter { it.status == SubscriptionStatus.TRIAL }
        .sortedBy { it.trialEndEpochDay ?: Long.MAX_VALUE }

    fun register() {
        val sub = vm.addSubscription(
            name = serviceName,
            amountKrw = parseWonInput(amount) ?: 0,
            trialDays = trialDays,
            startedAt = start
        )
        toast("${sub.name} 무료체험 ${TrialCalculator.koreanLabel(end, today)} · 하루 전 오전 9시 알림 예약")
        serviceName = ""
        amount = ""
        daysBefore = 0
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column {
                Text("무료체험 알림", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    "무료체험이 끝나기 하루 전, 결제되기 전에 알려 드립니다.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (!notificationsOn) {
            item {
                ShieldCard {
                    Column {
                        Text("알림이 꺼져 있어요", fontWeight = FontWeight.Bold, color = ShieldGold)
                        Text(
                            "휴대폰 설정 > 알림 > 돈방패에서 알림을 켜야 예약 알림이 도착합니다.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            ShieldCard(highlight = true) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("새 무료체험 등록", fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = serviceName,
                        onValueChange = { serviceName = it },
                        label = { Text("서비스 이름 (예: 넷플릭스)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("넷플릭스", "유튜브 프리미엄", "티빙", "챗gpt").forEach { name ->
                            FilterChip(
                                selected = serviceName == name,
                                onClick = { serviceName = name },
                                label = { Text(name, fontSize = 11.sp) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = amount,
                        onValueChange = { amount = it.filter { ch -> ch.isDigit() || ch == ',' } },
                        label = { Text("체험 후 결제 금액(원)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("시작일", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                        OutlinedButton(onClick = { daysBefore += 1 }) { Text("◀ 하루 전") }
                        Text(
                            start.format(DateTimeFormatter.ofPattern("M월 d일")),
                            modifier = Modifier.padding(horizontal = 8.dp),
                            fontSize = 12.sp
                        )
                        OutlinedButton(onClick = { if (daysBefore > 0) daysBefore -= 1 }) { Text("하루 뒤 ▶") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(7, 14, 30).forEach { d ->
                            FilterChip(selected = trialDays == d, onClick = { trialDays = d }, label = { Text("${d}일") })
                        }
                    }
                    Text(
                        "만료 ${end.format(DateTimeFormatter.ofPattern("M월 d일"))} · 알림 ${alarmMoment.format(DateTimeFormatter.ofPattern("M월 d일 (E) 오전 h시"))}",
                        fontSize = 12.sp,
                        color = ShieldGold
                    )
                    Button(
                        onClick = {
                            if (serviceName.isBlank()) {
                                toast("서비스 이름을 입력해 주세요")
                                return@Button
                            }
                            if (GrowthPolicy.trialAlarmNeedsPro(plan, vm.trialCount())) {
                                pendingAdd = true
                                showProDialog = true
                            } else {
                                register()
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("무료체험 등록하고 알림 받기") }
                    OutlinedButton(
                        onClick = { vm.previewNotification(serviceName.ifBlank { "넷플릭스" }) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("지금 알림 미리보기") }
                }
            }
        }

        item { SectionHeader("등록된 무료체험 ${trials.size}개") }

        if (trials.isEmpty()) {
            item {
                EmptyState("무료체험으로 돈 나갈 일 없게", "체험을 등록하면 만료 하루 전에 알림이 갑니다.")
            }
        }
        items(trials, key = { it.id }) { sub ->
            val endDate = sub.trialEndDate ?: return@items
            ShieldCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(sub.name, fontWeight = FontWeight.Bold)
                        Text(
                            "${TrialCalculator.dDayLabel(endDate, today)} · ${TrialCalculator.koreanLabel(endDate, today)}" +
                                if (sub.amountKrw > 0) " · 이후 ${won(sub.amountKrw)} 결제" else "",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Pill(TrialCalculator.dDayLabel(endDate, today), ShieldGold)
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val ok = vm.scheduleTrialAlarm(sub)
                            toast(if (ok) "알림을 다시 예약했습니다" else "만료 시각이 지나 예약할 수 없습니다")
                        }
                    ) { Text("알림 다시 예약", fontSize = 12.sp) }
                    OutlinedButton(onClick = { vm.previewNotification(sub.name) }) {
                        Text("미리보기", fontSize = 12.sp)
                    }
                }
            }
        }
        item { Spacer(Modifier.height(20.dp)) }
    }

    if (showProDialog) {
        AlertDialog(
            onDismissRequest = { showProDialog = false; pendingAdd = false },
            title = { Text("무료체험 알림 Pro") },
            text = {
                Text(
                    "첫 번째 무료체험 알림은 무료로 등록됩니다.\n" +
                        "2개째부터는 무료체험 알림 Pro에서 무제한으로 걸 수 있어요.\n\n" +
                        "· 월간 Pro 1,500원\n· 연간 패스 3,500원 (월 291원 꼴)\n· 평생권 6,000원 (1회, 광고 제거까지)\n\n" +
                        "지금은 스토어 결제 연동 전이라 이번 알림은 무료로 등록해 드립니다."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showProDialog = false
                    if (pendingAdd) {
                        pendingAdd = false
                        register()
                    }
                }) { Text("이번엔 무료로 등록") }
            },
            dismissButton = {
                TextButton(onClick = { showProDialog = false; pendingAdd = false; onOpenPlans() }) {
                    Text("요금제 보기")
                }
            }
        )
    }
}
