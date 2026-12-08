package com.dslabel.donbangpae.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dslabel.donbangpae.data.GrowthPolicy
import com.dslabel.donbangpae.data.Plan
import com.dslabel.donbangpae.data.Subscription
import com.dslabel.donbangpae.data.SubscriptionAnalytics
import com.dslabel.donbangpae.data.SubscriptionStatus
import com.dslabel.donbangpae.data.TrialCalculator
import java.time.LocalDate

@Composable
fun HomeScreen(
    subs: List<Subscription>,
    plan: Plan,
    completedActions: Int,
    onNavigate: (Int) -> Unit,
    onShare: () -> Unit,
    toast: (String) -> Unit
) {
    val today = LocalDate.now()
    val activeMonthly = SubscriptionAnalytics.activeMonthly(subs)
    val activeAnnual = SubscriptionAnalytics.activeAnnual(subs)
    val trialMonthly = SubscriptionAnalytics.pendingTrialMonthly(subs)
    val defended = SubscriptionAnalytics.defendedAnnual(subs)
    val nextTrial = SubscriptionAnalytics.nextTrial(subs, today)
    val alive = subs.filter { it.status != SubscriptionStatus.CANCELED }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("🛡️", fontSize = 26.sp)
                Spacer(Modifier.size(8.dp))
                Column(Modifier.weight(1f)) {
                    Text("돈방패", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                    Text(
                        "새는 고정비를 막고 있어요",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Pill("v" + com.dslabel.donbangpae.BuildConfig.VERSION_NAME)
            }
        }

        item {
            ShieldCard(highlight = true) {
                Column {
                    Text(
                        "지금 나가는 구독료",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "월 ${won(activeMonthly)}",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        "1년이면 ${won(activeAnnual)} · 구독 ${alive.size}개",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (trialMonthly > 0) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "무료체험이 끝나면 월 ${won(trialMonthly)}이 추가로 나갑니다.",
                            fontSize = 12.sp,
                            color = ShieldGold
                        )
                    }
                }
            }
        }

        if (nextTrial != null) {
            item {
                ShieldCard {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Pill(
                                nextTrial.trialEndDate?.let { TrialCalculator.dDayLabel(it, today) } ?: "D-?",
                                ShieldGold
                            )
                            Spacer(Modifier.size(8.dp))
                            Text(nextTrial.name, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            nextTrial.trialEndDate?.let { TrialCalculator.koreanLabel(it, today) + " — 끝나면 " + won(nextTrial.amountKrw) + " 결제" } ?: "",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = { onNavigate(3) }) { Text("해지 가이드 · 알림 보기") }
                    }
                }
            }
        }

        if (defended > 0) {
            item { VictoryCard(defended) }
            item {
                OutlinedButton(onClick = onShare, modifier = Modifier.fillMaxWidth()) {
                    Text("🛡️ 절약 성적표 공유하기", fontSize = 13.sp)
                }
            }
        }

        if (GrowthPolicy.shouldOfferLifetime(plan, completedActions)) {
            item { UpsellCard { onNavigate(4) } }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = { onNavigate(2) }, modifier = Modifier.weight(1f)) {
                    Text("결제 문자 붙여넣기", fontSize = 13.sp)
                }
                OutlinedButton(onClick = { onNavigate(3) }, modifier = Modifier.weight(1f)) {
                    Text("무료체험 등록", fontSize = 13.sp)
                }
            }
        }

        item {
            SectionHeader("구독 중인 것") {
                TextButton(onClick = { onNavigate(1) }) { Text("전체 보기", fontSize = 12.sp) }
            }
        }

        if (alive.isEmpty()) {
            item {
                EmptyState(
                    title = "아직 등록된 구독이 없어요",
                    body = "카드 결제 문자를 붙여넣으면 서비스와 금액을 자동으로 찾아냅니다. 넷플릭스·유튜브·쿠팡와우 등 27개 서비스를 알아봅니다."
                )
            }
        } else {
            items(alive.take(3), key = { it.id }) { sub ->
                SubscriptionRow(sub) { onNavigate(1) }
            }
        }

        if (GrowthPolicy.showsAds(plan)) {
            item {
                AdBanner("알뜰폰 요금 비교 — 연간 30만원 아끼는 방법 보기") {
                    onNavigate(4)
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}
