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

    @Test fun passwordFreeBackupIncludesPreferencesAndRejectsInvalidRecords() {
        val entry = LedgerEntry(income = true, category = "Gaji", amount = 100, note = "Uji", date = "2026-06-01")
        val snapshot = BackupStore.Snapshot(listOf(entry), emptyList(), emptyList(), AppPreferences(name = "Naya", avatar = 2, hide = true, range = "Periode", periods = listOf(NamedPeriod("pay", "Gajian", 25), NamedPeriod("business", "Usaha", 10)), selectedPeriod = "pay"))
        val bytes = BackupStore.encode(snapshot)
        assertEquals(snapshot, BackupStore.decode(bytes))
        val json = org.json.JSONObject(String(bytes, Charsets.UTF_8))
        json.getJSONArray("entries").getJSONObject(0).put("amount", -1)
        try { BackupStore.decode(json.toString().toByteArray()); org.junit.Assert.fail("Invalid amount accepted") } catch (_: IllegalArgumentException) { }
        try { BackupStore.decode("GBK1legacy".toByteArray()); org.junit.Assert.fail("Legacy encryption accepted") } catch (_: IllegalArgumentException) { }
        assertEquals(false, BackupStore.decode(BackupStore.encode(snapshot.copy(preferences = snapshot.preferences.copy(locked = true)))).preferences.locked)
    }

    @Test fun restoreAndResetKeepPreferencesAtomic() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val store = BackupStore(context, db)
        val old = LedgerEntry(income = true, category = "Gaji", amount = 500, note = "Lama", date = "2026-06-01")
        db.ledger().insert(old)
        db.ledger().putPreferences(PreferenceRecord(json = AppPreferences(locked = true).json().toString()))
        val replacement = BackupStore.Snapshot(listOf(old.copy(amount = 800)), emptyList(), emptyList(), AppPreferences(name = "Naya", hide = true))
        try { store.replace(replacement.copy(entries = listOf(old.copy(amount = -1)))); org.junit.Assert.fail("Invalid restore accepted") } catch (_: IllegalArgumentException) { }
        assertEquals(listOf(old), db.ledger().entriesNow())
        store.replace(replacement)
        assertEquals(800L, db.ledger().entriesNow().single().amount)
        val preferences = AppPreferences.fromJson(org.json.JSONObject(db.ledger().preferencesNow()!!.json))
        assertEquals("Naya", preferences.name)
        assertEquals(true, preferences.hide)
        assertEquals(true, preferences.locked)
        store.reset()
        assertEquals(emptyList<LedgerEntry>(), db.ledger().entriesNow())
        assertEquals(AppPreferences(), AppPreferences.fromJson(org.json.JSONObject(db.ledger().preferencesNow()!!.json)))
    }

    @Test fun namedPeriodsCrudPersistenceAndBackup() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val name = "period-test-${java.util.UUID.randomUUID()}.db"
        var disk = Room.databaseBuilder(context, GeldburnDatabase::class.java, name).build()
        try {
            disk.ledger().putPreferences(PreferenceRecord(json = AppPreferences().json().toString()))
            var prefs = PreferencesStore(context, disk)
            prefs.savePeriod(null, "Gajian", 25)
            prefs.savePeriod(null, "Usaha", 10)
            val id = prefs.values.first().periods.first().id
            prefs.selectPeriod(id)
            prefs.savePeriod(id, "Gajian baru", 31)
            try { prefs.savePeriod(null, "Usaha", 5); org.junit.Assert.fail("Duplicate name accepted") } catch (_: IllegalArgumentException) { }
            val before = prefs.values.first()
            disk.close()
            disk = Room.databaseBuilder(context, GeldburnDatabase::class.java, name).build()
            prefs = PreferencesStore(context, disk)
            assertEquals(before, prefs.values.first())
            val backup = BackupStore(context, disk)
            val snapshot = BackupStore.decode(BackupStore.encode(backup.snapshot()))
            prefs.deletePeriod(id)
            assertEquals("Bulanan", prefs.values.first().range)
            assertEquals(null, prefs.values.first().selectedPeriod)
            backup.replace(snapshot)
            assertEquals(before, prefs.values.first())
            backup.reset()
            assertEquals(AppPreferences(), prefs.values.first())
        } finally { disk.close(); context.deleteDatabase(name) }
    }

    @Test fun oldPreferencesRemainReadableAndInvalidPeriodsAreRejected() {
        val json = AppPreferences(range = "Periode").json()
        json.remove("periods"); json.remove("selectedPeriod")
        assertEquals(AppPreferences(range = "Periode"), AppPreferences.fromJson(json))
        listOf(0, 32).forEach { day ->
            try { AppPreferences(periods = listOf(NamedPeriod("bad", "Uji", day))).validate(); org.junit.Assert.fail("Invalid day accepted") } catch (_: IllegalArgumentException) { }
        }
        try { AppPreferences(selectedPeriod = "missing").validate(); org.junit.Assert.fail("Missing selection accepted") } catch (_: IllegalArgumentException) { }
    }

    @Test fun demoImportRestoresAndMatchesExpectedBalances() = runBlocking {
        val instrumentation = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation()
        org.junit.Assume.assumeTrue("Local demo fixture is not included in the repository", instrumentation.context.assets.list("").orEmpty().toList().containsAll(listOf("geldburn-demo.gbk", "expected.json")))
        val snapshot = BackupStore.decode(instrumentation.context.assets.open("geldburn-demo.gbk").use { it.readBytes() })
        val expected = org.json.JSONObject(instrumentation.context.assets.open("expected.json").bufferedReader().use { it.readText() })
        val store = BackupStore(instrumentation.targetContext, db)
        store.replace(snapshot)
        val restored = store.snapshot()
        assertEquals(snapshot, restored)
        val date = java.time.LocalDate.parse(expected.getString("referenceDate"))
        assertEquals(expected.getInt("entries"), restored.entries.size)
        assertEquals(expected.getLong("mainBalanceNow"), LedgerMath.balance(restored.entries, date))
        restored.accounts.forEach { account ->
            assertEquals(expected.getJSONObject("savingsBalanceNow").getLong(account.id), SavingsRepository.savingsBalance(restored.entries, account.id, date))
        }
        val output = java.io.ByteArrayOutputStream()
        ExcelExport.write(output, restored.entries, restored.accounts, date.withDayOfMonth(1), date.withDayOfMonth(date.lengthOfMonth()), "Bulanan", date)
        org.junit.Assert.assertTrue(output.size() > 0)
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
