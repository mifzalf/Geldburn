package com.geldburn.app.ui.overview

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.geldburn.app.ui.*
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SavingsScreen() {
    // UI drafts only: saved instance state, not a persistent savings ledger.
    var names by rememberSaveable { mutableStateOf(arrayListOf("Dana Darurat", "Liburan")) }
    var targets by rememberSaveable { mutableStateOf(arrayListOf("10000000", "5000000")) }
    var showForm by rememberSaveable { mutableStateOf(false) }
    var name by rememberSaveable { mutableStateOf("") }
    var target by rememberSaveable { mutableStateOf("") }
    val amount = target.toLongOrNull()
    var transactionIndex by rememberSaveable { mutableIntStateOf(-1) }
    var menuIndex by remember { mutableIntStateOf(-1) }
    var actionNotice by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(22.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Tabungan", fontFamily = Nunito, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
            FilledTonalIconButton(onClick = { name = ""; target = ""; showForm = true },
                modifier = Modifier.size(48.dp), colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = Yellow, contentColor = Ink)) {
                Glyph("plus", Modifier.size(24.dp).semantics { contentDescription = "Buat tabungan" })
            }
        }
        names.forEachIndexed { index, title ->
            val background = listOf(Color(0xFFD9E1CD), Yellow, Purple, Color(0xFFB7D3E8))[index % 4]
            val foreground = if (index % 4 == 2) Color.White else Ink
            val targetAmount = targets[index].toLong()
            // Example balances only; newly created cards start empty.
            val savedAmount = when (index) { 0 -> 3500000L; 1 -> 1250000L; else -> 0L }
            val progress = (savedAmount.toFloat() / targetAmount).coerceIn(0f, 1f)
            val formatter = NumberFormat.getIntegerInstance(Locale.forLanguageTag("id-ID"))
            Column(Modifier.fillMaxWidth().rotate(if (index % 2 == 0) 2.5f else -2.5f).drawBehind {
                drawRoundRect(Ink.copy(alpha = .16f), topLeft = Offset(3.dp.toPx(), 6.dp.toPx()), size = size, cornerRadius = CornerRadius(28.dp.toPx()))
            }.clip(RoundedCornerShape(28.dp)).background(background)
                .joyBackdrop(if (index % 2 == 0) "income" else "categories")
                .clickable(onClickLabel = "Buka transaksi $title") { transactionIndex = index }
                .padding(horizontal = 24.dp, vertical = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(title, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = foreground, modifier = Modifier.weight(1f))
                    Box {
                        IconButton(onClick = { menuIndex = index }) {
                            Glyph("more-options", Modifier.size(24.dp).semantics { contentDescription = "Opsi tabungan $title" }, foreground)
                        }
                        DropdownMenu(expanded = menuIndex == index, onDismissRequest = { menuIndex = -1 },
                            offset = androidx.compose.ui.unit.DpOffset(0.dp, 6.dp),
                            shape = RoundedCornerShape(18.dp), containerColor = Paper) {
                            DropdownMenuItem(text = { Text("Edit") }, onClick = { menuIndex = -1; actionNotice = "Edit tabungan" })
                            DropdownMenuItem(text = { Text("Hapus", color = Color(0xFF883F3C)) }, onClick = { menuIndex = -1; actionNotice = "Hapus tabungan" })
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                    Column {
                        Text("Terkumpul", fontSize = 10.sp, color = foreground.copy(alpha = .8f))
                        Text("Rp${formatter.format(savedAmount)}", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = foreground)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Target", fontSize = 10.sp, color = foreground.copy(alpha = .8f))
                        Text("Rp${formatter.format(targetAmount)}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = foreground)
                    }
                }
                BoxWithConstraints(Modifier.fillMaxWidth().height(30.dp).clip(RoundedCornerShape(15.dp))
                    .background(foreground.copy(alpha = .12f)).semantics {
                        contentDescription = "Terkumpul ${formatter.format(savedAmount)} dari ${formatter.format(targetAmount)} Rupiah, ${(progress * 100).toInt()} persen"
                    }) {
                    Box(Modifier.fillMaxWidth(progress).fillMaxHeight().background(if (index % 4 == 2) Color(0xFFDAE9BA) else Ink, RoundedCornerShape(15.dp)))
                    // Keep the percentage next to the fill edge, including 0% and 100%.
                    val labelWidth = 46.dp
                    val insideFill = progress > .8f
                    val x = if (insideFill) (maxWidth * progress - labelWidth).coerceAtLeast(0.dp)
                        else (maxWidth * progress).coerceAtMost(maxWidth - labelWidth)
                    Box(Modifier.offset(x = x).width(labelWidth).fillMaxHeight(), contentAlignment = Alignment.Center) {
                        Text("${(progress * 100).toInt()}%", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold,
                            color = if (insideFill) { if (index % 4 == 2) Ink else Color.White } else foreground)
                    }
                }
            }
        }
    }
    if (transactionIndex in names.indices) SavingsTransactionSheet(
        title = names[transactionIndex], example = transactionIndex < 2,
        onDismiss = { transactionIndex = -1 },
    )
    actionNotice?.let { action ->
        AlertDialog(onDismissRequest = { actionNotice = null }, containerColor = Paper, shape = RoundedCornerShape(24.dp),
            title = { Text(action) }, text = { Text("Belum tersedia pada pratinjau ini. Tidak ada data yang diubah atau dihapus.") },
            confirmButton = { TextButton(onClick = { actionNotice = null }) { Text("Mengerti") } })
    }
    if (showForm) ModalBottomSheet(
        onDismissRequest = { showForm = false },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        dragHandle = null, containerColor = Paper,
    ) {
        Column(Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Buat tabungan", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                IconButton(onClick = { showForm = false }) {
                    Text("×", fontSize = 28.sp, modifier = Modifier.semantics { contentDescription = "Tutup form" })
                }
            }
            HorizontalDivider(color = Ink.copy(alpha = .16f))
            Text("Nama tabungan", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            OutlinedTextField(value = name, onValueChange = { name = it.take(60) },
                placeholder = { Text("Contoh: Dana darurat", fontSize = 14.sp) },
                textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.sp),
                singleLine = true, modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Nama tabungan" },
                shape = RoundedCornerShape(15.dp), colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = Color(0xFFFFFDF4), focusedContainerColor = Color(0xFFFFFDF4)))
            Text("Target nominal", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            OutlinedTextField(value = target, onValueChange = { target = it.filter { char -> char in '0'..'9' }.take(12) },
                prefix = { Text("Rp", fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }, placeholder = { Text("0", fontSize = 14.sp) },
                textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.sp), singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Target nominal Rupiah" },
                shape = RoundedCornerShape(15.dp), colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = Color(0xFFFFFDF4), focusedContainerColor = Color(0xFFFFFDF4)))
            Text("Pratinjau · belum disimpan permanen", fontSize = 11.sp)
            Button(enabled = name.isNotBlank() && amount != null && amount > 0, onClick = {
                names = ArrayList(names + name.trim())
                targets = ArrayList(targets + amount.toString())
                showForm = false
            }, modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Ink, contentColor = Paper), shape = RoundedCornerShape(24.dp)) {
                Text("Buat tabungan")
            }
        }
    }
}
