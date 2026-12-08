package com.dslabel.donbangpae.data

import kotlin.math.roundToInt

/**
 * 카드사·통신사 결제 문자/알림에서 구독을 뽑아내는 엔진.
 *
 * 사람이 붙여넣는 문자는 제각각이다.
 *  · "12/08 09:15 (주)유튜브프리미엄 14,900원 일시불 승인 (잔액 1,234,567원)"
 *  · "쿠팡와우 멤버십 월 4,990원 자동결제"
 *  · "ChatGPT Plus $20.00 결제"
 * 그래서 ① 서비스 별칭 사전 ② 금액(원/달러) ③ 결제 주기 ④ "구독인지" 판단을 따로 본다.
 * 잔액·포인트·할인처럼 결제액이 아닌 숫자는 문맥을 보고 버린다.
 */
data class ParsedPayment(
    val catalogId: String?,
    val serviceName: String,
    val amountKrw: Int,
    val cycle: BillingCycle,
    val rawText: String,
    val confidence: Int,
    val estimated: Boolean = false
) {
    /** 달러 결제를 원으로 환산했는지 등 화면에서 바로 알려주기 위한 표시. */
    val priceLabel: String
        get() = if (amountKrw <= 0) "금액 확인 필요"
        else "%,d원".format(amountKrw) + if (estimated) " (환산)" else ""
}

data class PaymentParseReport(
    val payments: List<ParsedPayment>,
    val skippedLines: List<String>,
    val duplicateCount: Int
) {
    val isEmpty: Boolean get() = payments.isEmpty()
}

object PaymentSmsParser {

    /** 달러 결제를 원으로 바꿀 때 쓰는 기본 환율(카드사 청구는 환율·수수료에 따라 달라진다). */
    const val USD_KRW_RATE = 1_400

    private val wonPattern = Regex("""(?:₩|KRW)?\s*(\d{1,3}(?:,\d{3})+|\d{3,7})\s*원""", RegexOption.IGNORE_CASE)
    private val usdPattern = Regex("""(?:US\$|USD|\$)\s*(\d{1,4}(?:\.\d{1,2})?)""", RegexOption.IGNORE_CASE)

    /** 결제액이 아니라 잔액·포인트·할인일 수 있는 숫자를 걸러내는 앞 문맥. */
    private val amountNoise = listOf("잔액", "잔여", "누적", "한도", "포인트", "캐시", "할인", "적립", "면제", "결제예정")

    private val subscriptionKeyword = Regex(
        """구독|정기\s*결제|자동\s*결제|자동이체|멤버십|이용권|무료\s*체험|프리미엄|패스|subscription|membership""",
        RegexOption.IGNORE_CASE
    )
    private val paymentKeyword = Regex("""결제|승인|청구|출금|이용료|결재|과금|승인내역""")
    private val yearlyKeyword = Regex("""연간|1년|12개월|연\s*결제|yearly|annual""", RegexOption.IGNORE_CASE)

    private val merchantPattern = Regex(
        """(?:^|[\s\[\(])([가-힣A-Za-z0-9][가-힣A-Za-z0-9&\.\-]{1,19})\s*(?=정기\s*결제|자동\s*결제|구독|멤버십|이용권|패스|프리미엄)"""
    )

    private val noiseWords = listOf(
        "삼성카드", "신한카드", "현대카드", "국민카드", "kb카드", "롯데카드", "우리카드",
        "하나카드", "비씨카드", "농협카드", "카드", "체크", "승인", "결제", "정기결제",
        "자동결제", "구독", "이용료", "청구", "출금", "원"
    )

    private data class Amount(val krw: Int, val usd: Boolean, val start: Int)

    /**
     * 문자 여러 줄을 한 번에 분석한다. 같은 서비스·같은 금액이 두 번 나오면 한 번만 남긴다.
     */
    fun parseBatch(text: String, usdKrwRate: Int = USD_KRW_RATE): PaymentParseReport {
        val payments = mutableListOf<ParsedPayment>()
        val skipped = mutableListOf<String>()
        var duplicates = 0
        val seen = mutableSetOf<String>()

        text.split(Regex("""\r\n|\r|\n"""))
            .map { it.replace('\u00A0', ' ').trim() }
            .filter { it.isNotEmpty() }
            .forEach { line ->
                val parsed = parseLine(line, usdKrwRate)
                if (parsed == null) {
                    skipped += line
                } else {
                    val key = "${parsed.catalogId ?: parsed.serviceName.lowercase()}|${parsed.amountKrw}"
                    if (seen.add(key)) payments += parsed else duplicates++
                }
            }
        return PaymentParseReport(payments, skipped, duplicates)
    }

