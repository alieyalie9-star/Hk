package ir.wordpath.app

import ir.wordpath.app.domain.SpacedRepetition
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class DueLabelTest {

    private fun at(date: LocalDate, time: LocalTime): Long =
        date.atTime(time).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private val today = LocalDate.now()
    private val morning = at(today, LocalTime.of(9, 0))

    @Test
    fun laterTodayIsToday() {
        assertEquals("امروز", SpacedRepetition.dueLabel(at(today, LocalTime.of(18, 0)), morning))
    }

    @Test
    fun tomorrowIsFarda() {
        assertEquals("فردا", SpacedRepetition.dueLabel(at(today.plusDays(1), LocalTime.of(9, 0)), morning))
    }

    @Test
    fun laterDaysUseTheDayCount() {
        assertEquals("تا 3 روز دیگر", SpacedRepetition.dueLabel(at(today.plusDays(3), LocalTime.of(9, 0)), morning))
    }

    @Test
    fun overdueIsToday() {
        assertEquals("امروز", SpacedRepetition.dueLabel(at(today.minusDays(2), LocalTime.of(9, 0)), morning))
    }
}
