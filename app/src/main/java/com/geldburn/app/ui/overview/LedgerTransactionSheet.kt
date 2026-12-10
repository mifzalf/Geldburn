package com.geldburn.app.ui.overview

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.geldburn.app.data.LedgerEntry
import com.geldburn.app.ui.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LedgerTransactionSheet(initialCategory: String, initialIncome: Boolean, original: LedgerEntry?,
    entries: List<LedgerEntry>, today: LocalDate, busy: Boolean, error: String?,
    onSave: (LedgerEntry) -> Unit, onDelete: (LedgerEntry) -> Unit, onDismiss: () -> Unit, startVoice: Boolean = false) {
    var amount by rememberSaveable { mutableStateOf(original?.amount?.toString().orEmpty()) }
    var note by rememberSaveable { mutableStateOf(original?.note.orEmpty()) }
    var dateText by rememberSaveable { mutableStateOf(original?.date ?: today.toString()) }
    var income by rememberSaveable { mutableStateOf(original?.income ?: initialIncome) }
    var category by rememberSaveable { mutableStateOf(original?.category ?: initialCategory) }
    val entryId = rememberSaveable { original?.id ?: UUID.randomUUID().toString() }
    var voiceText by remember { mutableStateOf<String?>(null) }
    val voice = rememberVoiceEntry { voiceText = it }
    var voiceStarted by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(startVoice) { if (startVoice && !voiceStarted) { voiceStarted = true; voice() } }
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val date = LocalDate.parse(dateText)
    val categories = if (income) listOf("Gaji", "Bonus", "Hadiah", "Penjualan", "Lainnya") else listOf("Makan", "Transport", "Belanja", "Tagihan", "Hiburan", "Lainnya")
    ModalBottomSheet(onDismissRequest = { if (!busy) onDismiss() }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), dragHandle = null, containerColor = Paper) {
        Column(Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(category, style = MaterialTheme.typography.titleLarge)
                    Text(if (income) "Pemasukan" else "Pengeluaran", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (income) Color(0xFF36502F) else Color(0xFF883F3C), modifier = Modifier.background(if (income) Color(0xFFD9E1CD) else Color(0xFFF0D4CB), RoundedCornerShape(50)).padding(horizontal = 12.dp, vertical = 5.dp))
                }
                IconButton(enabled = !busy, onClick = { android.app.DatePickerDialog(context, { _, y, m, d -> dateText = LocalDate.of(y, m + 1, d).toString() }, date.year, date.monthValue - 1, date.dayOfMonth).show() }) { Glyph("calendar", Modifier.size(24.dp)) }
                IconButton(onClick = onDismiss, enabled = !busy) { Text("×", fontSize = 28.sp) }
            }
            if (original != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(false, true).forEach { value -> FilterChip(selected = income == value, enabled = !busy, onClick = { income = value; category = "Lainnya" }, label = { Text(if (value) "Pemasukan" else "Pengeluaran") }) }
            }
            Text("Kategori", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                categories.forEach { value -> FilterChip(selected = category == value, enabled = !busy, onClick = { category = value }, label = { Text(value) }) }
            }
            }
            Text(date.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("id-ID"))), fontSize = 12.sp)
            HorizontalDivider(color = Ink.copy(alpha = .16f))
            TextButton(enabled = !busy, onClick = voice) { Text("Isi dengan suara") }
            Text("Nominal", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            OutlinedTextField(amount, { if (it.length <= 12 && it.all { c -> c in '0'..'9' }) amount = it }, enabled = !busy, prefix = { Text("Rp") }, placeholder = { Text("0") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), shape = RoundedCornerShape(15.dp), modifier = Modifier.fillMaxWidth())
            Text("Catatan", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            OutlinedTextField(note, { note = it.take(500) }, enabled = !busy, placeholder = { Text("Catatan transaksi") }, shape = RoundedCornerShape(15.dp), modifier = Modifier.fillMaxWidth())
            if (original == null) {
                HorizontalDivider()
                Text("Riwayat bulan ini", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                val previous = entries.filter { it.income == income && it.category == category && it.date >= today.withDayOfMonth(1).toString() && it.date <= today.toString() }.sortedByDescending { it.date }.take(10)
                if (previous.isEmpty()) Text("Belum ada transaksi kategori ini.", fontSize = 12.sp)
                Column(Modifier.heightIn(max = 130.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    previous.forEach { entry ->
                        Text("${entry.note.ifBlank { entry.category }} · ${if (LocalAmountsHidden.current) "••••••" else "Rp${java.text.NumberFormat.getIntegerInstance(Locale.forLanguageTag("id-ID")).format(entry.amount)}"}",
                            fontSize = 12.sp, modifier = Modifier.fillMaxWidth().background(Color(0xFFE4D8EF), RoundedCornerShape(12.dp)).clickable(enabled = !busy) { amount = entry.amount.toString(); note = entry.note }.padding(14.dp))
                    }
                }
            }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
            Button(enabled = !busy && (amount.toLongOrNull() ?: 0) > 0, onClick = {
                onSave(LedgerEntry(id = entryId, income = income, category = category, amount = amount.toLong(), note = note.trim(), date = dateText, createdAt = original?.createdAt ?: System.currentTimeMillis()))
            }, modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp).pointerInput(busy) { detectTapGestures(onLongPress = { if (!busy) { haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress); voice() } }) }, colors = ButtonDefaults.buttonColors(containerColor = Ink, contentColor = Paper)) {
                Text(if (busy) "Menyimpan…" else if (original == null) "Simpan transaksi" else "Simpan perubahan")
            }
            if (original != null) TextButton(onClick = { confirmDelete = true }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("Hapus transaksi", color = Color(0xFF883F3C)) }
        }
    }
    voiceText?.let { text ->
        val parsed = parseVoice(text)
        AlertDialog(onDismissRequest = { voiceText = null }, title = { Text("Periksa hasil suara") },
            text = { Text(if (parsed == null) "Nominal belum dikenali. Isi nominal secara manual.\n$text" else "Rp${parsed.amount}\n${parsed.note}\nGanti isi form dengan hasil ini?") },
            confirmButton = { TextButton(onClick = { if (parsed != null) { amount = parsed.amount.toString(); note = parsed.note }; voiceText = null }) { Text(if (parsed == null) "Mengerti" else "Gunakan") } },
            dismissButton = { TextButton(onClick = { voiceText = null }) { Text("Batal") } })
    }
    if (confirmDelete && original != null) AlertDialog(onDismissRequest = { if (!busy) confirmDelete = false }, containerColor = Paper,
        title = { Text("Hapus transaksi?") }, text = { Text("Transaksi akan dihapus dan saldo dihitung ulang. Tindakan ini tidak dapat dibatalkan.") },
        confirmButton = { TextButton(enabled = !busy, onClick = { confirmDelete = false; onDelete(original) }) { Text("Hapus") } },
        dismissButton = { TextButton(enabled = !busy, onClick = { confirmDelete = false }) { Text("Batal") } })
}
