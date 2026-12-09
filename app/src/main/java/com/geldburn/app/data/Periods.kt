package com.geldburn.app.data

import androidx.room.withTransaction
import java.time.LocalDate

object Periods {
    fun range(date: LocalDate, records: List<PeriodRecord>): Pair<LocalDate, LocalDate> {
        records.lastOrNull { date >= LocalDate.parse(it.start) && date <= LocalDate.parse(it.end) }?.let {
            return LocalDate.parse(it.start) to LocalDate.parse(it.end)
        }
        val last = records.lastOrNull { LocalDate.parse(it.start) <= date }
        val calendar = if (last != null) LedgerMath.cycle(date, last.anchor) else LedgerMath.calendarMonth(date)
        val next = records.firstOrNull { LocalDate.parse(it.start) > date }
        return calendar.first to minOf(calendar.second, next?.let { LocalDate.parse(it.start).minusDays(1) } ?: calendar.second)
    }
    suspend fun change(db: GeldburnDatabase, anchor: Int, today: LocalDate = LocalDate.now()) = db.withTransaction {
        require(anchor in 1..28)
        val dao = db.ledger()
        val records = dao.periodsNow()
        val current = range(today, records)
        if (current.first < today) dao.putPeriod(PeriodRecord(current.first.toString(), current.first.toString(), today.minusDays(1).toString(), records.lastOrNull { it.start <= today.toString() }?.anchor ?: 1))
        val next = LedgerMath.transition(today, anchor)
        dao.putPeriod(PeriodRecord(today.toString(), today.toString(), next.second.toString(), anchor))
    }
}
