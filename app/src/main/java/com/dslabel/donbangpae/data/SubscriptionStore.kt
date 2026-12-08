package com.dslabel.donbangpae.data

import android.content.Context

/**
 * 기기 안에만 저장하는 설정·구독 보관소(SharedPreferences).
 * 서버도, 계정도 없다. 앱을 지우면 기록도 같이 사라진다.
 */
class SubscriptionStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadSubscriptions(): List<Subscription> =
        SubscriptionCodec.decode(prefs.getString(KEY_SUBSCRIPTIONS, null))

    fun saveSubscriptions(list: List<Subscription>) {
        prefs.edit().putString(KEY_SUBSCRIPTIONS, SubscriptionCodec.encode(list)).apply()
    }

    var bigFont: Boolean
        get() = prefs.getBoolean(KEY_BIG_FONT, false)
        set(value) = prefs.edit().putBoolean(KEY_BIG_FONT, value).apply()

    var phoneBill: Int
        get() = prefs.getInt(KEY_PHONE_BILL, 0)
        set(value) = prefs.edit().putInt(KEY_PHONE_BILL, value).apply()

    var plan: Plan
        get() = runCatching { Plan.valueOf(prefs.getString(KEY_PLAN, Plan.FREE.name) ?: Plan.FREE.name) }
            .getOrDefault(Plan.FREE)
        set(value) = prefs.edit().putString(KEY_PLAN, value.name).apply()

    var trialAlarmEnabled: Boolean
        get() = prefs.getBoolean(KEY_TRIAL_ALARM, true)
        set(value) = prefs.edit().putBoolean(KEY_TRIAL_ALARM, value).apply()

    /** 해지 완료 횟수 — 광고 제거 평생권 제안 타이밍에 쓴다. */
    var cancelCompletedCount: Int
        get() = prefs.getInt(KEY_CANCEL_COUNT, 0)
        set(value) = prefs.edit().putInt(KEY_CANCEL_COUNT, value).apply()

    /** 절약 계산을 끝낸 횟수 — 역시 제안 타이밍에만 쓴다. */
    var calcCompletedCount: Int
        get() = prefs.getInt(KEY_CALC_COUNT, 0)
        set(value) = prefs.edit().putInt(KEY_CALC_COUNT, value).apply()

    val completedActions: Int
        get() = cancelCompletedCount + calcCompletedCount

    private companion object {
        const val PREFS_NAME = "donbangpae_prefs"
        const val KEY_SUBSCRIPTIONS = "subscriptions_v1"
        const val KEY_BIG_FONT = "big_font"
        const val KEY_PHONE_BILL = "phone_bill"
        const val KEY_PLAN = "plan"
        const val KEY_TRIAL_ALARM = "trial_alarm"
        const val KEY_CANCEL_COUNT = "cancel_completed_count"
        const val KEY_CALC_COUNT = "calc_completed_count"
    }
}

/** 요금제 3단 사다리. 실제 결제 연동은 스토어 등록 후 붙인다(지금은 안내만). */
enum class Plan(
    val label: String,
    val priceKrw: Int,
    val priceLabel: String,
    val description: String,
    val recommended: Boolean = false
) {
    FREE("무료", 0, "무료", "구독 정리·해지 가이드·계산기 모두 무료. 배너/타이밍 광고와 맞춤 제휴가 표시됩니다."),
    PRO_MONTHLY("월간 Pro", 1_500, "월 1,500원", "무료체험 알림 무제한. 매달 결제, 언제든 해지."),
    PRO_YEARLY("연간 패스", 3_500, "1년 3,500원", "월 291원 꼴. 무료체험 알림 무제한을 1년 내내."),
    LIFETIME(
        "평생권", 6_000, "6,000원 (1회)",
        "광고 완전 제거 + 무제한 무료체험 알림 Pro 평생 풀패키지.",
        recommended = true
    );

    val isPro: Boolean get() = this != FREE
}
