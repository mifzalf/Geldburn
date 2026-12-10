package com.geldburn.app.data

import android.content.Context
import androidx.room.withTransaction
import org.json.JSONArray
import org.json.JSONObject


/** Password-free, versioned document. Validate fully before replacing any database records. */
class BackupStore(context: Context, private val db: GeldburnDatabase = GeldburnDatabase.get(context)) {
    private val preferences = PreferencesStore(context, db)
    data class Snapshot(val entries: List<LedgerEntry>, val accounts: List<SavingsAccount>, val periods: List<PeriodRecord>, val preferences: AppPreferences = AppPreferences())
    suspend fun snapshot(): Snapshot {
        preferences.initialize()
        return db.withTransaction { Snapshot(db.ledger().entriesNow(), db.ledger().accountsNow(), db.ledger().periodsNow(), AppPreferences.fromJson(JSONObject(requireNotNull(db.ledger().preferencesNow()).json))) }
    }
    suspend fun replace(snapshot: Snapshot) = db.withTransaction {
        validate(snapshot)
        val dao = db.ledger()
        dao.clearEntries(); dao.clearSavings(); dao.clearPeriods()
        snapshot.accounts.forEach { dao.insertAccount(it) }
        snapshot.entries.forEach { dao.insert(it) }
        snapshot.periods.forEach { dao.putPeriod(it) }
        // Device authentication belongs to this device, never to an imported file.
        val locked = dao.preferencesNow()?.let { AppPreferences.fromJson(JSONObject(it.json)).locked } ?: false
        dao.putPreferences(PreferenceRecord(json = snapshot.preferences.copy(locked = locked).json().toString()))
    }
    suspend fun reset() = db.withTransaction {
        db.ledger().clearEntries(); db.ledger().clearSavings(); db.ledger().clearPeriods()
        db.ledger().putPreferences(PreferenceRecord(json = AppPreferences().json().toString()))
    }
    companion object {
        const val MAX_BYTES = 16 * 1024 * 1024
        fun validate(s: Snapshot) {
            s.preferences.validate()
            require(s.entries.size <= 100_000 && s.accounts.size <= 10_000 && s.periods.size <= 10_000)
            require(s.entries.map { it.id }.distinct().size == s.entries.size)
            require(s.accounts.map { it.id }.distinct().size == s.accounts.size)
            require(s.periods.map { it.id }.distinct().size == s.periods.size)
            s.accounts.forEach { require(it.id.isNotBlank() && it.name.isNotBlank() && it.name.length <= 60 && it.target in 1..999_999_999_999L) }
            s.entries.forEach { e ->
                require(e.id.isNotBlank() && e.createdAt >= 0)
                if (e.savingsId == null) LedgerMath.validate(e) else {
                    require(s.accounts.any { it.id == e.savingsId } && e.category == "Simpanan" && e.amount in 1..999_999_999_999L && e.note.length <= 500)
                    java.time.LocalDate.parse(e.date)
                }
            }
            val sortedPeriods = s.periods.sortedBy { it.start }
            sortedPeriods.forEachIndexed { index, p ->
                require(p.anchor in 1..28 && java.time.LocalDate.parse(p.start) <= java.time.LocalDate.parse(p.end))
                if (index > 0) require(sortedPeriods[index - 1].end < p.start)
            }
            SavingsRepository.validateTimeline(s.entries)
        }
        fun encode(s: Snapshot): ByteArray {
            validate(s)
            val json = JSONObject().put("format", "geldburn").put("version", 2)
                .put("preferences", s.preferences.copy(locked = false).json())
                .put("entries", JSONArray(s.entries.map { JSONObject().put("id", it.id).put("income", it.income).put("category", it.category).put("amount", it.amount).put("note", it.note).put("date", it.date).put("created", it.createdAt).put("savings", it.savingsId ?: JSONObject.NULL) }))
                .put("accounts", JSONArray(s.accounts.map { JSONObject().put("id", it.id).put("name", it.name).put("target", it.target).put("archived", it.archived) }))
                .put("periods", JSONArray(s.periods.map { JSONObject().put("id", it.id).put("start", it.start).put("end", it.end).put("anchor", it.anchor) }))
            return json.toString().toByteArray(Charsets.UTF_8).also { require(it.size <= MAX_BYTES) }
        }
        fun decode(bytes: ByteArray): Snapshot {
            require(bytes.size in 1..MAX_BYTES) { "Ukuran backup tidak didukung." }
            require(!bytes.take(4).toByteArray().contentEquals("GBK1".toByteArray())) { "Backup lama terenkripsi tidak didukung. Buat backup baru dari versi lama terlebih dahulu." }
            val json = JSONObject(String(bytes, Charsets.UTF_8))
            require(json.getString("format") == "geldburn" && json.getInt("version") == 2)
            fun array(name: String) = json.getJSONArray(name).let { a -> (0 until a.length()).map { a.getJSONObject(it) } }
            return Snapshot(array("entries").map { LedgerEntry(it.getString("id"), it.getBoolean("income"), it.getString("category"), it.getLong("amount"), it.getString("note"), it.getString("date"), it.getLong("created"), if (it.isNull("savings")) null else it.getString("savings")) },
                array("accounts").map { SavingsAccount(it.getString("id"), it.getString("name"), it.getLong("target"), it.getBoolean("archived")) },
                array("periods").map { PeriodRecord(it.getString("id"), it.getString("start"), it.getString("end"), it.getInt("anchor")) }, AppPreferences.fromJson(json.getJSONObject("preferences")).copy(locked = false)).also { validate(it) }
        }
    }
}
