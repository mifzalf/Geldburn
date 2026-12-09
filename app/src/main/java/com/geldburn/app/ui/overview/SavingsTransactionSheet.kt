package com.geldburn.app.ui.overview

import android.app.DatePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.geldburn.app.ui.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SavingsTransactionSheet(title: String, example: Boolean, onDismiss: () -> Unit) {
    var deposit by rememberSaveable { mutableStateOf(true) }
    var amount by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var dateValue by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    var notice by remember { mutableStateOf(false) }
    val date = LocalDate.parse(dateValue)
    val context = LocalContext.current
    val locale = Locale.forLanguageTag("id-ID")
    val typeColor = if (deposit) Color(0xFF36502F) else Color(0xFF883F3C)
    val typeBackground = if (deposit) Color(0xFFD9E1CD) else Color(0xFFF0D4CB)
    ModalBottomSheet(onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), dragHandle = null, containerColor = Paper) {
        Column(Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                IconButton(onClick = onDismiss) { Text("×", fontSize = 28.sp, modifier = Modifier.semantics { contentDescription = "Tutup form" }) }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = { deposit = !deposit },
                    colors = ButtonDefaults.filledTonalButtonColors(containerColor = typeBackground, contentColor = typeColor)) {
                    Text(if (deposit) "Setor ⇄" else "Tarik ⇄", fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.weight(1f))
                Text(date.format(DateTimeFormatter.ofPattern("d MMM yyyy", locale)), fontSize = 12.sp)
                IconButton(onClick = {
                    DatePickerDialog(context, { _, year, month, day -> dateValue = LocalDate.of(year, month + 1, day).toString() },
                        date.year, date.monthValue - 1, date.dayOfMonth).show()
                }) { Glyph("calendar", Modifier.size(24.dp).semantics { contentDescription = "Ubah tanggal transaksi tabungan" }) }
            }
            Text(if (deposit) "Saldo utama → $title" else "$title → Saldo utama", fontSize = 12.sp, color = typeColor)
            HorizontalDivider(color = Ink.copy(alpha = .16f))
            Text("Nominal", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            OutlinedTextField(amount, { if (it.all { char -> char in '0'..'9' } && it.length <= 12) amount = it },
                prefix = { Text("Rp", fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }, placeholder = { Text("0", fontSize = 14.sp) },
                textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.sp), shape = RoundedCornerShape(15.dp),
                colors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = Color(0xFFFFFDF4), focusedContainerColor = Color(0xFFFFFDF4)),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true,
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Nominal Rupiah" })
            Text("Catatan", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            OutlinedTextField(note, { note = it.take(500) }, placeholder = { Text(if (deposit) "Contoh: sisihkan gaji" else "Contoh: kebutuhan mendadak") },
                shape = RoundedCornerShape(15.dp), colors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = Color(0xFFFFFDF4), focusedContainerColor = Color(0xFFFFFDF4)),
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Catatan transaksi tabungan" })
            HorizontalDivider(color = Ink.copy(alpha = .12f))
            Text("Riwayat tabungan", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            if (example) {
                Text("Data contoh · ketuk untuk mengisi", fontSize = 11.sp, color = Ink.copy(alpha = .65f))
                Column(Modifier.fillMaxWidth().heightIn(max = 116.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(true to "Sisihkan gaji", false to "Kebutuhan mendadak").forEach { (wasDeposit, oldNote) ->
                        val oldAmount = if (wasDeposit) 500000L else 100000L
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFFE4D8EF))
                            .clickable(onClickLabel = "Gunakan transaksi $oldNote") { deposit = wasDeposit; amount = oldAmount.toString(); note = oldNote }
                            .padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Glyph("history", Modifier.size(19.dp), Color(0xFF674A79))
                            Column(Modifier.weight(1f)) {
                                Text(oldNote, fontSize = 12.sp)
                                Text("${if (wasDeposit) "Setor" else "Tarik"} · ${LocalDate.now().minusDays(if (wasDeposit) 2 else 1).format(DateTimeFormatter.ofPattern("d MMM", locale))}", fontSize = 10.sp)
                            }
                            Text("${if (wasDeposit) "+" else "−"}Rp${java.text.NumberFormat.getIntegerInstance(locale).format(oldAmount)}", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else Text("Belum ada riwayat tabungan.", fontSize = 12.sp, color = Ink.copy(alpha = .65f))
            Text("Pratinjau · saldo belum dipindahkan.", fontSize = 11.sp)
            Button(onClick = { notice = true }, enabled = (amount.toLongOrNull() ?: 0) > 0,
                modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp), shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Ink, contentColor = Paper)) {
                Text(if (deposit) "Setor ke tabungan" else "Tarik ke saldo utama")
            }
        }
    }
    if (notice) AlertDialog(onDismissRequest = { notice = false }, containerColor = Paper,
        title = { Text("Pratinjau transaksi") }, text = { Text("Transaksi belum disimpan dan saldo tidak berubah.") },
        confirmButton = { TextButton(onClick = { notice = false; onDismiss() }) { Text("Mengerti") } })
}
