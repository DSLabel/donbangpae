package com.dslabel.donbangpae

import com.dslabel.donbangpae.data.BillingCycle
import com.dslabel.donbangpae.data.PaymentSmsParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PaymentSmsParserTest {

    @Test
    fun `카드 승인 문자에서 서비스와 금액을 뽑는다`() {
        val parsed = PaymentSmsParser.parseLine(
            "12/08 09:15 (주)유튜브프리미엄 14,900원 일시불 승인 (잔액 1,234,567원)"
        )
        assertNotNull(parsed)
        assertEquals("youtube_premium", parsed!!.catalogId)
        assertEquals("유튜브 프리미엄", parsed.serviceName)
        assertEquals(14_900, parsed.amountKrw)
        assertEquals(BillingCycle.MONTHLY, parsed.cycle)
        assertEquals(95, parsed.confidence)
    }

    @Test
    fun `쿠팡와우 자동결제 문자`() {
        val parsed = PaymentSmsParser.parseLine("쿠팡와우 멤버십 월 4,990원 자동결제")
        assertEquals("coupang_wow", parsed?.catalogId)
        assertEquals(4_990, parsed?.amountKrw)
    }

    @Test
    fun `넷플릭스 승인 문자`() {
        val parsed = PaymentSmsParser.parseLine("넷플릭스 17,000원 승인")
        assertEquals("netflix", parsed?.catalogId)
        assertEquals(17_000, parsed?.amountKrw)
    }

    @Test
    fun `네이버플러스 멤버십 청구`() {
        val parsed = PaymentSmsParser.parseLine("네이버플러스 멤버십 4,900원 청구")
        assertEquals("naver_plus", parsed?.catalogId)
        assertEquals(4_900, parsed?.amountKrw)
    }

    @Test
    fun `달러 결제는 원으로 환산하고 환산 표시를 남긴다`() {
        val parsed = PaymentSmsParser.parseLine("ChatGPT Plus \$20.00 결제")
        assertEquals("chatgpt", parsed?.catalogId)
        assertEquals(28_000, parsed?.amountKrw)
        assertTrue(parsed?.estimated == true)
        assertTrue(parsed?.priceLabel?.contains("환산") == true)
    }

    @Test
    fun `잔액으로 먼저 나온 금액은 결제액으로 쓰지 않는다`() {
        val parsed = PaymentSmsParser.parseLine("삼성카드 넷플릭스 잔액 500,000원 17,000원 승인")
        assertEquals("netflix", parsed?.catalogId)
        assertEquals(17_000, parsed?.amountKrw)
    }

    @Test
    fun `할인 금액이 앞에 있어도 실제 결제액을 고른다`() {
        val parsed = PaymentSmsParser.parseLine("넷플릭스 할인 3,000원 적용 결제 17,000원")
        assertEquals(17_000, parsed?.amountKrw)
    }

    @Test
    fun `편의점 결제는 구독이 아니므로 버린다`() {
        assertNull(PaymentSmsParser.parseLine("스타벅스 5,600원 결제"))
    }

    @Test
    fun `서비스 이름만 있고 결제 문맥이 없으면 버린다`() {
        assertNull(PaymentSmsParser.parseLine("오늘 넷플릭스 볼까"))
    }

    @Test
    fun `금액이 없는 구독 문자도 서비스는 인식한다`() {
        val parsed = PaymentSmsParser.parseLine("티빙 구독 갱신 안내")
        assertEquals("tving", parsed?.catalogId)
        assertEquals(0, parsed?.amountKrw)
        assertEquals(75, parsed?.confidence)
    }

    @Test
    fun `연간 결제는 YEARLY 로 표시한다`() {
        val parsed = PaymentSmsParser.parseLine("유튜브 프리미엄 연간 149,000원 결제")
        assertEquals(BillingCycle.YEARLY, parsed?.cycle)
        assertEquals(149_000, parsed?.amountKrw)
    }

    @Test
    fun `통신사 부가서비스만 구독으로 인정한다`() {
        val addon = PaymentSmsParser.parseLine("SKT 부가서비스 3,300원 이용료")
        assertEquals("skt_addon", addon?.catalogId)
        assertEquals(3_300, addon?.amountKrw)

        // 휴대폰 요금 자체는 구독이 아니다(계산기에서 다룬다).
        assertNull(PaymentSmsParser.parseLine("SKT 요금 55,000원 결제"))
    }

    @Test
    fun `사전에 없는 서비스도 정기결제라는 말이 있으면 이름을 뽑아낸다`() {
        val parsed = PaymentSmsParser.parseLine("OO교육 정기결제 9,900원")
        assertNull(parsed?.catalogId)
        assertEquals("OO교육", parsed?.serviceName)
        assertEquals(9_900, parsed?.amountKrw)
    }

    @Test
    fun `여러 줄을 한꺼번에 분석한다`() {
        val text = """
            12/08 09:15 유튜브프리미엄 14,900원 승인 (잔액 1,234,567원)
            쿠팡와우 멤버십 월 4,990원 자동결제
            넷플릭스 17,000원 승인
            네이버플러스 멤버십 4,900원 청구
            ChatGPT Plus ${'$'}20.00 결제
        """.trimIndent()
        val report = PaymentSmsParser.parseBatch(text)
        assertEquals(5, report.payments.size)
        assertEquals(0, report.duplicateCount)
        assertTrue(report.skippedLines.isEmpty())
    }

    @Test
    fun `같은 결제가 두 번 붙으면 한 번만 남긴다`() {
        val text = "넷플릭스 17,000원 승인\n넷플릭스 17,000원 승인"
        val report = PaymentSmsParser.parseBatch(text)
        assertEquals(1, report.payments.size)
        assertEquals(1, report.duplicateCount)
    }

    @Test
    fun `빈 줄과 잡음은 건너뛴다`() {
        val report = PaymentSmsParser.parseBatch("\n\n스타벅스 5,600원 결제\n")
        assertTrue(report.payments.isEmpty())
        assertEquals(1, report.skippedLines.size)
    }
}
