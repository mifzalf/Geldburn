package com.geldburn.app.data

import androidx.room.withTransaction
import java.time.LocalDate
import java.util.UUID

class SavingsRepository(private val db: GeldburnDatabase) {
    private val dao = db.ledger()
    suspend fun saveAccount(id: String?, name: String, target: Long) = db.withTransaction {
        require(name.trim().isNotEmpty() && name.trim().length <= 60 && target in 1..999_999_999_999L)
        if (id == null) dao.insertAccount(SavingsAccount(UUID.randomUUID().toString(), name.trim(), target))
        else {
            val old = requireNotNull(dao.account(id))
            require(!old.archived)
            check(dao.updateAccount(old.copy(name = name.trim(), target = target)) == 1)
        }
    }

    suspend fun transfer(id: String, income: Boolean, amount: Long, note: String, date: String) = db.withTransaction {
        val account = requireNotNull(dao.account(id))
        require(!account.archived) { "Tabungan sudah diarsipkan." }
        val before = dao.entriesNow()
        val entry = LedgerEntry(income = income, category = "Simpanan", amount = amount, note = note.trim(), date = date, savingsId = id, createdAt = maxOf(System.currentTimeMillis(), (before.maxOfOrNull { it.createdAt } ?: 0) + 1))
        require(amount in 1..999_999_999_999L && note.length <= 500)
        LocalDate.parse(date)
        // A scheduled deposit cannot reserve money that is not currently available.
        if (!income) require(LedgerMath.balance(before, minOf(LocalDate.now(), LocalDate.parse(date))) >= amount) { "Saldo utama tidak cukup." }
        if (income) require(savingsBalance(before, id, minOf(LocalDate.now(), LocalDate.parse(date))) >= amount) { "Saldo tabungan tidak cukup." }
        validateTimeline(before + entry)
        dao.insert(entry)
    }

    suspend fun archive(id: String) = db.withTransaction {
        val account = requireNotNull(dao.account(id))
        require(!account.archived)
        val entries = dao.entriesNow()
        val today = LocalDate.now()
        require(entries.none { it.savingsId == id && LocalDate.parse(it.date) > today }) { "Tabungan masih memiliki transaksi terjadwal." }
        val remaining = savingsBalance(entries, id, today)
        if (remaining > 0) {
            val entry = LedgerEntry(income = true, category = "Simpanan", amount = remaining, note = "Pengembalian ${account.name}", date = today.toString(), savingsId = id, createdAt = maxOf(System.currentTimeMillis(), (entries.maxOfOrNull { it.createdAt } ?: 0) + 1))
            validateTimeline(entries + entry)
            dao.insert(entry)
        }
        check(dao.updateAccount(account.copy(archived = true)) == 1)
    }

    companion object {
        fun savingsBalance(entries: List<LedgerEntry>, id: String, through: LocalDate): Long =
            entries.filter { it.savingsId == id && LocalDate.parse(it.date) <= through }.fold(0L) { total, e ->
                if (e.income) Math.subtractExact(total, e.amount) else Math.addExact(total, e.amount)
            }

        /** Revalidate historical/scheduled transfers when any transaction changes. */
        fun validateTimeline(entries: List<LedgerEntry>) {
            var main = 0L
            val savings = mutableMapOf<String, Long>()
            entries.sortedWith(compareBy<LedgerEntry> { it.date }.thenBy { it.createdAt }.thenBy { it.id }).forEach { e ->
                e.savingsId?.let { id ->
                    val balance = savings[id] ?: 0
                    if (e.income) {
                        require(balance >= e.amount) { "Saldo tabungan tidak cukup pada ${e.date}." }
                        savings[id] = Math.subtractExact(balance, e.amount)
                    } else {
                        require(main >= e.amount) { "Saldo utama tidak cukup untuk setoran pada ${e.date}." }
                        savings[id] = Math.addExact(balance, e.amount)
                    }
                }
                main = if (e.income) Math.addExact(main, e.amount) else Math.subtractExact(main, e.amount)
            }
        }
    }
}
