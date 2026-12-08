package com.dslabel.donbangpae.data

/**
 * 수익 구조의 "타이밍" 규칙.
 *
 * 광고·업그레이드는 **일이 끝난 순간**에만 꺼낸다. 앱을 열자마자, 입력 중에는 아무것도 띄우지 않는다.
 * 해지 완료나 절약 계산을 두 번 이상 해 본 사람에게만 평생권 카드를 권한다.
 *
 * 확정 가격(3단 사다리)
 *  · 월간 Pro   1,500원 / 월  — 무료체험 무제한 알림
 *  · 연간 패스  3,500원 / 년  — 월 291원 꼴
 *  · 평생권     6,000원 / 1회 — 광고 완전 제거 + 무제한 알림 평생 (추천)
 */
object GrowthPolicy {

    const val MONTHLY_PRO_PRICE_KRW = 1_500
    const val YEARLY_PASS_PRICE_KRW = 3_500
    const val LIFETIME_PRICE_KRW = 6_000

    /** 무료로 바로 쓸 수 있는 무료체험 알림 개수. 두 번째부터 Pro 안내. */
    const val FREE_TRIAL_ALARM_LIMIT = 1

    /** 해지 완료·절약 계산 같은 "성과 행동"이 2회를 넘으면 평생권 카드를 띄운다. */
    const val AD_FREE_TRIGGER_COUNT = 2

    /** 광고가 남아 있는 요금제인지(무료만 광고). */
    fun showsAds(plan: Plan): Boolean = plan == Plan.FREE

    fun shouldOfferLifetime(plan: Plan, completedActions: Int): Boolean =
        plan != Plan.LIFETIME && completedActions >= AD_FREE_TRIGGER_COUNT

    fun trialAlarmNeedsPro(plan: Plan, existingTrials: Int): Boolean =
        plan == Plan.FREE && existingTrials >= FREE_TRIAL_ALARM_LIMIT

    /** "돈방패로 연 ₩XXX,XXX 아꼈어요" 공유 문구. 카톡·문자에 그대로 붙여 넣는다. */
    fun shareText(
        canceledCount: Int,
        defendedAnnual: Int,
        monthlyCut: Int = 0,
        link: String = "https://dslabel.github.io/donbangpae"
    ): String {
        val lines = mutableListOf<String>()
        lines += "🛡️ 돈방패 성적표"
        lines += if (canceledCount > 0 && defendedAnnual > 0)
            "올해 구독 ${canceledCount}개 끊고 연 ${"%,d".format(defendedAnnual)}원 방어 성공!"
        else
            "새는 구독료, 이제 하나씩 막아 보려고요."
        if (monthlyCut > 0) {
            lines += "휴대폰 요금도 월 ${"%,d".format(monthlyCut)}원 줄였어요."
        }
        lines += "고정비는 안 쓰는 것도 돈이에요. 너도 확인해봐 → $link"
        return lines.joinToString("\n")
    }
}
