package com.geldburn.app.data

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.withTransaction
import kotlinx.coroutines.flow.*
import org.json.JSONObject

private val Context.preferencesDataStore by preferencesDataStore(name = "geldburn_preferences")
data class NamedPeriod(val id: String, val name: String, val day: Int) {
    fun range(date: java.time.LocalDate): Pair<java.time.LocalDate, java.time.LocalDate> {
        fun start(month: java.time.YearMonth) = month.atDay(day.coerceAtMost(month.lengthOfMonth()))
        var month = java.time.YearMonth.from(date)
        if (date < start(month)) month = month.minusMonths(1)
        return start(month) to start(month.plusMonths(1)).minusDays(1)
    }
}

data class AppPreferences(val name: String = "Teman Geldburn", val avatar: Int = 0, val theme: String = "Ikuti sistem", val hide: Boolean = false, val range: String = "Bulanan", val locked: Boolean = false, val lastBackup: Long = 0, val periods: List<NamedPeriod> = emptyList(), val selectedPeriod: String? = null) {
    fun json(): JSONObject = JSONObject().put("name", name).put("avatar", avatar).put("theme", theme)
        .put("hide", hide).put("range", range).put("locked", locked).put("lastBackup", lastBackup)
        .put("periods", org.json.JSONArray(periods.map { JSONObject().put("id", it.id).put("name", it.name).put("day", it.day) }))
        .put("selectedPeriod", selectedPeriod ?: JSONObject.NULL)
    fun validate() {
        require(name.isNotBlank() && name.length <= 40 && avatar in 0..3)
        require(theme in listOf("Ikuti sistem", "Terang", "Gelap"))
        require(range in listOf("Harian", "Mingguan", "Bulanan", "Periode") && lastBackup >= 0)
        require(periods.size <= 100 && periods.map { it.id }.distinct().size == periods.size)
        periods.forEach { require(it.id.isNotBlank() && it.name.isNotBlank() && it.name.length <= 40 && it.day in 1..31) }
        require(selectedPeriod == null || periods.any { it.id == selectedPeriod })
    }
    companion object {
        fun fromJson(p: JSONObject) = AppPreferences(p.getString("name"), p.getInt("avatar"), p.getString("theme"), p.getBoolean("hide"), p.getString("range"), p.getBoolean("locked"), p.getLong("lastBackup"),
            p.optJSONArray("periods")?.let { a -> (0 until a.length()).map { index -> a.getJSONObject(index).let { NamedPeriod(it.getString("id"), it.getString("name"), it.getInt("day")) } } } ?: emptyList(),
            if (p.isNull("selectedPeriod")) null else p.getString("selectedPeriod")).also { it.validate() }
    }
}

/** Room keeps preference restore/reset atomic with the financial records. DataStore is migration-only. */
class PreferencesStore(context: Context, private val db: GeldburnDatabase = GeldburnDatabase.get(context)) {
    private val legacy = context.applicationContext.preferencesDataStore
    suspend fun initialize() {
        if (db.ledger().preferencesNow() != null) return
        val p = legacy.data.first()
        val migrated = AppPreferences(p[stringPreferencesKey("name")] ?: "Teman Geldburn", p[intPreferencesKey("avatar")] ?: 0, p[stringPreferencesKey("theme")] ?: "Ikuti sistem", p[booleanPreferencesKey("hide")] ?: false, p[stringPreferencesKey("range")] ?: "Bulanan", p[booleanPreferencesKey("locked")] ?: false, p[longPreferencesKey("backup")] ?: 0)
        migrated.validate()
        db.withTransaction { if (db.ledger().preferencesNow() == null) db.ledger().putPreferences(PreferenceRecord(json = migrated.json().toString())) }
    }
    val values: Flow<AppPreferences> = flow {
        initialize()
        emitAll(db.ledger().preferences().map { AppPreferences.fromJson(JSONObject(requireNotNull(it).json)) })
    }
    val hideAmounts = values.map { it.hide }
    private suspend fun update(change: (AppPreferences) -> AppPreferences) {
        initialize()
        db.withTransaction {
            val value = change(AppPreferences.fromJson(JSONObject(requireNotNull(db.ledger().preferencesNow()).json)))
            value.validate()
            db.ledger().putPreferences(PreferenceRecord(json = value.json().toString()))
        }
    }
    suspend fun setHideAmounts(value: Boolean) = boolean("hide", value)
    suspend fun text(key: String, value: String) = update { when (key) { "name" -> it.copy(name = value); "theme" -> it.copy(theme = value); "range" -> it.copy(range = value); else -> error("Unknown preference") } }
    suspend fun boolean(key: String, value: Boolean) = update { when (key) { "hide" -> it.copy(hide = value); "locked" -> it.copy(locked = value); else -> error("Unknown preference") } }
    suspend fun savePeriod(id: String?, name: String, day: Int) = update { p ->
        val period = NamedPeriod(id ?: java.util.UUID.randomUUID().toString(), name.trim(), day)
        require(id == null || p.periods.any { it.id == id })
        require(p.periods.none { it.id != id && it.name.equals(period.name, ignoreCase = true) }) { "Nama periode sudah digunakan." }
        p.copy(periods = if (id == null) p.periods + period else p.periods.map { if (it.id == id) period else it })
    }
    suspend fun deletePeriod(id: String) = update { p -> p.copy(periods = p.periods.filterNot { it.id == id }, selectedPeriod = p.selectedPeriod.takeUnless { it == id }, range = if (p.selectedPeriod == id && p.range == "Periode") "Bulanan" else p.range) }
    suspend fun selectPeriod(id: String) = update { it.copy(range = "Periode", selectedPeriod = id) }
    suspend fun avatar(value: Int) = update { it.copy(avatar = value) }
    suspend fun backedUp() = update { it.copy(lastBackup = System.currentTimeMillis()) }
    suspend fun clear() = update { AppPreferences() }
}