    /** 한 줄(문자 한 건)만 분석한다. 구독으로 볼 수 없으면 null. */
    fun parseLine(rawLine: String, usdKrwRate: Int = USD_KRW_RATE): ParsedPayment? {
        val line = rawLine.replace('\u00A0', ' ').replace(Regex("""\s+"""), " ").trim()
        if (line.isEmpty()) return null

        var catalog = SubscriptionCatalog.match(line)
        // 통신사 이름만으로는 "휴대폰 요금 55,000원"까지 구독으로 잡힌다. 부가서비스일 때만 인정한다.
        if (catalog != null && catalog.id.endsWith("_addon") && !line.contains("부가")) {
            catalog = null
        }

        val amount = extractAmount(line, usdKrwRate)
        val hasSubscriptionWord = subscriptionKeyword.containsMatchIn(line)
        val hasPaymentWord = paymentKeyword.containsMatchIn(line)

        // 서비스 이름도 모르고 "구독/정기결제" 신호도 없으면 구독이 아니다(편의점 결제 등).
        if (catalog == null && !hasSubscriptionWord) return null

        val name: String
        val catalogId: String?
        var confidence: Int
        if (catalog != null) {
            // "넷플릭스 재밌다" 같은 글은 결제 문맥이 없으니 걸러낸다.
            if (amount == null && !hasPaymentWord && !hasSubscriptionWord) return null
            name = catalog.name
            catalogId = catalog.id
            confidence = if (amount != null) 95 else 75
        } else {
            val merchant = extractMerchantName(line) ?: return null
            name = merchant
            catalogId = null
            confidence = if (amount != null) 60 else 45
        }

        return ParsedPayment(
            catalogId = catalogId,
            serviceName = name,
            amountKrw = amount?.krw ?: 0,
            cycle = if (yearlyKeyword.containsMatchIn(line)) BillingCycle.YEARLY else BillingCycle.MONTHLY,
            rawText = line,
            confidence = confidence,
            estimated = amount?.usd == true
        )
    }

    /** 원 표기와 달러 표기를 모두 찾고, 잔액·할인 같은 숫자는 건너뛴다. */
    private fun extractAmount(line: String, usdKrwRate: Int): Amount? {
        wonPattern.findAll(line).forEach { match ->
            val context = line.substring(maxOf(0, match.range.first - 8), match.range.first)
            if (amountNoise.none { context.contains(it) }) {
                val digits = match.groupValues[1].replace(",", "")
                val value = digits.toIntOrNull() ?: return@forEach
                if (value > 0) return Amount(value, usd = false, start = match.range.first)
            }
        }
        usdPattern.findAll(line).forEach { match ->
            val usd = match.groupValues[1].toDoubleOrNull() ?: return@forEach
            if (usd > 0) {
                val krw = (usd * usdKrwRate).roundToInt()
                return Amount(krw, usd = true, start = match.range.first)
            }
        }
        return null
    }

    /**
     * 사전에 없는 서비스의 이름을 뽑는다. "OO교육 정기결제 9,900원" → "OO교육".
     * 카드사 이름·결제 용어만 남으면 이름으로 인정하지 않는다.
     */
    private fun extractMerchantName(line: String): String? {
        merchantPattern.find(line)?.let { match ->
            val candidate = cleanName(match.groupValues[1])
            if (candidate.length >= 2) return candidate
        }
        // "OO 9,900원 구독" 처럼 금액 앞에 이름이 오는 경우.
        val amountStart = wonPattern.find(line)?.range?.first ?: usdPattern.find(line)?.range?.first
        if (amountStart != null) {
            val before = line.substring(0, amountStart).trim()
            val token = before.split(' ').lastOrNull { it.isNotBlank() } ?: return null
            val candidate = cleanName(token)
            if (candidate.length >= 2 && candidate !in noiseWords) return candidate
        }
        return null
    }

    private fun cleanName(raw: String): String {
        var name = raw.trim().trim('[', '(', ']', ')', ',', '.', ':', '-')
        noiseWords.forEach { word -> name = name.replace(word, "") }
        return name.trim().trim('[', '(', ']', ')', ',', '.', ':', '-')
    }
}
