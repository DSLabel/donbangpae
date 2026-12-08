package com.dslabel.donbangpae

import com.dslabel.donbangpae.data.BillingCycle
import com.dslabel.donbangpae.data.Subscription
import com.dslabel.donbangpae.data.SubscriptionAnalytics
import com.dslabel.donbangpae.data.SubscriptionCodec
import com.dslabel.donbangpae.data.SubscriptionStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class SubscriptionDataTest {

    private fun sub(
        id: String = "a",
        name: String = "넷플릭스",
        amount: Int = 17_000,
        cycle: BillingCycle = BillingCycle.MONTHLY,
        status: SubscriptionStatus = SubscriptionStatus.ACTIVE,
        started: LocalDate? = LocalDate.of(2026, 1, 15),
        trialEnd: LocalDate? = null
    ) = Subscription(
        id = id,
        name = name,
        amountKrw = amount,
        cycle = cycle,
        status = status,
        startedEpochDay = started?.toEpochDay(),
        trialEndEpochDay = trialEnd?.toEpochDay()
    )

    @Test
    fun `월 결제와 연 결제를 같은 기준으로 합산한다`() {
        val list = listOf(
            sub(id = "1", amount = 17_000, cycle = BillingCycle.MONTHLY),
            sub(id = "2", amount = 149_000, cycle = BillingCycle.YEARLY),
            sub(id = "3", amount = 9_900, cycle = BillingCycle.MONTHLY, status = SubscriptionStatus.CANCELED)
        )
        // 17,000 + 149,000/12 = 17,000 + 12,416 = 29,416
        assertEquals(29_416, SubscriptionAnalytics.activeMonthly(list))
        assertEquals(204_000 + 149_000, SubscriptionAnalytics.activeAnnual(list))
        assertEquals(9_900 * 12, SubscriptionAnalytics.defendedAnnual(list))
    }

    @Test
    fun `무료체험은 월 합계에서 빠지고 예정 금액으로 따로 잡힌다`() {
        val list = listOf(
            sub(id = "1", amount = 17_000, status = SubscriptionStatus.TRIAL, trialEnd = LocalDate.of(2026, 12, 15))
        )
        assertEquals(0, SubscriptionAnalytics.activeMonthly(list))
        assertEquals(17_000, SubscriptionAnalytics.pendingTrialMonthly(list))
    }

    @Test
    fun `다음 결제일은 시작일의 일자를 따라간다`() {
        val s = sub(started = LocalDate.of(2026, 1, 15))
        assertEquals(LocalDate.of(2026, 3, 15), s.nextChargeDate(LocalDate.of(2026, 2, 20)))
        assertEquals(LocalDate.of(2026, 1, 15), s.nextChargeDate(LocalDate.of(2026, 1, 1)))
    }

    @Test
    fun `31일 결제는 짧은 달에서 말일로 당긴다`() {
        val s = sub(started = LocalDate.of(2026, 1, 31))
        assertEquals(LocalDate.of(2026, 2, 28), s.nextChargeDate(LocalDate.of(2026, 2, 1)))
        assertEquals(LocalDate.of(2026, 3, 31), s.nextChargeDate(LocalDate.of(2026, 3, 1)))
    }

    @Test
    fun `무료체험 중이면 다음 결제일은 체험 종료일`() {
        val s = sub(status = SubscriptionStatus.TRIAL, trialEnd = LocalDate.of(2026, 12, 15))
        assertEquals(LocalDate.of(2026, 12, 15), s.nextChargeDate(LocalDate.of(2026, 12, 8)))
    }

    @Test
    fun `가장 급한 무료체험을 찾는다`() {
        val list = listOf(
            sub(id = "1", status = SubscriptionStatus.TRIAL, trialEnd = LocalDate.of(2026, 12, 20)),
            sub(id = "2", status = SubscriptionStatus.TRIAL, trialEnd = LocalDate.of(2026, 12, 14)),
            sub(id = "3", status = SubscriptionStatus.TRIAL, trialEnd = LocalDate.of(2026, 12, 1))
        )
        assertEquals("2", SubscriptionAnalytics.nextTrial(list, LocalDate.of(2026, 12, 8))?.id)
    }

    @Test
    fun `해지 처리하면 해지일이 남고 방어 금액에 들어간다`() {
        val canceled = SubscriptionAnalytics.canceled(sub(amount = 9_900), LocalDate.of(2026, 12, 8))
        assertEquals(SubscriptionStatus.CANCELED, canceled.status)
        assertEquals(LocalDate.of(2026, 12, 8).toEpochDay(), canceled.canceledEpochDay)
        assertEquals(118_800, SubscriptionAnalytics.defendedAnnual(listOf(canceled)))
    }

    @Test
    fun `저장했다 읽으면 탭과 줄바꿈이 든 메모까지 그대로다`() {
        val original = listOf(
            sub(id = "x1").copy(memo = "카드\t결제\n다음 달 확인 \\ 완료"),
            sub(id = "x2", name = "쿠팡 와우", amount = 4_990, status = SubscriptionStatus.CANCELED)
                .copy(canceledEpochDay = 20_000L)
        )
        val decoded = SubscriptionCodec.decode(SubscriptionCodec.encode(original))
        assertEquals(original, decoded)
    }

    @Test
    fun `빈 문자열이나 깨진 줄은 빈 목록으로 읽는다`() {
        assertTrue(SubscriptionCodec.decode(null).isEmpty())
        assertTrue(SubscriptionCodec.decode("").isEmpty())
        assertTrue(SubscriptionCodec.decode("v1\n깨진줄").isEmpty())
    }
}
