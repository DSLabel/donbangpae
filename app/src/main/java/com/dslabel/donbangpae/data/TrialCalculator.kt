package com.dslabel.donbangpae.data

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

/**
 * 무료체험 만료 계산.
 *
 * "7일 무료체험"은 시작일 **다음 날부터** 7일이 지나면 끝난다(시작일 포함 7일).
 * 알림은 만료 하루 전 오전 9시에 보낸다. 그 시각이 이미 지났고 아직 만료 전이라면
 * 1분 뒤에 바로 보낸다(이미 6일이 지난 체험을 오늘 등록해도 알림을 놓치지 않게).
 */
object TrialCalculator {

    const val DEFAULT_ALARM_HOUR = 9

    fun endDate(start: LocalDate, trialDays: Int): LocalDate =
        start.plusDays(trialDays.toLong())

    fun daysLeft(endDate: LocalDate, today: LocalDate): Int =
        ChronoUnit.DAYS.between(today, endDate).toInt()

    /** 만료 하루 전 오전 9시. 그 시각이 지났으면 [now] + 1분, 이미 만료됐으면 null. */
    fun alarmAt(
        endDate: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault(),
        now: ZonedDateTime = ZonedDateTime.now(zoneId),
        hour: Int = DEFAULT_ALARM_HOUR
    ): ZonedDateTime? {
        val end = endDate.atStartOfDay(zoneId)
        if (!end.isAfter(now)) return null
        val planned = endDate.minusDays(1).atTime(LocalTime.of(hour, 0)).atZone(zoneId)
        return if (planned.isAfter(now)) planned else now.plusMinutes(1)
    }

    /** 화면에 보여줄 "D-3 · 3일 뒤 만료" 문구. */
    fun dDayLabel(endDate: LocalDate, today: LocalDate): String {
        val left = daysLeft(endDate, today)
        return when {
            left > 0 -> "D-$left"
            left == 0 -> "D-DAY"
            else -> "만료됨"
        }
    }

    fun koreanLabel(endDate: LocalDate, today: LocalDate): String {
        val left = daysLeft(endDate, today)
        return when {
            left > 1 -> "${left}일 뒤 만료"
            left == 1 -> "내일 만료"
            left == 0 -> "오늘 만료"
            else -> "${-left}일 전 만료"
        }
    }
}
