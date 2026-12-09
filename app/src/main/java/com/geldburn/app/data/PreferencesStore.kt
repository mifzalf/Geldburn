package com.geldburn.app.data

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map

private val Context.preferencesDataStore by preferencesDataStore(name = "geldburn_preferences")
data class AppPreferences(val name: String = "Teman Geldburn", val avatar: Int = 0, val theme: String = "Ikuti sistem", val hide: Boolean = false, val range: String = "Bulanan", val locked: Boolean = false, val lastBackup: Long = 0)
class PreferencesStore(context: Context) {
    private val store = context.applicationContext.preferencesDataStore
    val values = store.data.map { p -> AppPreferences(p[stringPreferencesKey("name")] ?: "Teman Geldburn", p[intPreferencesKey("avatar")] ?: 0, p[stringPreferencesKey("theme")] ?: "Ikuti sistem", p[booleanPreferencesKey("hide")] ?: false, p[stringPreferencesKey("range")] ?: "Bulanan", p[booleanPreferencesKey("locked")] ?: false, p[longPreferencesKey("backup")] ?: 0) }
    val hideAmounts = values.map { it.hide }
    suspend fun setHideAmounts(value: Boolean) = boolean("hide", value)
    suspend fun text(key: String, value: String) { store.edit { it[stringPreferencesKey(key)] = value } }
    suspend fun boolean(key: String, value: Boolean) { store.edit { it[booleanPreferencesKey(key)] = value } }
    suspend fun avatar(value: Int) { require(value in 0..3); store.edit { it[intPreferencesKey("avatar")] = value } }
    suspend fun backedUp() { store.edit { it[longPreferencesKey("backup")] = System.currentTimeMillis() } }
    suspend fun clear() { store.edit { it.clear() } }
}
