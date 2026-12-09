package com.geldburn.app.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LedgerDaoTest {
    private lateinit var db: GeldburnDatabase

    @Before fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), GeldburnDatabase::class.java).build()
    }

    @After fun tearDown() { db.close() }

    @Test fun fileDatabaseSurvivesReopen() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val name = "ledger-test-${java.util.UUID.randomUUID()}.db"
        val entry = LedgerEntry(income = false, category = "Lainnya", amount = 42, note = "utang", date = "2024-02-29")
        try {
            Room.databaseBuilder(context, GeldburnDatabase::class.java, name).build().let { disk ->
                try { LedgerRepository(disk.ledger()).save(entry, false) } finally { disk.close() }
            }
            Room.databaseBuilder(context, GeldburnDatabase::class.java, name).build().let { disk ->
                try { assertEquals(listOf(entry), disk.ledger().observe().first()) } finally { disk.close() }
            }
        } finally { context.deleteDatabase(name) }
    }

    @Test fun repositoryRejectsInvalidAndStaleWrites() = runBlocking {
        val repository = LedgerRepository(db.ledger())
        val entry = LedgerEntry(income = false, category = "Makan", amount = 1, note = "", date = "2024-02-29")
        try { repository.save(entry.copy(amount = 0), false); org.junit.Assert.fail("Invalid amount accepted") }
        catch (_: IllegalArgumentException) { }
        try { repository.save(entry, true); org.junit.Assert.fail("Missing entry updated") }
        catch (_: IllegalStateException) { }
        repository.save(entry, false)
        try { repository.save(entry, false); org.junit.Assert.fail("Duplicate ID accepted") }
        catch (_: android.database.sqlite.SQLiteConstraintException) { }
        assertEquals(listOf(entry), db.ledger().observe().first())
    }

    @Test fun savingsTransfersAreAtomicAndArchiveReturnsBalance() = runBlocking {
        val dao = db.ledger()
        val savings = SavingsRepository(db)
        val today = java.time.LocalDate.now().toString()
        dao.insert(LedgerEntry(income = true, category = "Gaji", amount = 1000, note = "", date = today, createdAt = 1))
        savings.saveAccount(null, "Laptop", 500)
        val account = dao.savings().first().single()
        savings.transfer(account.id, false, 400, "", today)
        assertEquals(600L, LedgerMath.balance(dao.entriesNow(), java.time.LocalDate.now()))
        assertEquals(400L, SavingsRepository.savingsBalance(dao.entriesNow(), account.id, java.time.LocalDate.now()))
        try { savings.transfer(account.id, false, 700, "", today); org.junit.Assert.fail("Overdraft") } catch (_: IllegalArgumentException) { }
        try { savings.transfer(account.id, true, 401, "", today); org.junit.Assert.fail("Overdraw") } catch (_: IllegalArgumentException) { }
        assertEquals(2, dao.entriesNow().size)
        savings.archive(account.id)
        assertEquals(1000L, LedgerMath.balance(dao.entriesNow(), java.time.LocalDate.now()))
        assertEquals(0L, SavingsRepository.savingsBalance(dao.entriesNow(), account.id, java.time.LocalDate.now()))
        assertEquals(true, dao.account(account.id)?.archived)
        assertEquals(3, dao.entriesNow().size)
    }

    @Test fun periodChangesPreserveHistory() = runBlocking {
        Periods.change(db, 25, java.time.LocalDate.parse("2026-06-10"))
        val records = db.ledger().periodsNow()
        assertEquals("2026-06-01", Periods.range(java.time.LocalDate.parse("2026-06-05"), records).first.toString())
        assertEquals("2026-06-09", Periods.range(java.time.LocalDate.parse("2026-06-05"), records).second.toString())
        assertEquals("2026-06-24", Periods.range(java.time.LocalDate.parse("2026-06-10"), records).second.toString())
        assertEquals("2026-07-24", Periods.range(java.time.LocalDate.parse("2026-06-25"), records).second.toString())
    }

    @Test fun encryptedBackupRoundTripAndTamperRejection() {
        val entry = LedgerEntry(income = true, category = "Gaji", amount = 100, note = "Uji", date = "2026-06-01")
        val snapshot = BackupStore.Snapshot(listOf(entry), emptyList(), emptyList())
        val bytes = BackupStore.encode(snapshot, "password-test")
        assertEquals(snapshot, BackupStore.decode(bytes, "password-test"))
        try { BackupStore.decode(bytes, "wrong-password"); org.junit.Assert.fail("Wrong password accepted") } catch (_: javax.crypto.AEADBadTagException) { }
        bytes[bytes.lastIndex] = (bytes.last().toInt() xor 1).toByte()
        try { BackupStore.decode(bytes, "password-test"); org.junit.Assert.fail("Tampering accepted") } catch (_: javax.crypto.AEADBadTagException) { }
    }

    @Test fun crudIsObservable() = runBlocking {
        val dao = db.ledger()
        val entry = LedgerEntry(income = true, category = "Gaji", amount = 10, note = "", date = "2024-02-29")
        assertEquals(emptyList<LedgerEntry>(), dao.observe().first())
        dao.insert(entry)
        assertEquals(listOf(entry), dao.observe().first())
        val updated = entry.copy(amount = 20)
        dao.update(updated)
        assertEquals(listOf(updated), dao.observe().first())
        dao.delete(updated)
        assertEquals(emptyList<LedgerEntry>(), dao.observe().first())
    }
}
