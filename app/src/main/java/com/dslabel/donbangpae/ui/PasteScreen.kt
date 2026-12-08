package com.dslabel.donbangpae.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dslabel.donbangpae.DonbangpaeViewModel
import com.dslabel.donbangpae.data.BillingCycle
import com.dslabel.donbangpae.data.PaymentParseReport
import com.dslabel.donbangpae.data.PaymentSmsParser
import com.dslabel.donbangpae.data.ParsedPayment

private const val SAMPLE_TEXT =
    "12/08 09:15 (주)유튜브프리미엄 14,900원 일시불 승인 (잔액 1,234,567원)\n" +
        "쿠팡와우 멤버십 월 4,990원 자동결제\n" +
        "넷플릭스 17,000원 승인\n" +
        "네이버플러스 멤버십 4,900원 청구\n" +
        "ChatGPT Plus \$20.00 결제"

@Composable
fun PasteScreen(vm: DonbangpaeViewModel, toast: (String) -> Unit, onDone: () -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    var report by remember { mutableStateOf<PaymentParseReport?>(null) }
    val selected = remember { mutableStateMapOf<Int, Boolean>() }

    fun analyze() {
        val parsed = PaymentSmsParser.parseBatch(text)
        report = parsed
        selected.clear()
        parsed.payments.forEachIndexed { index, _ -> selected[index] = true }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column {
                Text("결제 문자 붙여넣기", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    "카드·통신사 결제 문자를 그대로 붙여넣으세요. 여러 건을 한꺼번에 넣어도 됩니다.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        item {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("결제 문자 내용") },
                minLines = 6,
                maxLines = 12,
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { analyze() },
                    enabled = text.isNotBlank(),
                    modifier = Modifier.weight(1f)
                ) { Text("구독 찾기") }
                OutlinedButton(
                    onClick = { text = SAMPLE_TEXT; analyze() },
                    modifier = Modifier.weight(1f)
                ) { Text("예시로 해보기") }
            }
        }

        val current = report
        if (current != null) {
            item {
                Spacer(Modifier.height(4.dp))
                Text(
                    "찾은 구독 ${current.payments.size}건" +
                        if (current.duplicateCount > 0) " · 중복 ${current.duplicateCount}건 제외" else "",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }
            if (current.payments.isEmpty()) {
                item {
                    EmptyState(
                        title = "구독을 찾지 못했어요",
                        body = "결제 금액(예: 14,900원)과 서비스 이름이 함께 있는 문자를 넣어 주세요."
                    )
                }
            }
            items(current.payments.size) { index ->
                val payment = current.payments[index]
                ParsedRow(
                    payment = payment,
                    checked = selected[index] == true,
                    onCheckedChange = { checked -> selected[index] = checked }
                )
            }
            if (current.skippedLines.isNotEmpty()) {
                item {
                    Text(
                        "구독으로 보이지 않아 건너뛴 줄 ${current.skippedLines.size}개: " +
                            current.skippedLines.take(2).joinToString(" / "),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (current.payments.isNotEmpty()) {
                item {
                    val chosen = current.payments.filterIndexed { index, _ -> selected[index] == true }
                    Button(
                        onClick = {
                            if (chosen.isEmpty()) {
                                toast("추가할 구독을 선택해 주세요")
                                return@Button
                            }
                            val added = vm.addParsed(chosen)
                            toast("구독 ${added}개 추가 완료")
                            text = ""
                            report = null
                            onDone()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("선택한 ${chosen.size}건 구독 목록에 추가")
                    }
                }
            }
        }

        item {
            SectionHeader("이렇게 읽습니다")
        }
        item {
            ShieldCard {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("· 잔액·포인트·할인 금액은 결제액으로 보지 않습니다.", fontSize = 12.sp)
                    Text("· 달러(\$) 결제는 환율 1,400원으로 환산해 표시합니다.", fontSize = 12.sp)
                    Text("· '연간/12개월'이 보이면 연 결제로 등록합니다.", fontSize = 12.sp)
                    Text("· 분석은 기기 안에서만 하고, 문자를 어디에도 보내지 않습니다.", fontSize = 12.sp)
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun ParsedRow(payment: ParsedPayment, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    ShieldCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = checked, onCheckedChange = onCheckedChange)
            Column(Modifier.weight(1f)) {
                Text(payment.serviceName, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(
                    "${if (payment.cycle == BillingCycle.MONTHLY) "월" else "연"} ${payment.priceLabel}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    payment.rawText.take(46) + if (payment.rawText.length > 46) "…" else "",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (payment.confidence < 70) {
                Pill("확인 필요", ShieldGold)
            }
        }
    }
}
