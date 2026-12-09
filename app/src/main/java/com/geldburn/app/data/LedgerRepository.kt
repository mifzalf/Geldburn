package com.geldburn.app.data

import androidx.room.withTransaction

class LedgerRepository(private val dao: LedgerDao, private val db: GeldburnDatabase? = null) {
    fun observe() = dao.observe()
    suspend fun save(entry: LedgerEntry, editing: Boolean) = atomic {
        require(entry.savingsId == null) { "Transfer harus dikelola melalui Tabungan." }
        LedgerMath.validate(entry)
        val entries = dao.entriesNow()
        require(entries.firstOrNull { it.id == entry.id }?.savingsId == null)
        SavingsRepository.validateTimeline(entries.filterNot { it.id == entry.id } + entry)
        if (editing) check(dao.update(entry) == 1) else dao.insert(entry)
    }
    suspend fun delete(entry: LedgerEntry) = atomic {
        val current = requireNotNull(dao.entriesNow().firstOrNull { it.id == entry.id })
        require(current.savingsId == null) { "Transfer tidak dapat dihapus terpisah." }
        SavingsRepository.validateTimeline(dao.entriesNow().filterNot { it.id == entry.id })
        check(dao.delete(current) == 1)
    }
    private suspend fun atomic(action: suspend () -> Unit) {
        if (db == null) action() else db.withTransaction { action() }
    }
}
