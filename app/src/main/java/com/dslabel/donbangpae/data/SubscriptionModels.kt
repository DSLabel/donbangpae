package com.dslabel.donbangpae.data

import java.time.LocalDate

/** 결제 주기. */
enum class BillingCycle {
    MONTHLY,
    YEARLY;

    val label: String
        get() = when (this) {
            MONTHLY -> "월"
            YEARLY -> "연"
        }
}

/** 구독 상태. TRIAL 은 "무료체험 중"이라 아직 돈이 나가지 않지만, 끝나면 결제가 시작된다. */
enum class SubscriptionStatus {
    ACTIVE,
    TRIAL,
    CANCELED
}

/**
 * 돈방패가 지키는 구독 한 건.
 *
 * 금액은 항상 **원(KRW)** 으로 저장하고, 주기는 [BillingCycle] 로만 구분한다.
 * 날짜는 시간대 문제를 피하려고 `LocalDate.toEpochDay()` 값으로 보관한다.
 */
data class Subscription(
    val id: String,
    val catalogId: String? = null,
    val name: String,
    val amountKrw: Int,
    val cycle: BillingCycle = BillingCycle.MONTHLY,
    val startedEpochDay: Long? = null,
    val trialEndEpochDay: Long? = null,
    val status: SubscriptionStatus = SubscriptionStatus.ACTIVE,
    val canceledEpochDay: Long? = null,
    val memo: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    /** 한 달 기준 환산액(연간 결제는 12로 나눈 값). */
    val monthlyKrw: Int
        get() = when (cycle) {
            BillingCycle.MONTHLY -> amountKrw
            BillingCycle.YEARLY -> amountKrw / 12
        }

    /** 1년 기준 환산액(월 결제는 12를 곱한 값). */
    val annualKrw: Int
        get() = when (cycle) {
            BillingCycle.MONTHLY -> amountKrw * 12
            BillingCycle.YEARLY -> amountKrw
        }

    val trialEndDate: LocalDate?
        get() = trialEndEpochDay?.let { LocalDate.ofEpochDay(it) }

    val startedDate: LocalDate?
        get() = startedEpochDay?.let { LocalDate.ofEpochDay(it) }

    val isAlive: Boolean
        get() = status != SubscriptionStatus.CANCELED

    /**
     * 오늘 기준 다음 결제일. 시작일의 "일"을 기준으로 매달 같은 날에 결제된다고 본다
     * (31일 결제 구독은 짧은 달에서 그 달 마지막 날로 당긴다).
     */
    fun nextChargeDate(today: LocalDate = LocalDate.now()): LocalDate? {
        if (!isAlive) return null
        trialEndDate?.let { trialEnd ->
            if (status == SubscriptionStatus.TRIAL && !trialEnd.isBefore(today)) return trialEnd
        }
        val start = startedDate ?: return null
        if (start.isAfter(today)) return start
        val anchorDay = start.dayOfMonth
        val stepMonths = if (cycle == BillingCycle.MONTHLY) 1 else 12
        var cursor = start
        // 하루씩 도는 대신 달 단위로만 건너뛴다. 5000회는 400년치라 사실상 무한 루프 방지용.
        repeat(5000) {
            val totalMonths = cursor.year * 12 + (cursor.monthValue - 1) + stepMonths
            val y = totalMonths / 12
            val m = totalMonths % 12 + 1
            val d = minOf(anchorDay, LocalDate.of(y, m, 1).lengthOfMonth())
            cursor = LocalDate.of(y, m, d)
            if (!cursor.isBefore(today)) return cursor
        }
        return null
    }
}

/** 구독 목록을 요약하는 계산 모음. 화면과 테스트가 같은 함수를 쓴다. */
object SubscriptionAnalytics {

    /** 지금 실제로 돈이 나가고 있는 구독의 월 합계. */
    fun activeMonthly(list: Iterable<Subscription>): Int =
        list.filter { it.status == SubscriptionStatus.ACTIVE }.sumOf { it.monthlyKrw }

    /** 지금 나가는 구독의 연 합계. */
    fun activeAnnual(list: Iterable<Subscription>): Int =
        list.filter { it.status == SubscriptionStatus.ACTIVE }.sumOf { it.annualKrw }

    /** 무료체험이라 아직 0원이지만, 끝나면 시작될 월 결제액. */
    fun pendingTrialMonthly(list: Iterable<Subscription>): Int =
        list.filter { it.status == SubscriptionStatus.TRIAL }.sumOf { it.monthlyKrw }

    /** 해지 완료 체크로 실제로 막아낸 연간 금액. */
    fun defendedAnnual(list: Iterable<Subscription>): Int =
        list.filter { it.status == SubscriptionStatus.CANCELED }.sumOf { it.annualKrw }

    /** 오늘 이후 만료되는 무료체험 중 가장 급한 것. */
    fun nextTrial(list: Iterable<Subscription>, today: LocalDate = LocalDate.now()): Subscription? =
        list.filter { it.status == SubscriptionStatus.TRIAL }
            .mapNotNull { sub -> sub.trialEndDate?.let { sub to it } }
            .filter { (_, end) -> !end.isBefore(today) }
            .minByOrNull { (_, end) -> end.toEpochDay() }
            ?.first

    /** 무료체험 만료까지 남은 일수(오늘이면 0, 이미 지났으면 음수). */
    fun daysLeft(sub: Subscription, today: LocalDate = LocalDate.now()): Int? =
        sub.trialEndDate?.let { java.time.temporal.ChronoUnit.DAYS.between(today, it).toInt() }

    /** 해지 완료 처리: 상태를 CANCELED 로 바꾸고 해지일을 남긴다. */
    fun canceled(sub: Subscription, today: LocalDate = LocalDate.now()): Subscription =
        sub.copy(status = SubscriptionStatus.CANCELED, canceledEpochDay = today.toEpochDay())
}
