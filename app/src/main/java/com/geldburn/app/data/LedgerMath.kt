package com.geldburn.app.data

import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeParseException

object LedgerMath {
    private val incomeCategories = setOf("Gaji", "Bonus", "Pemberian", "Hadiah", "Penjualan", "Lainnya")
    private val expenseCategories = setOf("Makan", "Jajan", "Rumah Tangga", "Transport", "Belanja", "Tagihan", "Hiburan", "Lainnya")

    fun validate(entry: LedgerEntry) {
        require(entry.amount in 1L..999_999_999_999L)
        require(entry.note.length <= 500)
        require(entry.category in if (entry.income) incomeCategories else expenseCategories)
        try {
            LocalDate.parse(entry.date)
        } catch (e: DateTimeParseException) {
            throw IllegalArgumentException("Invalid date", e)
        }
    }

    fun balance(entries: List<LedgerEntry>, through: LocalDate): Long =
        entries.fold(0L) { sum, entry ->
            if (LocalDate.parse(entry.date) > through) sum
            else if (entry.income) Math.addExact(sum, entry.amount)
            else Math.subtractExact(sum, entry.amount)
        }

    fun totals(entries: List<LedgerEntry>, start: LocalDate, end: LocalDate, income: Boolean): Long =
        categories(entries, start, end, income).fold(0L) { sum, item -> Math.addExact(sum, item.second) }

    fun categories(entries: List<LedgerEntry>, start: LocalDate, end: LocalDate, income: Boolean): List<Pair<String, Long>> {
        require(start <= end)
        val sums = linkedMapOf<String, Long>()
        for (entry in entries) {
            if (entry.income != income) continue
            val date = LocalDate.parse(entry.date)
            if (date < start || date > end) continue
            sums[entry.category] = Math.addExact(sums[entry.category] ?: 0L, entry.amount)
        }
        return sums.map { it.key to it.value }
    }

    fun calendarMonth(date: LocalDate): Pair<LocalDate, LocalDate> =
        date.withDayOfMonth(1) to date.withDayOfMonth(date.lengthOfMonth())

    fun cycle(date: LocalDate, anchor: Int): Pair<LocalDate, LocalDate> {
        require(anchor in 1..28)
        val month = YearMonth.from(date)
        val start = if (date.dayOfMonth >= anchor) month.atDay(anchor) else month.minusMonths(1).atDay(anchor)
        return start to YearMonth.from(start).plusMonths(1).atDay(anchor).minusDays(1)
    }

    fun transition(date: LocalDate, anchor: Int): Pair<LocalDate, LocalDate> {
        require(anchor in 1..28)
        val next = if (date.dayOfMonth < anchor) YearMonth.from(date).atDay(anchor)
                   else YearMonth.from(date).plusMonths(1).atDay(anchor)
        return date to next.minusDays(1)
    }
}
