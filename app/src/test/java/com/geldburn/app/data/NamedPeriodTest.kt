package com.geldburn.app.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class NamedPeriodTest {
    @Test fun recurringPeriodCrossesMonthAndYear() {
        val p = NamedPeriod("pay", "Gajian", 25)
        assertEquals(LocalDate.parse("2025-12-25") to LocalDate.parse("2026-01-24"), p.range(LocalDate.parse("2026-01-10")))
        assertEquals(LocalDate.parse("2026-01-25") to LocalDate.parse("2026-02-24"), p.range(LocalDate.parse("2026-01-25")))
    }
    @Test fun shortMonthsHaveNoGaps() {
        val p = NamedPeriod("end", "Akhir bulan", 31)
        assertEquals(LocalDate.parse("2024-01-31") to LocalDate.parse("2024-02-28"), p.range(LocalDate.parse("2024-02-28")))
        assertEquals(LocalDate.parse("2024-02-29") to LocalDate.parse("2024-03-30"), p.range(LocalDate.parse("2024-02-29")))
        assertEquals(LocalDate.parse("2025-02-28") to LocalDate.parse("2025-03-30"), p.range(LocalDate.parse("2025-03-01")))
    }
}
