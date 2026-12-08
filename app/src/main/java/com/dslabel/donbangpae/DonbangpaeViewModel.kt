package com.dslabel.donbangpae

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.dslabel.donbangpae.data.BillingCycle
import com.dslabel.donbangpae.data.ParsedPayment
import com.dslabel.donbangpae.data.Plan
import com.dslabel.donbangpae.data.Subscription
import com.dslabel.donbangpae.data.SubscriptionAnalytics
import com.dslabel.donbangpae.data.SubscriptionStatus
import com.dslabel.donbangpae.data.SubscriptionStore
import com.dslabel.donbangpae.data.TrialCalculator
import com.dslabel.donbangpae.notify.NotificationHelper
import com.dslabel.donbangpae.notify.TrialAlarmScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate
import java.util.UUID

/**
 * 화면과 저장소 사이의 한 곳. 구독 추가·해지·무료체험 예약이 모두 여기를 지나간다.
 * 저장은 전부 기기 안(SharedPreferences)에서만 일어난다.
 */
class DonbangpaeViewModel(application: Application) : AndroidViewModel(application) {

    private val store = SubscriptionStore(application)
    private val scheduler = TrialAlarmScheduler(application)
    private val notifications = NotificationHelper(application)

    private val _subscriptions = MutableStateFlow(store.loadSubscriptions())
    val subscriptions: StateFlow<List<Subscription>> = _subscriptions.asStateFlow()

    private val _bigFont = MutableStateFlow(store.bigFont)
    val bigFont: StateFlow<Boolean> = _bigFont.asStateFlow()

    private val _phoneBill = MutableStateFlow(store.phoneBill)
    val phoneBill: StateFlow<Int> = _phoneBill.asStateFlow()

    private val _plan = MutableStateFlow(store.plan)
    val plan: StateFlow<Plan> = _plan.asStateFlow()

    /** 해지 완료 + 절약 계산을 끝낸 총 횟수(광고 제거 평생권을 꺼낼 타이밍 판단). */
    private val _completedActions = MutableStateFlow(store.completedActions)
    val completedActions: StateFlow<Int> = _completedActions.asStateFlow()

    init {
        notifications.ensureChannel()
        // 앱을 다시 열 때 예약이 살아 있는지 확인해 둔다(재부팅·강제 종료 대비).
        scheduler.rescheduleAll()
    }

    // ---------------------------------------------------------------- 구독 추가

    fun addSubscription(
        name: String,
        amountKrw: Int,
        cycle: BillingCycle = BillingCycle.MONTHLY,
        catalogId: String? = null,
        startedAt: LocalDate = LocalDate.now(),
        trialDays: Int? = null,
        memo: String = ""
    ): Subscription {
        val cleanName = name.trim().ifEmpty { "이름 없는 구독" }
        val safeAmount = maxOf(0, amountKrw)
        val sub = Subscription(
            id = UUID.randomUUID().toString(),
            catalogId = catalogId,
            name = cleanName,
            amountKrw = safeAmount,
            cycle = cycle,
            startedEpochDay = startedAt.toEpochDay(),
            trialEndEpochDay = trialDays?.let { TrialCalculator.endDate(startedAt, it).toEpochDay() },
            status = if (trialDays != null) SubscriptionStatus.TRIAL else SubscriptionStatus.ACTIVE,
            memo = memo
        )
        persist(_subscriptions.value + sub)
        if (sub.status == SubscriptionStatus.TRIAL) scheduler.schedule(sub)
        return sub
    }

    /** 문자 분석 결과를 목록에 넣는다. 이미 같은 서비스·같은 금액이 있으면 건너뛴다. */
    fun addParsed(payments: List<ParsedPayment>, startedAt: LocalDate = LocalDate.now()): Int {
        val current = _subscriptions.value
        val existing = current.map { "${it.name}|${it.amountKrw}" }.toMutableSet()
        val additions = mutableListOf<Subscription>()
        payments.forEach { payment ->
            val key = "${payment.serviceName}|${payment.amountKrw}"
            if (!existing.add(key)) return@forEach
            additions += Subscription(
                id = UUID.randomUUID().toString(),
                catalogId = payment.catalogId,
                name = payment.serviceName,
                amountKrw = payment.amountKrw,
                cycle = payment.cycle,
                startedEpochDay = startedAt.toEpochDay(),
                status = SubscriptionStatus.ACTIVE,
                memo = if (payment.estimated) "달러 결제 환산(환율 1,400원 기준)" else ""
            )
        }
        if (additions.isNotEmpty()) persist(current + additions)
        return additions.size
    }

    // ---------------------------------------------------------------- 상태 변경

    /** "해지 완료" 체크. 해지일을 남기고, 연간 방어액 계산에 들어간다. */
    fun markCanceled(id: String): Subscription? {
        val target = _subscriptions.value.firstOrNull { it.id == id } ?: return null
        val updated = SubscriptionAnalytics.canceled(target)
        scheduler.cancel(id)
        persist(_subscriptions.value.map { if (it.id == id) updated else it })
        store.cancelCompletedCount = store.cancelCompletedCount + 1
        _completedActions.value = store.completedActions
        return updated
    }

    fun restore(id: String): Subscription? {
        val target = _subscriptions.value.firstOrNull { it.id == id } ?: return null
        val restored = target.copy(status = SubscriptionStatus.ACTIVE, canceledEpochDay = null)
        persist(_subscriptions.value.map { if (it.id == id) restored else it })
        return restored
    }

    fun delete(id: String) {
        scheduler.cancel(id)
        persist(_subscriptions.value.filterNot { it.id == id })
    }

    // ---------------------------------------------------------------- 알림

    fun scheduleTrialAlarm(sub: Subscription): Boolean = scheduler.schedule(sub)

    fun previewNotification(name: String = "넷플릭스") = notifications.showPreview(name)

    /** 지금 등록된 무료체험 개수(첫 1개는 무료, 2개째부터 Pro 안내). */
    fun trialCount(): Int = _subscriptions.value.count { it.status == SubscriptionStatus.TRIAL }

    /** 절약 계산을 끝냈을 때 호출 — 광고 제안 타이밍 카운터만 올린다. */
    fun recordCalcCompleted() {
        store.calcCompletedCount = store.calcCompletedCount + 1
        _completedActions.value = store.completedActions
    }

    /** 해지한 구독들의 카테고리 — 제휴 카드 매칭용. */
    fun canceledCategories(): List<String> = _subscriptions.value
        .filter { it.status == SubscriptionStatus.CANCELED }
        .mapNotNull { com.dslabel.donbangpae.data.SubscriptionCatalog.byId(it.catalogId)?.category }

    fun shareSummary(monthlyCut: Int = 0): String = com.dslabel.donbangpae.data.GrowthPolicy.shareText(
        canceledCount = _subscriptions.value.count { it.status == SubscriptionStatus.CANCELED },
        defendedAnnual = SubscriptionAnalytics.defendedAnnual(_subscriptions.value),
        monthlyCut = monthlyCut
    )

    // ---------------------------------------------------------------- 설정

    fun setBigFont(enabled: Boolean) {
        _bigFont.value = enabled
        store.bigFont = enabled
    }

    fun setPhoneBill(amount: Int) {
        val safe = maxOf(0, amount)
        _phoneBill.value = safe
        store.phoneBill = safe
    }

    fun setPlan(plan: Plan) {
        _plan.value = plan
        store.plan = plan
    }

    private fun persist(list: List<Subscription>) {
        _subscriptions.value = list.sortedByDescending { it.createdAtMillis }
        store.saveSubscriptions(_subscriptions.value)
    }
}
