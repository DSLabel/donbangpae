package com.dslabel.donbangpae

import com.dslabel.donbangpae.data.TrialCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class TrialCalculatorTest {

    private val seoul: ZoneId = ZoneId.of("Asia/Seoul")

    @Test
    fun `7일 무료체험은 시작일에서 7일 뒤에 끝난다`() {
        val start = LocalDate.of(2026, 12, 8)
        assertEquals(LocalDate.of(2026, 12, 15), TrialCalculator.endDate(start, 7))
    }

    @Test
    fun `남은 일수와 D-day 표시`() {
        val end = LocalDate.of(2026, 12, 15)
        assertEquals(7, TrialCalculator.daysLeft(end, LocalDate.of(2026, 12, 8)))
        assertEquals(1, TrialCalculator.daysLeft(end, LocalDate.of(2026, 12, 14)))
        assertEquals(0, TrialCalculator.daysLeft(end, LocalDate.of(2026, 12, 15)))
        assertEquals(-2, TrialCalculator.daysLeft(end, LocalDate.of(2026, 12, 17)))

        assertEquals("D-7", TrialCalculator.dDayLabel(end, LocalDate.of(2026, 12, 8)))
        assertEquals("D-1", TrialCalculator.dDayLabel(end, LocalDate.of(2026, 12, 14)))
        assertEquals("D-DAY", TrialCalculator.dDayLabel(end, LocalDate.of(2026, 12, 15)))
        assertEquals("만료됨", TrialCalculator.dDayLabel(end, LocalDate.of(2026, 12, 16)))
        assertEquals("내일 만료", TrialCalculator.koreanLabel(end, LocalDate.of(2026, 12, 14)))
    }

    @Test
    fun `알림은 만료 하루 전 오전 9시`() {
        val now = LocalDateTime.of(2026, 12, 8, 10, 0).atZone(seoul)
        val alarm = TrialCalculator.alarmAt(LocalDate.of(2026, 12, 15), seoul, now)
        assertEquals(LocalDateTime.of(2026, 12, 14, 9, 0).atZone(seoul), alarm)
    }

    @Test
    fun `알림 시각이 이미 지났으면 1분 뒤에 보낸다`() {
        val now = LocalDateTime.of(2026, 12, 14, 12, 0).atZone(seoul)
        val alarm = TrialCalculator.alarmAt(LocalDate.of(2026, 12, 15), seoul, now)
        assertTrue(alarm!!.isAfter(now))
        assertEquals(1L, java.time.Duration.between(now, alarm).toMinutes())
    }

    @Test
    fun `이미 만료된 체험은 알림을 잡지 않는다`() {
        val now = LocalDateTime.of(2026, 12, 20, 10, 0).atZone(seoul)
        assertNull(TrialCalculator.alarmAt(LocalDate.of(2026, 12, 15), seoul, now))
    }
}
