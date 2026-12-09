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

class LedgerViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = LedgerRepository(GeldburnDatabase.get(application).ledger(), GeldburnDatabase.get(application))
    val entries = repository.observe().map<List<LedgerEntry>, List<LedgerEntry>?> { it }
        .catch { error.value = "Data tidak dapat dibaca. Tutup dan buka kembali aplikasi."; emit(null) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val today = flow {
        // Date-based balances need no background job or destructive scheduled activation.
        while (true) { emit(LocalDate.now()); delay(1_000) }
    }.distinctUntilChanged().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LocalDate.now())
    val busy = MutableStateFlow(false)
    val error = MutableStateFlow<String?>(null)

    fun save(entry: LedgerEntry, editing: Boolean, done: () -> Unit) = mutate(done) {
        repository.save(entry, editing)
    }
    fun delete(entry: LedgerEntry, done: () -> Unit) = mutate(done) { repository.delete(entry) }

    private fun mutate(done: () -> Unit, action: suspend () -> Unit) {
        if (busy.value) return
        busy.value = true
        error.value = null
        viewModelScope.launch {
            try { action(); done() }
            catch (e: CancellationException) { throw e }
            catch (e: IllegalArgumentException) { error.value = e.message ?: "Perubahan tidak valid." }
            catch (e: Exception) { error.value = "Perubahan gagal disimpan. Data sebelumnya tetap tersedia. Silakan coba lagi." }
            finally { busy.value = false }
        }
    }
}
