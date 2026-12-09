package com.geldburn.app.ui.overview

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.geldburn.app.data.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate

class SavingsViewModel(application: Application) : AndroidViewModel(application) {
    private val db = GeldburnDatabase.get(application)
    private val repository = SavingsRepository(db)
    val error = MutableStateFlow<String?>(null)
    val busy = MutableStateFlow(false)
    val accounts = db.ledger().savings().map<List<SavingsAccount>, List<SavingsAccount>?> { it }
        .catch { error.value = "Tabungan tidak dapat dibaca."; emit(null) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val entries = db.ledger().observe().map<List<LedgerEntry>, List<LedgerEntry>?> { it }
        .catch { error.value = "Transaksi tidak dapat dibaca."; emit(null) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val today = flow { while (true) { emit(LocalDate.now()); delay(1000) } }.distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LocalDate.now())
    fun saveAccount(id: String?, name: String, target: Long, done: () -> Unit) = mutate(done) { repository.saveAccount(id, name, target) }
    fun transfer(id: String, income: Boolean, amount: Long, note: String, date: String, done: () -> Unit) = mutate(done) { repository.transfer(id, income, amount, note, date) }
    fun archive(id: String, done: () -> Unit) = mutate(done) { repository.archive(id) }
    private fun mutate(done: () -> Unit, action: suspend () -> Unit) {
        if (busy.value) return
        busy.value = true
        error.value = null
        viewModelScope.launch {
            try { action(); done() }
            catch (e: CancellationException) { throw e }
            catch (e: IllegalArgumentException) { error.value = e.message ?: "Data tidak valid." }
            catch (_: Exception) { error.value = "Gagal menyimpan perubahan. Silakan coba lagi." }
            finally { busy.value = false }
        }
    }
}
