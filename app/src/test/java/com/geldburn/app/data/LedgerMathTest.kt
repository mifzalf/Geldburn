package com.geldburn.app.data

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class LedgerMathTest {
    private fun entry(income: Boolean, amount: Long, date: String, category: String = if (income) "Gaji" else "Makan") =
        LedgerEntry(income = income, category = category, amount = amount, note = "", date = date)

    @Test fun balanceAndTotalsExcludeFutureAndAgreeWithCategories() {
        val entries = listOf(entry(true, 100, "2024-02-01"), entry(false, 120, "2024-02-29"),
            entry(false, 5, "2024-02-10", "Transport"), entry(true, 500, "2024-03-01"))
        val start = LocalDate.parse("2024-02-01")
        val end = LocalDate.parse("2024-02-29")
        assertEquals(-25L, LedgerMath.balance(entries, end))
        assertEquals(125L, LedgerMath.totals(entries, start, end, false))
        assertEquals(LedgerMath.totals(entries, start, end, false), LedgerMath.categories(entries, start, end, false).sumOf { it.second })
    }

    @Test fun periodsHandleLeapAndAnchorBoundaries() {
        val leap = LocalDate.parse("2024-02-29")
        assertEquals(LocalDate.parse("2024-02-01") to leap, LedgerMath.calendarMonth(leap))
        assertEquals(LocalDate.parse("2024-02-28") to LocalDate.parse("2024-03-27"), LedgerMath.cycle(leap, 28))
        assertEquals(leap to LocalDate.parse("2024-03-27"), LedgerMath.transition(leap, 28))
        assertEquals(LedgerMath.cycle(LocalDate.parse("2024-02-28"), 28), LedgerMath.transition(LocalDate.parse("2024-02-28"), 28))
        assertThrows(IllegalArgumentException::class.java) { LedgerMath.cycle(leap, 29) }
    }

    @Test fun transfersConserveMoneyAndRejectOverdraw() {
        val today = LocalDate.parse("2026-06-10")
        val initial = entry(true, 1000, today.toString()).copy(createdAt = 1)
        val deposit = entry(false, 400, today.toString(), "Simpanan").copy(savingsId = "goal", createdAt = 2)
        val withdrawal = deposit.copy(id = "withdraw", income = true, amount = 100, createdAt = 3)
        val rows = listOf(initial, deposit, withdrawal)
        SavingsRepository.validateTimeline(rows)
        assertEquals(1000L, LedgerMath.balance(rows, today) + SavingsRepository.savingsBalance(rows, "goal", today))
        assertThrows(IllegalArgumentException::class.java) { SavingsRepository.validateTimeline(listOf(initial, deposit.copy(amount = 1001))) }
        assertThrows(IllegalArgumentException::class.java) { SavingsRepository.validateTimeline(rows + withdrawal.copy(amount = 301, createdAt = 4)) }
    }

    @Test fun periodHistoryAndTransitionAreStable() {
        val rows = listOf(PeriodRecord("a", "2026-06-01", "2026-06-09", 1), PeriodRecord("b", "2026-06-10", "2026-06-24", 25))
        assertEquals("2026-06-09", Periods.range(LocalDate.parse("2026-06-05"), rows).second.toString())
        assertEquals("2026-07-24", Periods.range(LocalDate.parse("2026-07-01"), rows).second.toString())
    }

    @Test fun newCategoriesCanBeSavedAndRestored() {
        val rows = listOf(entry(false, 10, "2026-12-01", "Makan"),
            entry(false, 20, "2026-12-01", "Jajan"),
            entry(false, 30, "2026-12-01", "Rumah Tangga"),
            entry(true, 40, "2026-12-01", "Pemberian"))
        rows.forEach(LedgerMath::validate)
        BackupStore.validate(BackupStore.Snapshot(rows, emptyList(), emptyList()))
        assertThrows(IllegalArgumentException::class.java) { LedgerMath.validate(rows[0].copy(category = "Tidak Ada")) }
    }

    @Test fun validationAndOverflow() {
        val valid = entry(true, 1, "2024-02-29")
        LedgerMath.validate(valid)
        LedgerMath.validate(valid.copy(amount = 999_999_999_999L, note = "x".repeat(500)))
        for (invalid in listOf(valid.copy(amount = 0), valid.copy(amount = 1_000_000_000_000L), valid.copy(note = "x".repeat(501)), valid.copy(category = "Makan"), valid.copy(date = "2023-02-29"))) {
            assertThrows(IllegalArgumentException::class.java) { LedgerMath.validate(invalid) }
        }
        assertThrows(ArithmeticException::class.java) {
            LedgerMath.balance(listOf(valid.copy(amount = Long.MAX_VALUE), valid), LocalDate.parse("2024-02-29"))
        }
    }
}
