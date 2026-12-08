package com.dslabel.donbangpae.ui

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.dslabel.donbangpae.DonbangpaeViewModel
import com.dslabel.donbangpae.data.AffiliateMatcher
import com.dslabel.donbangpae.data.BillingCycle
import com.dslabel.donbangpae.data.Subscription
import com.dslabel.donbangpae.data.SubscriptionCatalog
import com.dslabel.donbangpae.data.SubscriptionStatus
import com.dslabel.donbangpae.data.TrialCalculator
import java.time.LocalDate

private enum class SubFilter(val label: String) {
    ALL("전체"),
    ACTIVE("구독 중"),
    TRIAL("무료체험"),
    CANCELED("해지 완료")
}

@Composable
fun SubscriptionScreen(vm: DonbangpaeViewModel, subs: List<Subscription>, toast: (String) -> Unit) {
    var filter by rememberSaveable { mutableStateOf(SubFilter.ALL.name) }
    var detailId by rememberSaveable { mutableStateOf<String?>(null) }
    var showAdd by rememberSaveable { mutableStateOf(false) }

    val selected = subs.firstOrNull { it.id == detailId }
    if (selected != null) {
        SubscriptionDetail(
            vm = vm,
            sub = selected,
            onBack = { detailId = null },
            toast = toast
        )
        return
    }

    val currentFilter = SubFilter.valueOf(filter)
    val visible = subs.filter {
        when (currentFilter) {
            SubFilter.ALL -> true
            SubFilter.ACTIVE -> it.status == SubscriptionStatus.ACTIVE
            SubFilter.TRIAL -> it.status == SubscriptionStatus.TRIAL
            SubFilter.CANCELED -> it.status == SubscriptionStatus.CANCELED
        }
    }

    Column(Modifier.fillMaxWidth()) {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("내 구독", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                        Text(
                            "${subs.count { it.status != SubscriptionStatus.CANCELED }}개 구독 중 · 월 ${won(getActiveMonthly(subs))}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(onClick = { showAdd = true }, contentPadding = PaddingValues(horizontal = 14.dp)) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(" 추가", fontSize = 13.sp)
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SubFilter.entries.forEach { item ->
                        FilterChip(
                            selected = currentFilter == item,
                            onClick = { filter = item.name },
                            label = { Text(item.label, fontSize = 12.sp) }
                        )
                    }
                }
            }
            if (visible.isEmpty()) {
                item {
                    EmptyState(
                        title = "여기에 구독이 쌓입니다",
                        body = "결제 문자를 붙여넣으면 자동으로 찾아 넣어 드립니다. 직접 추가해도 됩니다."
                    )
                }
            }
            items(visible, key = { it.id }) { sub ->
                SubscriptionRow(sub) { detailId = sub.id }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (showAdd) {
        AddSubscriptionDialog(
            onDismiss = { showAdd = false },
            onAdd = { name, amount, cycle, trialDays ->
                val sub = vm.addSubscription(name, amount, cycle, trialDays = trialDays)
                showAdd = false
                toast(
                    if (sub.status == SubscriptionStatus.TRIAL)
                        "${sub.name} 무료체험 등록 · 만료 하루 전에 알려 드릴게요"
                    else "${sub.name} 추가 완료"
                )
            }
        )
    }
}

internal fun getActiveMonthly(subs: List<Subscription>): Int =
    subs.filter { it.status == SubscriptionStatus.ACTIVE }.sumOf { it.monthlyKrw }

@Composable
fun SubscriptionRow(sub: Subscription, onClick: () -> Unit) {
    val statusColor = when (sub.status) {
        SubscriptionStatus.ACTIVE -> MaterialTheme.colorScheme.primary
        SubscriptionStatus.TRIAL -> ShieldGold
        SubscriptionStatus.CANCELED -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        onClick = onClick,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Dot(statusColor, 10)
            Spacer(Modifier.size(12.dp))
            Column(Modifier.weight(1f)) {
                Text(sub.name, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(
                    buildString {
                        append(if (sub.cycle == BillingCycle.MONTHLY) "월 " else "연 ")
                        append(won(sub.amountKrw))
                        when (sub.status) {
                            SubscriptionStatus.TRIAL -> {
                                val end = sub.trialEndDate
                                append(" · 무료체험 ")
                                append(if (end != null) TrialCalculator.dDayLabel(end, LocalDate.now()) else "")
                                end?.let { append(" (${TrialCalculator.koreanLabel(it, LocalDate.now())})") }
                            }
                            SubscriptionStatus.CANCELED -> append(" · 해지 완료")
                            SubscriptionStatus.ACTIVE -> append(" · 연 ${won(sub.annualKrw)}")
                        }
                    },
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                when (sub.status) {
                    SubscriptionStatus.ACTIVE -> "월 " + won(sub.monthlyKrw)
                    SubscriptionStatus.TRIAL -> "0원"
                    SubscriptionStatus.CANCELED -> "방어"
                },
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = statusColor
            )
        }
    }
}

@Composable
private fun SubscriptionDetail(
    vm: DonbangpaeViewModel,
    sub: Subscription,
    onBack: () -> Unit,
    toast: (String) -> Unit
) {
    val context = LocalContext.current
    val catalog = SubscriptionCatalog.byId(sub.catalogId)
    var confirmCancel by remember { mutableStateOf(false) }

    fun open(url: String) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }.onFailure { toast("브라우저를 열 수 없습니다") }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Filled.ArrowBack, contentDescription = "뒤로")
                }
                Text(sub.name, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
        item {
            ShieldCard(highlight = true) {
                Column {
                    Text(
                        if (sub.cycle == BillingCycle.MONTHLY) "월 결제" else "연 결제",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(won(sub.amountKrw), fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
                    Text(
                        "연 환산 ${won(sub.annualKrw)} · 다음 결제 ${sub.nextChargeDate() ?: "미정"}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (sub.status == SubscriptionStatus.TRIAL) {
                        val end = sub.trialEndDate
                        if (end != null) {
                            Spacer(Modifier.height(8.dp))
                            Pill(
                                "${TrialCalculator.dDayLabel(end, LocalDate.now())} · ${TrialCalculator.koreanLabel(end, LocalDate.now())}",
                                ShieldGold
                            )
                        }
                    }
                }
            }
        }
        if (catalog != null) {
            item {
                SectionHeader("3단계 해지 가이드")
            }
            items(catalog.steps.size) { index ->
                ShieldCard {
                    Row(verticalAlignment = Alignment.Top) {
                        Surface(
                            shape = androidx.compose.foundation.shape.CircleShape,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                        ) {
                            Text(
                                "${index + 1}",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.size(10.dp))
                        Text(catalog.steps[index], fontSize = 13.sp, lineHeight = 19.sp)
                    }
                }
            }
            item {
                Button(
                    onClick = { open(catalog.cancelUrl) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("공식 해지 페이지 열기") }
            }
            if (catalog.playManaged) {
                item {
                    OutlinedButton(
                        onClick = { open(SubscriptionCatalog.PLAY_SUBSCRIPTIONS_URL) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Google Play 정기결제 관리") }
                }
            }
            if (catalog.note.isNotBlank()) {
                item {
                    Text(
                        catalog.note,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            item {
                ShieldCard {
                    Text(
                        "이 서비스는 해지 가이드가 아직 없습니다. 서비스 앱의 '마이페이지 > 결제/구독'에서 해지하거나 고객센터에 문의하세요.",
                        fontSize = 13.sp
                    )
                }
            }
        }
        if (sub.status != SubscriptionStatus.CANCELED) {
            item {
                Button(
                    onClick = { confirmCancel = true },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("  해지 완료했어요")
                }
            }
        } else {
            item {
                OutlinedButton(
                    onClick = {
                        vm.restore(sub.id)
                        toast("${sub.name} 다시 구독 중으로 표시했습니다")
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("해지 취소(다시 구독 중으로)") }
            }
            item {
                DefendedCard(annual = sub.annualKrw)
            }
            item {
                val offer = AffiliateMatcher.offerFor(sub)
                AffiliateCard(offer) {
                    if (offer.url != null) open(offer.url) else toast("${offer.title} — 제휴 연결 준비 중입니다")
                }
            }
        }
        item {
            TextButton(
                onClick = {
                    vm.delete(sub.id)
                    onBack()
                    toast("${sub.name} 기록 삭제")
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("기록 삭제", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }

    if (confirmCancel) {
        AlertDialog(
            onDismissRequest = { confirmCancel = false },
            title = { Text("해지 완료로 바꿀까요?") },
            text = {
                Text(
                    "${sub.name}을(를) 해지했다면 체크해 주세요. 연간 ${won(sub.annualKrw)} 방어 금액에 더해집니다.\n\n" +
                        "실제 해지는 위의 공식 페이지에서 먼저 진행해야 합니다."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmCancel = false
                    val updated = vm.markCanceled(sub.id)
                    toast(
                        if (updated != null) "🛡️ 연간 ${won(updated.annualKrw)} 방어 성공!" else "저장했습니다"
                    )
                }) { Text("해지 완료") }
            },
            dismissButton = {
                TextButton(onClick = { confirmCancel = false }) { Text("취소") }
            }
        )
    }
}

/** 해지 금액을 크게 보여 주는 상세 화면용 카드. */
@Composable
private fun DefendedCard(annual: Int) {
    ShieldCard(highlight = true) {
        Column {
            Text("방어한 금액", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("연간 ${won(annual)}", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
            Text("이 구독을 1년 더 썼다면 나갔을 돈입니다.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun AddSubscriptionDialog(
    onDismiss: () -> Unit,
    onAdd: (name: String, amount: Int, cycle: BillingCycle, trialDays: Int?) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var yearly by remember { mutableStateOf(false) }
    var isTrial by remember { mutableStateOf(false) }
    var trialDays by remember { mutableStateOf(7) }
    val valid = name.isNotBlank() && !isTrial && parseWonInput(amount) != null || name.isNotBlank() && isTrial

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("구독 추가") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("서비스 이름") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it.filter { ch -> ch.isDigit() || ch == ',' } },
                    label = { Text("결제 금액(원)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = !yearly, onClick = { yearly = false }, label = { Text("월 결제") })
                    FilterChip(selected = yearly, onClick = { yearly = true }, label = { Text("연 결제") })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FilterChip(
                        selected = isTrial,
                        onClick = { isTrial = !isTrial },
                        label = { Text("무료체험으로 등록") }
                    )
                }
                if (isTrial) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(7, 14, 30).forEach { days ->
                            FilterChip(
                                selected = trialDays == days,
                                onClick = { trialDays = days },
                                label = { Text("${days}일") }
                            )
                        }
                    }
                    Text(
                        "만료 하루 전 오전 9시에 알림을 보냅니다.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = valid,
                onClick = {
                    onAdd(
                        name,
                        parseWonInput(amount) ?: 0,
                        if (yearly) BillingCycle.YEARLY else BillingCycle.MONTHLY,
                        if (isTrial) trialDays else null
                    )
                }
            ) { Text("추가") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("취소") } }
    )
}
