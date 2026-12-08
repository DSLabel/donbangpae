package com.dslabel.donbangpae

import com.dslabel.donbangpae.data.AffiliateKind
import com.dslabel.donbangpae.data.AffiliateMatcher
import com.dslabel.donbangpae.data.GrowthPolicy
import com.dslabel.donbangpae.data.Plan
import com.dslabel.donbangpae.data.SavingsCalculator
import com.dslabel.donbangpae.data.Subscription
import com.dslabel.donbangpae.data.SubscriptionCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Test

class CatalogAndGrowthTest {

    @Test
    fun `해지 가이드가 15개 이상이고 모두 3단계와 공식 주소를 가진다`() {
        assertTrue(SubscriptionCatalog.all.size >= 15)
        SubscriptionCatalog.all.forEach { entry ->
            assertEquals("${entry.id} 단계 수", 3, entry.steps.size)
            assertTrue(entry.cancelUrl.startsWith("https://"))
            assertTrue(entry.aliases.isNotEmpty())
        }
    }

    @Test
    fun `id 와 별칭이 겹치지 않는다`() {
        val ids = SubscriptionCatalog.all.map { it.id }
        assertEquals(ids.size, ids.toSet().size)

        // 같은 서비스 안에서 "유튜브 프리미엄"/"유튜브프리미엄"처럼 표기만 다른 별칭은 허용하되,
        // 서로 다른 서비스가 같은 별칭을 쓰면 문자 분석이 엉뚱한 구독을 만든다.
        val owner = mutableMapOf<String, String>()
        SubscriptionCatalog.all.forEach { entry ->
            entry.aliases.forEach { alias ->
                val key = alias.lowercase().replace(" ", "")
                val previous = owner.put(key, entry.id)
                assertTrue("별칭 '$alias' 이 ${entry.id} 와 겹칩니다", previous == null || previous == entry.id)
            }
        }
    }

    @Test
    fun `결제 문자 별칭으로 서비스를 찾는다`() {
        assertEquals("netflix", SubscriptionCatalog.match("넷플릭스 17,000원")!!.id)
        assertEquals("youtube_premium", SubscriptionCatalog.match("YouTube Premium 결제")!!.id)
        assertEquals("youtube_music", SubscriptionCatalog.match("유튜브 뮤직 8,690원")!!.id)
        assertEquals("tving", SubscriptionCatalog.match("TVING 정기결제")!!.id)
        assertEquals("google_one", SubscriptionCatalog.match("Google One 2,400원")!!.id)
    }

    @Test
    fun `구글 플레이 정기결제 주소`() {
        assertEquals("https://play.google.com/store/account/subscriptions", SubscriptionCatalog.PLAY_SUBSCRIPTIONS_URL)
    }

    @Test
    fun `광고 제거 제안은 성과 행동 2회부터`() {
        assertFalse(GrowthPolicy.shouldOfferLifetime(Plan.FREE, 1))
        assertTrue(GrowthPolicy.shouldOfferLifetime(Plan.FREE, 2))
        assertFalse(GrowthPolicy.shouldOfferLifetime(Plan.LIFETIME, 10))
    }

    @Test
    fun `두 번째 무료체험 알림부터 Pro 안내`() {
        assertFalse(GrowthPolicy.trialAlarmNeedsPro(Plan.FREE, 0))
        assertTrue(GrowthPolicy.trialAlarmNeedsPro(Plan.FREE, 1))
        assertFalse(GrowthPolicy.trialAlarmNeedsPro(Plan.PRO_MONTHLY, 5))
    }

    @Test
    fun `공유 문구에 개수와 금액이 들어간다`() {
        val text = GrowthPolicy.shareText(canceledCount = 3, defendedAnnual = 357_600)
        assertTrue(text.contains("3개"))
        assertTrue(text.contains("357,600원"))
        assertTrue(text.contains("방어 성공"))
    }

    @Test
    fun `제휴 카드는 카테고리에 맞춰 하나만 고른다`() {
        assertEquals(AffiliateKind.MVNO, AffiliateMatcher.offerForCategories(listOf("통신")).kind)
        assertEquals(AffiliateKind.CASHBACK_CARD, AffiliateMatcher.offerForCategories(listOf("동영상", "동영상")).kind)
        assertEquals(AffiliateKind.SUBSCRIPTION_MANAGER, AffiliateMatcher.offerForCategories(listOf("음악", "음악")).kind)
        assertEquals(AffiliateKind.SAVINGS_ACCOUNT, AffiliateMatcher.offerForCategories(emptyList()).kind)
    }

    @Test
    fun `해지한 통신 부가서비스에는 알뜰폰 카드`() {
        val sub = Subscription(
            id = "s", catalogId = "skt_addon", name = "SKT 부가서비스", amountKrw = 3_300
        )
        assertEquals(AffiliateKind.MVNO, AffiliateMatcher.offerFor(sub).kind)
        assertNotNull(AffiliateMatcher.offerFor(sub).url)
    }

    @Test
    fun `확정 가격은 3단 사다리`() {
        assertEquals(1_500, Plan.PRO_MONTHLY.priceKrw)
        assertEquals(3_500, Plan.PRO_YEARLY.priceKrw)
        assertEquals(6_000, Plan.LIFETIME.priceKrw)
        assertTrue(Plan.LIFETIME.recommended)
        assertTrue(Plan.PRO_YEARLY.description.isNotEmpty())
        assertEquals(291, 3_500 / 12) // "월 291원 꼴" 표기
    }

    @Test
    fun `알뜰폰 절약 계산`() {
        assertEquals(50_000, SavingsCalculator.monthlySaving(65_000, 15_000))
        assertEquals(600_000, SavingsCalculator.annualSaving(65_000, 15_000))
        assertEquals(1_800_000, SavingsCalculator.threeYearSaving(65_000, 15_000))
        assertEquals(0, SavingsCalculator.monthlySaving(10_000, 15_000))
        assertTrue(SavingsCalculator.mvnoRecommendation(65_000).contains("50만원"))
    }
}
