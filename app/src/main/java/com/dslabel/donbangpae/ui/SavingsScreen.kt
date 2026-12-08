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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import com.dslabel.donbangpae.BuildConfig
import com.dslabel.donbangpae.DonbangpaeViewModel
import com.dslabel.donbangpae.data.AffiliateMatcher
import com.dslabel.donbangpae.data.AffiliateOffer
import com.dslabel.donbangpae.data.GrowthPolicy
import com.dslabel.donbangpae.data.Plan
import com.dslabel.donbangpae.data.SavingsCalculator

@Composable
fun SavingsScreen(
    vm: DonbangpaeViewModel,
    plan: Plan,
    bigFont: Boolean,
    completedActions: Int,
    phoneBillValue: Int,
    toast: (String) -> Unit
) {
    val context = LocalContext.current
    var billText by rememberSaveable { mutableStateOf(if (phoneBillValue > 0) phoneBillValue.toString() else "") }
    var mvnoText by rememberSaveable { mutableStateOf(SavingsCalculator.DEFAULT_MVNO_MONTHLY.toString()) }
    var calculated by remember { mutableStateOf(false) }

    val bill = parseWonInput(billText) ?: 0
    val mvno = parseWonInput(mvnoText) ?: SavingsCalculator.DEFAULT_MVNO_MONTHLY
    val monthlySaving = SavingsCalculator.monthlySaving(bill, mvno)
    val annualSaving = SavingsCalculator.annualSaving(bill, mvno)
    val threeYear = SavingsCalculator.threeYearSaving(bill, mvno)
    val offer = AffiliateMatcher.offerForCategories(setOf("통신"))

    fun openOffer(target: AffiliateOffer) {
        if (target.url != null) {
            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(target.url))) }
                .onFailure { toast("브라우저를 열 수 없습니다") }
        } else {
            toast("${target.title} — 제휴 연결 준비 중입니다")
        }
    }

    fun share() {
        val text = vm.shareSummary(monthlyCut = monthlySaving)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        runCatching { context.startActivity(Intent.createChooser(intent, "성적표 공유")) }
            .onFailure { toast("공유할 앱을 찾지 못했습니다") }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text("절약 계산기", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    "휴대폰 요금만 바꿔도 1년에 수십만원이 남습니다.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            ShieldCard(highlight = true) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = billText,
                        onValueChange = { billText = it.filter { ch -> ch.isDigit() || ch == ',' } },
                        label = { Text("지금 내는 휴대폰 요금(월, 원)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = mvnoText,
                        onValueChange = { mvnoText = it.filter { ch -> ch.isDigit() || ch == ',' } },
                        label = { Text("알뜰폰 예상 요금(월, 원)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatTile("월 절약", won(monthlySaving), ShieldMint, Modifier.weight(1f))
                        StatTile("연 절약", won(annualSaving), ShieldGold, Modifier.weight(1f))
                    }
                    Text(
                        "3년이면 ${won(threeYear)} · ${SavingsCalculator.mvnoRecommendation(bill)}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = {
                            vm.setPhoneBill(bill)
                            vm.recordCalcCompleted()
                            calculated = true
                            toast("연간 ${won(annualSaving)} 절약 계산을 저장했어요")
                        },
                        enabled = bill > 0,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("계산 완료하고 절약액 저장") }
                }
            }
        }

        if (calculated || bill > 0) {
            item {
                AffiliateCard(offer) { openOffer(offer) }
            }
        }

        if (GrowthPolicy.shouldOfferLifetime(plan, completedActions)) {
            item {
                UpsellCard { toast("아래 요금제의 평생권 6,000원을 확인하세요") }
            }
        }

        item {
            ShieldCard {
                Column {
                    Text("성적표 공유", fontWeight = FontWeight.Bold)
                    Text(
                        "해지한 구독과 방어 금액을 카톡·문자로 한 번에 보냅니다.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(onClick = { share() }, modifier = Modifier.fillMaxWidth()) {
                        Text("🛡️ 성적표 공유하기")
                    }
                }
            }
        }

        item { SectionHeader("요금제") }

        Plan.entries.forEach { item ->
            item(key = item.name) {
                ShieldCard(highlight = plan == item || item.recommended) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(item.label, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Spacer(Modifier.padding(horizontal = 4.dp))
                            if (plan == item) Pill("현재", MaterialTheme.colorScheme.primary)
                            if (item.recommended) Pill("추천", ShieldGold)
                        }
                        Text(
                            item.priceLabel,
                            fontSize = 15.sp,
                            color = ShieldGold,
                            fontWeight = FontWeight.ExtraBold
                        )
                        if (item == Plan.PRO_YEARLY) {
                            Text("월 291원 꼴", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(item.description, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(8.dp))
                        if (item == Plan.FREE) {
                            OutlinedButton(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth()) {
                                Text("기본 제공")
                            }
                        } else {
                            OutlinedButton(
                                onClick = {
                                    toast("스토어 정식 출시 후 인앱결제로 열립니다. 지금은 무료로 모든 기능을 쓸 수 있어요.")
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("결제 연동 준비 중") }
                        }
                    }
                }
            }
        }

        item {
            ShieldCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("큰 글씨 모드", fontWeight = FontWeight.Bold)
                        Text(
                            "부모님·어르신이 보기 편하게 글자를 1.3배로 키웁니다.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = bigFont, onCheckedChange = { vm.setBigFont(it) })
                }
            }
        }

        item {
            ShieldCard {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("앱 정보", fontWeight = FontWeight.Bold)
                    Text("돈방패 v${BuildConfig.VERSION_NAME} · 패키지 ${BuildConfig.APPLICATION_ID}", fontSize = 12.sp)
                    Text(
                        "구독 기록은 이 기기에만 저장됩니다. 서버·계정·추적 없음. 문자 분석도 기기 안에서만 이루어집니다.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "월간 Pro ${won(GrowthPolicy.MONTHLY_PRO_PRICE_KRW)} · 연간 패스 ${won(GrowthPolicy.YEARLY_PASS_PRICE_KRW)} · 평생권 ${won(GrowthPolicy.LIFETIME_PRICE_KRW)} (1회)",
                        fontSize = 12.sp,
                        color = ShieldGold
                    )
                }
            }
        }

        item { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
fun AffiliateCard(offer: AffiliateOffer, onClick: () -> Unit) {
    ShieldCard {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Pill(offer.badge, ShieldGold)
                Spacer(Modifier.padding(horizontal = 3.dp))
                Text("맞춤 제안", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(6.dp))
            Text(offer.title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Text(offer.body, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            Button(onClick = onClick) { Text(offer.cta) }
        }
    }
}
