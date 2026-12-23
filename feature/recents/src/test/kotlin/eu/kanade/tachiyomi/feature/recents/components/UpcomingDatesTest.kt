package eu.kanade.tachiyomi.feature.recents.components

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
class UpcomingDatesTest {
    private val december = YearMonth.of(2026, 12)

    @Test
    fun `the week starts on the locale's first day`() {
        assertEquals(DayOfWeek.SUNDAY, UpcomingDates(Locale.US).weekdays.first())
        assertEquals(DayOfWeek.MONDAY, UpcomingDates(Locale.GERMANY).weekdays.first())
    }

    @Test
    fun `a month fills whole weeks and leaves other months' days out`() {
        val sunday = UpcomingDates(Locale.US).weeks(december)
        val monday = UpcomingDates(Locale.GERMANY).weeks(december)

        assertEquals(List(5) { 7 }, sunday.map { week -> week.size })
        assertEquals(listOf(null, null, LocalDate.of(2026, 12, 1)), sunday.first().take(3))
        assertEquals(listOf(null, LocalDate.of(2026, 12, 1)), monday.first().take(2))
        assertEquals(31, sunday.sumOf { week -> week.count { date -> date != null } })
    }

    @Test
    fun `texts follow the locale`() {
        val brazil = UpcomingDates(Locale.forLanguageTag("pt-BR"))

        assertEquals("December 2026", UpcomingDates(Locale.US).month(december))
        assertEquals("Dezembro de 2026", brazil.month(december))
        assertEquals("Terça-feira, 22 de dezembro", brazil.day(LocalDate.of(2026, 12, 22)))
    }
}
