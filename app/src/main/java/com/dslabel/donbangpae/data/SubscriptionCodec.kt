package com.dslabel.donbangpae.data

/**
 * 구독 목록을 앱 안(SharedPreferences)에 저장하기 위한 아주 작은 텍스트 코덱.
 *
 * JSON 라이브러리를 넣지 않아도 되고, 탭·줄바꿈이 든 메모도 깨지지 않는다.
 * 형식: `v1` 머리줄 + 레코드마다 탭으로 구분한 한 줄. 역슬래시·탭·줄바꿈은 이스케이프한다.
 */
object SubscriptionCodec {

    private const val VERSION = "v1"
    private const val FIELD_COUNT = 11

    fun encode(list: List<Subscription>): String = buildString {
        append(VERSION).append('\n')
        list.forEach { sub ->
            append(
                listOf(
                    sub.id,
                    sub.catalogId ?: "",
                    sub.name,
                    sub.amountKrw.toString(),
                    sub.cycle.name,
                    sub.startedEpochDay?.toString() ?: "",
                    sub.trialEndEpochDay?.toString() ?: "",
                    sub.status.name,
                    sub.canceledEpochDay?.toString() ?: "",
                    sub.memo,
                    sub.createdAtMillis.toString()
                ).joinToString("\t") { escape(it) }
            ).append('\n')
        }
    }

    fun decode(text: String?): List<Subscription> {
        if (text.isNullOrBlank()) return emptyList()
        val lines = text.split('\n')
        // 첫 줄이 버전 표시가 아니면(이전 형식) 전체를 레코드로 본다.
        val body = if (lines.firstOrNull() == VERSION) lines.drop(1) else lines
        return body.mapNotNull { decodeLine(it) }
    }

    private fun decodeLine(line: String): Subscription? {
        if (line.isBlank()) return null
        val parts = line.split('\t').map { unescape(it) }
        if (parts.size < 10) return null
        val amount = parts[3].toIntOrNull() ?: return null
        return Subscription(
            id = parts[0],
            catalogId = parts[1].ifBlank { null },
            name = parts[2],
            amountKrw = amount,
            cycle = runCatching { BillingCycle.valueOf(parts[4]) }.getOrDefault(BillingCycle.MONTHLY),
            startedEpochDay = parts[5].toLongOrNull(),
            trialEndEpochDay = parts[6].toLongOrNull(),
            status = runCatching { SubscriptionStatus.valueOf(parts[7]) }.getOrDefault(SubscriptionStatus.ACTIVE),
            canceledEpochDay = parts[8].toLongOrNull(),
            memo = parts[9],
            createdAtMillis = parts.getOrNull(10)?.toLongOrNull() ?: 0L
        )
    }

    private fun escape(value: String): String = buildString {
        value.forEach { ch ->
            when (ch) {
                '\\' -> append("\\\\")
                '\t' -> append("\\t")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                else -> append(ch)
            }
        }
    }

    private fun unescape(value: String): String = buildString {
        var i = 0
        while (i < value.length) {
            val ch = value[i]
            if (ch == '\\' && i + 1 < value.length) {
                when (value[i + 1]) {
                    't' -> append('\t')
                    'n' -> append('\n')
                    'r' -> append('\r')
                    '\\' -> append('\\')
                    else -> append(value[i + 1])
                }
                i += 2
            } else {
                append(ch)
                i++
            }
        }
    }
}
