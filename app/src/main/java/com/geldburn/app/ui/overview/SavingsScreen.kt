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
import androidx.compose.ui.graphics.graphicsLayer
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
internal fun SavingsScreen(arrival: Float = 1f) {
    val hidden = LocalAmountsHidden.current
    val model: SavingsViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    val storedAccounts by model.accounts.collectAsState()
    val storedEntries by model.entries.collectAsState()
    val today by model.today.collectAsState()
    val busy by model.busy.collectAsState()
    val error by model.error.collectAsState()
    val accounts = storedAccounts.orEmpty().filter { !it.archived }
    val entries = storedEntries.orEmpty()
    var editId by rememberSaveable { mutableStateOf<String?>(null) }
    var archiveId by rememberSaveable { mutableStateOf<String?>(null) }
    var showForm by rememberSaveable { mutableStateOf(false) }
    var name by rememberSaveable { mutableStateOf("") }
    var target by rememberSaveable { mutableStateOf("") }
    val amount = target.toLongOrNull()
    var transactionId by rememberSaveable { mutableStateOf<String?>(null) }
    var closeTransaction by remember { mutableStateOf(false) }
    var closeAccount by remember { mutableStateOf(false) }
    var accountSubmitted by remember { mutableStateOf(false) }
    LaunchedEffect(error) { if (error != null) accountSubmitted = false }
    var menuIndex by remember { mutableIntStateOf(-1) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(22.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Tabungan", color = Ink, fontFamily = Nunito, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
            FilledTonalIconButton(enabled = !busy && storedAccounts != null && storedEntries != null, onClick = { editId = null; name = ""; target = ""; closeAccount = false; accountSubmitted = false; showForm = true },
                modifier = Modifier.size(48.dp), colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = Yellow, contentColor = Ink)) {
                Glyph("plus", Modifier.size(24.dp).semantics { contentDescription = "Buat tabungan" })
            }
        }
        accounts.forEachIndexed { index, account ->
            val title = account.name
            val background = listOf(Color(0xFFD9E1CD), Yellow, Purple, Color(0xFFB7D3E8))[index % 4]
            val foreground = if (index % 4 == 2) Color.White else Ink
            val targetAmount = account.target
            val savedAmount = com.geldburn.app.data.SavingsRepository.savingsBalance(entries, account.id, today)
            val progress = (savedAmount.toFloat() / targetAmount).coerceIn(0f, 1f)
            val formatter = NumberFormat.getIntegerInstance(Locale.forLanguageTag("id-ID"))
            Column(Modifier.fillMaxWidth().graphicsLayer {
                if (index == 0) {
                    translationY = (1f - arrival) * (-25).dp.toPx()
                    scaleX = .96f + .04f * arrival
                    scaleY = .96f + .04f * arrival
                }
            }.rotate(if (index % 2 == 0) 2.5f else -2.5f).drawBehind {
                drawRoundRect(Ink.copy(alpha = .16f), topLeft = Offset(3.dp.toPx(), 6.dp.toPx()), size = size, cornerRadius = CornerRadius(28.dp.toPx()))
            }.clip(RoundedCornerShape(28.dp)).background(background)
                .joyBackdrop(if (index % 2 == 0) "income" else "categories")
                .clickable(enabled = !busy, onClickLabel = "Buka transaksi $title") { closeTransaction = false; transactionId = account.id }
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
                            DropdownMenuItem(enabled = !busy, text = { Text("Edit") }, onClick = { menuIndex = -1; editId = account.id; name = account.name; target = account.target.toString(); closeAccount = false; accountSubmitted = false; showForm = true })
                            DropdownMenuItem(enabled = !busy, text = { Text("Hapus", color = Color(0xFF883F3C)) }, onClick = { menuIndex = -1; archiveId = account.id })
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                    Column {
                        Text("Terkumpul", fontSize = 10.sp, color = foreground.copy(alpha = .8f))
                        Text(if (hidden) "••••••" else "Rp${formatter.format(savedAmount)}", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = foreground)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Target", fontSize = 10.sp, color = foreground.copy(alpha = .8f))
                        Text(if (hidden) "••••••" else "Rp${formatter.format(targetAmount)}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = foreground)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BoxWithConstraints(Modifier.weight(1f).height(30.dp).clip(RoundedCornerShape(15.dp))
                    .background(foreground.copy(alpha = .12f)).semantics {
                        contentDescription = if (hidden) "Kemajuan ${(progress * 100).toInt()} persen" else "Terkumpul ${formatter.format(savedAmount)} dari ${formatter.format(targetAmount)} Rupiah, ${(progress * 100).toInt()} persen"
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
                if (savedAmount >= targetAmount) Text("✓", color = foreground, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
    accounts.firstOrNull { it.id == transactionId }?.let { account -> SavingsTransactionSheet(
        title = account.name, history = entries.filter { it.savingsId == account.id }, busy = busy, error = error,
        onSave = { deposit, value, note, date -> model.transfer(account.id, !deposit, value, note, date) { closeTransaction = true } },
        onDismiss = { transactionId = null; closeTransaction = false }, closeRequested = closeTransaction,
    ) }
    error?.let { message -> AlertDialog(onDismissRequest = { model.error.value = null }, title = { Text("Tidak dapat menyimpan") }, text = { Text(message) }, confirmButton = { TextButton(onClick = { model.error.value = null }) { Text("Mengerti") } }) }
    archiveId?.let { id -> AlertDialog(onDismissRequest = { if (!busy) archiveId = null }, containerColor = Paper,
        title = { Text("Hapus tabungan?") }, text = { Text("Sisa saldo dikembalikan ke saldo utama. Tabungan diarsipkan dan riwayat tetap tersimpan.") },
        confirmButton = { TextButton(enabled = !busy, onClick = { model.archive(id) { archiveId = null } }) { Text("Hapus") } },
        dismissButton = { TextButton(enabled = !busy, onClick = { archiveId = null }) { Text("Batal") } }) }
    if (showForm) JoyFormSheet(onClosed = { showForm = false; closeAccount = false }, canClose = !busy, closeRequested = closeAccount) { close ->
        Column(Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(if (editId == null) "Buat tabungan" else "Edit tabungan", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                IconButton(enabled = !busy, onClick = close) {
                    Text("×", fontSize = 28.sp, modifier = Modifier.semantics { contentDescription = "Tutup form" })
                }
            }
            HorizontalDivider(color = Ink.copy(alpha = .16f))
            Text("Nama tabungan", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            OutlinedTextField(value = name, onValueChange = { name = it.take(60) },
                placeholder = { Text("Nama tabungan", fontSize = 14.sp) },
                textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.sp),
                singleLine = true, modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Nama tabungan" },
                shape = RoundedCornerShape(15.dp), colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = Color(0xFFFFFDF4), focusedContainerColor = Color(0xFFFFFDF4)))
            Text("Target nominal", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            OutlinedTextField(value = target, onValueChange = { target = it.filter { char -> char in '0'..'9' }.take(12) },
                prefix = { Text("Rp", fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }, placeholder = { Text("0", fontSize = 14.sp) },
                textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.sp), singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), visualTransformation = rupiahInputTransformation,
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Target nominal Rupiah" },
                shape = RoundedCornerShape(15.dp), colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = Color(0xFFFFFDF4), focusedContainerColor = Color(0xFFFFFDF4)))
            Button(enabled = !busy && !accountSubmitted && name.isNotBlank() && amount != null && amount > 0, onClick = {
                accountSubmitted = true
                model.saveAccount(editId, name, amount!!) { closeAccount = true }
            }, modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Ink, contentColor = Paper), shape = RoundedCornerShape(24.dp)) {
                Text(if (editId == null) "Buat tabungan" else "Simpan perubahan")
            }
        }
    }
}
