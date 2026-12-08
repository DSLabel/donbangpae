package com.dslabel.donbangpae.data

/** 제휴(CPA) 슬롯 종류. 지금은 문구·매칭만 하고 링크는 제휴 계약 후 채운다. */
enum class AffiliateKind {
    MVNO,
    CASHBACK_CARD,
    SAVINGS_ACCOUNT,
    SUBSCRIPTION_MANAGER
}

data class AffiliateOffer(
    val kind: AffiliateKind,
    val title: String,
    val body: String,
    val cta: String,
    val url: String?,
    val badge: String
)

/**
 * 방금 해지했거나 계산한 **그 카테고리**에 맞는 제휴 카드 하나만 고른다.
 *
 * · 통신 부가서비스 → 알뜰폰 요금제 비교
 * · OTT 2개 이상 → 구독료 캐시백 카드
 * · 음악 2개 이상 → 구독 통합 관리
 * · 그 외 → 아낀 돈 모으는 절약 적금
 */
object AffiliateMatcher {

    private const val MVNO_URL = "https://www.mvnohub.kr/"

    private val MVNO = AffiliateOffer(
        kind = AffiliateKind.MVNO,
        title = "같은 데이터, 월 3만원 아끼는 알뜰폰",
        body = "지금 쓰는 통신사 요금과 비교하면 답이 보여요. 번호 이동 없이 요금제만 바꿀 수 있습니다.",
        cta = "알뜰폰 요금 비교",
        url = MVNO_URL,
        badge = "제휴"
    )

    private val CASHBACK = AffiliateOffer(
        kind = AffiliateKind.CASHBACK_CARD,
        title = "OTT 결제 10% 돌려받는 카드",
        body = "넷플릭스·유튜브·티빙 결제액을 매달 캐시백. 구독을 끊지 않고도 아끼는 방법.",
        cta = "캐시백 카드 보기",
        url = null,
        badge = "제휴 준비 중"
    )

    private val MANAGER = AffiliateOffer(
        kind = AffiliateKind.SUBSCRIPTION_MANAGER,
        title = "음악 구독 2개, 하나로 합치기",
        body = "패밀리 요금제로 묶으면 인당 결제액이 절반 가까이 줄어듭니다.",
        cta = "패밀리 요금제 알아보기",
        url = null,
        badge = "제휴 준비 중"
    )

    private val SAVINGS = AffiliateOffer(
        kind = AffiliateKind.SAVINGS_ACCOUNT,
        title = "아낀 돈이 새지 않게, 절약 적금",
        body = "매달 줄인 구독료만큼 자동이체. 1년이면 목돈이 됩니다.",
        cta = "절약 적금 보기",
        url = null,
        badge = "제휴 준비 중"
    )

    /** 카테고리 목록(해지한 구독들의 카테고리)으로 가장 맞는 카드 하나를 고른다. */
    fun offerForCategories(categories: Collection<String>): AffiliateOffer {
        val ott = categories.count { it == "동영상" }
        val music = categories.count { it == "음악" }
        return when {
            categories.any { it == "통신" } -> MVNO
            ott >= 2 -> CASHBACK
            music >= 2 -> MANAGER
            ott + music >= 2 -> CASHBACK
            else -> SAVINGS
        }
    }

    /** 구독 한 건 기준(해지 직후 카드). */
    fun offerFor(sub: Subscription): AffiliateOffer {
        val category = SubscriptionCatalog.byId(sub.catalogId)?.category ?: return SAVINGS
        return when (category) {
            "통신" -> MVNO
            "동영상" -> CASHBACK
            "음악" -> MANAGER
            else -> SAVINGS
        }
    }

    fun all(): List<AffiliateOffer> = listOf(MVNO, CASHBACK, MANAGER, SAVINGS)
}
