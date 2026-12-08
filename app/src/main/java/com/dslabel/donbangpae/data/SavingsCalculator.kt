package com.dslabel.donbangpae.data

/**
 * 통신비·고정비 절약 계산.
 *
 * 알뜰폰 요금은 통신 3사 대비 평균 3~4만원 저렴하지만, 사람마다 데이터 사용량이 달라
 * "평균 15,000원"을 기본값으로 두고 사용자가 직접 바꿀 수 있게 한다.
 */
object SavingsCalculator {

    const val DEFAULT_MVNO_MONTHLY = 15_000

    fun monthlySaving(currentMonthly: Int, mvnoMonthly: Int = DEFAULT_MVNO_MONTHLY): Int =
        maxOf(0, currentMonthly - mvnoMonthly)

    fun annualSaving(currentMonthly: Int, mvnoMonthly: Int = DEFAULT_MVNO_MONTHLY): Int =
        monthlySaving(currentMonthly, mvnoMonthly) * 12

    fun threeYearSaving(currentMonthly: Int, mvnoMonthly: Int = DEFAULT_MVNO_MONTHLY): Int =
        annualSaving(currentMonthly, mvnoMonthly) * 3

    /** 휴대폰 요금 → 알뜰폰 전환 추천 등급(데이터 사용량을 모르므로 금액 기준으로만 판단). */
    fun mvnoRecommendation(currentMonthly: Int): String = when {
        currentMonthly <= 0 -> "요금을 입력하면 절약액을 계산해 드려요."
        currentMonthly < 20_000 -> "이미 저렴한 요금제예요. 알뜰폰으로 바꿔도 차이가 작습니다."
        currentMonthly < 45_000 -> "알뜰폰 전환 시 연간 20만원 안팎을 아낄 수 있어요."
        currentMonthly < 70_000 -> "알뜰폰 전환 효과가 큰 구간이에요. 연간 50만원 이상 차이가 납니다."
        else -> "고요금제입니다. 알뜰폰 + 데이터 쉐어링 조합으로 연간 70만원 이상 아낄 수 있어요."
    }
}
