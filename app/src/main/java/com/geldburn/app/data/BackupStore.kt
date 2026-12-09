package com.geldburn.app.data

import android.content.Context
import androidx.room.withTransaction
import org.json.JSONArray
import org.json.JSONObject
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/** Versioned encrypted document. Entire payload is validated before a replacement transaction. */
class BackupStore(context: Context) {
    private val db = GeldburnDatabase.get(context)
    data class Snapshot(val entries: List<LedgerEntry>, val accounts: List<SavingsAccount>, val periods: List<PeriodRecord>)
    suspend fun snapshot(): Snapshot = db.withTransaction { Snapshot(db.ledger().entriesNow(), db.ledger().accountsNow(), db.ledger().periodsNow()) }
    suspend fun replace(snapshot: Snapshot) = db.withTransaction {
        validate(snapshot)
        val dao = db.ledger()
        dao.clearEntries(); dao.clearSavings(); dao.clearPeriods()
        snapshot.accounts.forEach { dao.insertAccount(it) }
        snapshot.entries.forEach { dao.insert(it) }
        snapshot.periods.forEach { dao.putPeriod(it) }
    }
    companion object {
        const val MAX_BYTES = 16 * 1024 * 1024
        fun validate(s: Snapshot) {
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
            s.periods.sortedBy { it.start }.forEachIndexed { index, p ->
                require(p.anchor in 1..28 && java.time.LocalDate.parse(p.start) <= java.time.LocalDate.parse(p.end))
                if (index > 0) require(s.periods.sortedBy { it.start }[index - 1].end < p.start)
            }
            SavingsRepository.validateTimeline(s.entries)
        }
        fun encode(s: Snapshot, password: String): ByteArray {
            require(password.length >= 8) { "Password minimal 8 karakter." }
            validate(s)
            val json = JSONObject().put("version", 1)
                .put("entries", JSONArray(s.entries.map { JSONObject().put("id", it.id).put("income", it.income).put("category", it.category).put("amount", it.amount).put("note", it.note).put("date", it.date).put("created", it.createdAt).put("savings", it.savingsId ?: JSONObject.NULL) }))
                .put("accounts", JSONArray(s.accounts.map { JSONObject().put("id", it.id).put("name", it.name).put("target", it.target).put("archived", it.archived) }))
                .put("periods", JSONArray(s.periods.map { JSONObject().put("id", it.id).put("start", it.start).put("end", it.end).put("anchor", it.anchor) }))
            val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
            val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key(password, salt), GCMParameterSpec(128, iv))
            return "GBK1".toByteArray() + salt + iv + cipher.doFinal(json.toString().toByteArray(Charsets.UTF_8))
        }
        fun decode(bytes: ByteArray, password: String): Snapshot {
            require(bytes.size in 49..MAX_BYTES && bytes.copyOfRange(0,4).contentEquals("GBK1".toByteArray())) { "Format backup tidak didukung." }
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key(password, bytes.copyOfRange(4,20)), GCMParameterSpec(128, bytes.copyOfRange(20,32)))
            val json = JSONObject(String(cipher.doFinal(bytes.copyOfRange(32,bytes.size)), Charsets.UTF_8))
            require(json.getInt("version") == 1)
            fun array(name: String) = json.getJSONArray(name).let { a -> (0 until a.length()).map { a.getJSONObject(it) } }
            return Snapshot(array("entries").map { LedgerEntry(it.getString("id"), it.getBoolean("income"), it.getString("category"), it.getLong("amount"), it.getString("note"), it.getString("date"), it.getLong("created"), if (it.isNull("savings")) null else it.getString("savings")) },
                array("accounts").map { SavingsAccount(it.getString("id"), it.getString("name"), it.getLong("target"), it.getBoolean("archived")) },
                array("periods").map { PeriodRecord(it.getString("id"), it.getString("start"), it.getString("end"), it.getInt("anchor")) }).also { validate(it) }
        }
        private fun key(password: String, salt: ByteArray): SecretKeySpec {
            val spec = PBEKeySpec(password.toCharArray(), salt, 210_000, 256)
            return try { SecretKeySpec(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded, "AES") } finally { spec.clearPassword() }
        }
    }
}
