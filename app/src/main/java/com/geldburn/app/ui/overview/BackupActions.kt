package com.geldburn.app.ui.overview

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.geldburn.app.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun BackupActions(restore: Boolean) {
    val context = LocalContext.current
    val store = remember { BackupStore(context) }
    val scope = rememberCoroutineScope()
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var pending by remember { mutableStateOf<BackupStore.Snapshot?>(null) }
    val create = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri != null) scope.launch {
            busy = true
            try {
                withContext(Dispatchers.IO) {
                    val bytes = BackupStore.encode(store.snapshot(), password)
                    require(bytes.size <= BackupStore.MAX_BYTES)
                    requireNotNull(context.contentResolver.openOutputStream(uri, "wt")).use { it.write(bytes); it.flush() }
                    PreferencesStore(context).backedUp()
                }
                password = ""; message = "Backup berhasil disimpan."
            } catch (_: Exception) { message = "Backup gagal. File yang tidak lengkap jangan digunakan." }
            finally { busy = false }
        }
    }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            busy = true
            try {
                pending = withContext(Dispatchers.IO) {
                    val bytes = requireNotNull(context.contentResolver.openInputStream(uri)).use { input ->
                        val output = java.io.ByteArrayOutputStream()
                        val buffer = ByteArray(8192)
                        while (true) { val count = input.read(buffer); if (count < 0) break; require(output.size() + count <= BackupStore.MAX_BYTES); output.write(buffer, 0, count) }
                        output.toByteArray()
                    }
                    BackupStore.decode(bytes, password)
                }
            } catch (_: Exception) { message = "File tidak valid, versi tidak didukung, atau password salah." }
            finally { busy = false }
        }
    }
    OutlinedTextField(password, { password = it.take(128) }, label = { Text("Password backup") }, enabled = !busy, singleLine = true, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
    Button(enabled = !busy && password.length >= 8, onClick = { if (restore) open.launch(arrayOf("application/octet-stream", "*/*")) else create.launch("geldburn-${java.time.LocalDate.now()}.gbk") }, modifier = Modifier.fillMaxWidth()) {
        Text(if (busy) "Memproses…" else if (restore) "Pilih file backup" else "Buat backup")
    }
    pending?.let { snapshot -> AlertDialog(onDismissRequest = { if (!busy) pending = null },
        title = { Text("Ganti data perangkat?") }, text = { Text("${snapshot.entries.size} transaksi dan ${snapshot.accounts.size} tabungan. Data saat ini akan diganti. Buat backup data lama terlebih dahulu jika masih diperlukan.") },
        dismissButton = { TextButton(enabled = !busy, onClick = { pending = null }) { Text("Batal") } },
        confirmButton = { TextButton(enabled = !busy, onClick = { scope.launch {
            busy = true
            try { withContext(Dispatchers.IO) { store.replace(snapshot) }; pending = null; password = ""; message = "Data berhasil dipulihkan." }
            catch (_: Exception) { message = "Pemulihan gagal. Data lama tetap tersimpan." }
            finally { busy = false }
        } }) { Text("Ganti data") } }) }
    message?.let { AlertDialog(onDismissRequest = { message = null }, title = { Text(if (restore) "Restore" else "Backup") }, text = { Text(it) }, confirmButton = { TextButton(onClick = { message = null }) { Text("Tutup") } }) }
}
