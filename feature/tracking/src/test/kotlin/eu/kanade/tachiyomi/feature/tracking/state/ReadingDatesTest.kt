package eu.kanade.tachiyomi.feature.tracking.state

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

class ReadingDatesTest {
    private val zone = ZoneId.of("America/Sao_Paulo")

    @Test
    fun `the picker's UTC day becomes the local midnight of that day and back`() {
        val pickerDay =
            LocalDate
                .of(2026, 3, 9)
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant()
                .toEpochMilli()
        val local = ReadingDates.fromPicker(pickerDay, zone)

        assertEquals(
            LocalDate
                .of(2026, 3, 9)
                .atStartOfDay(zone)
                .toInstant()
                .toEpochMilli(),
            local,
        )
        assertEquals(pickerDay, ReadingDates.toPicker(local, zone))
    }

    @Test
    fun `the suggestion shows for an unset date or an earlier day`() {
        val day = 86_400_000L

        assertNull(ReadingDates.suggestion(current = 0L, suggested = 0L, zone = ZoneOffset.UTC))
        assertEquals(day, ReadingDates.suggestion(current = 0L, suggested = day, zone = ZoneOffset.UTC))
        assertEquals(day, ReadingDates.suggestion(current = day * 3, suggested = day, zone = ZoneOffset.UTC))
        assertNull(ReadingDates.suggestion(current = day + 5L, suggested = day, zone = ZoneOffset.UTC))
        assertNull(ReadingDates.suggestion(current = day, suggested = day * 3, zone = ZoneOffset.UTC))
    }
}
