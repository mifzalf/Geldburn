package com.geldburn.app.ui.overview

import androidx.compose.foundation.Image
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.geldburn.app.R
import com.geldburn.app.ui.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsScreen(onBack: () -> Unit) {
    val settingsContext = LocalContext.current
    val periodScope = rememberCoroutineScope()
    var sheet by rememberSaveable { mutableStateOf<String?>(null) }
    val preferences = remember { com.geldburn.app.data.PreferencesStore(settingsContext) }
    val saved by preferences.values.collectAsState(initial = com.geldburn.app.data.AppPreferences())
    val name = saved.name
    var draftName by rememberSaveable { mutableStateOf("") }
    val hide = saved.hide
    var periodId by rememberSaveable { mutableStateOf<String?>(null) }
    var periodName by rememberSaveable { mutableStateOf("") }
    var day by rememberSaveable { mutableStateOf("") }
    var periodForm by rememberSaveable { mutableStateOf(false) }
    var deletePeriod by remember { mutableStateOf<com.geldburn.app.data.NamedPeriod?>(null) }
    val defaultRange = saved.range
    val avatar = saved.avatar
    var notice by remember { mutableStateOf<String?>(null) }
    val avatarColors = listOf(Purple, Color(0xFFB7D3E8), Color(0xFFD9E1CD), Yellow)
    val context = LocalContext.current
    val version = remember { runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "—" }
    val licenses = remember { runCatching { context.assets.list("licenses")?.toList().orEmpty() }.getOrDefault(emptyList()) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Pengaturan", color = Ink, fontFamily = Nunito, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
            TextButton(onClick = onBack) { Text("Kembali", color = Ink) }
        }
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Purple).joyBackdrop("saldo").padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Image(painterResource(R.drawable.joy_profile), contentDescription = "Avatar profil", modifier = Modifier.size(68.dp).clip(RoundedCornerShape(22.dp)).background(avatarColors[avatar]))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(name, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                    Text("Ruang kecil untuk uangmu.", fontSize = 12.sp, color = Color.White.copy(alpha = .85f))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = { draftName = name; sheet = "Nama panggilan" }, colors = ButtonDefaults.filledTonalButtonColors(containerColor = Paper, contentColor = Ink)) { Text("Ubah nama") }
                FilledTonalButton(onClick = { sheet = "Avatar" }, colors = ButtonDefaults.filledTonalButtonColors(containerColor = Yellow, contentColor = Ink)) { Text("Avatar") }
            }
            Text("Profil lokal · tanpa akun atau login", fontSize = 11.sp, color = Color.White.copy(alpha = .85f))
        }
        SettingsGroup("Tampilan", Color(0xFFD9E1CD), "income") {
            SettingsToggle("eye-closed", "Privasi nominal", if (hide) "Sembunyikan saat dibuka" else "Tampilkan saat dibuka", hide) { value ->
                periodScope.launch { preferences.setHideAmounts(value) }
            }
        }
        SettingsGroup("Periode & laporan", Yellow, "categories") {
            SettingsRow("calendar", "Periode pencatatan", "${saved.periods.size} periode") { periodForm = false; sheet = "Periode pencatatan" }
            SettingsRow("range-list", "Rentang default laporan", if (defaultRange == "Periode") saved.periods.find { it.id == saved.selectedPeriod }?.let { "Periode · ${it.name}" } ?: "Periode" else defaultRange) { sheet = "Rentang default laporan" }
        }
        SettingsGroup("Data & cadangan", Color(0xFFB7D3E8), "heatmap") {
            SettingsRow("backup", "Backup data", if (saved.lastBackup == 0L) "Cadangan terakhir: belum ada" else java.text.DateFormat.getDateTimeInstance().format(java.util.Date(saved.lastBackup))) { sheet = "Backup data" }
            SettingsRow("restore", "Restore data", "Pulihkan dari file cadangan") { sheet = "Restore data" }
        }
        SettingsGroup("Keamanan", Color(0xFFE4D8EF), "income") {
            SettingsToggle("lock", "Kunci aplikasi", if (saved.locked) "Aktif" else "Nonaktif", saved.locked) { enabled ->
                val manager = context.getSystemService(android.content.Context.KEYGUARD_SERVICE) as android.app.KeyguardManager
                if (enabled && !manager.isDeviceSecure) notice = "Atur PIN atau password perangkat terlebih dahulu."
                else periodScope.launch { preferences.boolean("locked", enabled) }
            }
        }
        SettingsGroup("Bantuan & tentang", Color(0xFFEBD5C2), "heatmap") {
            SettingsRow("guide", "Panduan singkat", "Catat, pahami, dan sisihkan") { sheet = "Panduan singkat" }
            SettingsRow("privacy", "Privasi", "Data lokal dan izin perangkat") { sheet = "Privasi" }
            SettingsRow("license", "Lisensi & atribusi", "Font dan ilustrasi") { sheet = "Lisensi & atribusi" }
            SettingsRow("info", "Versi aplikasi", "Geldburn $version") { sheet = "Tentang Geldburn" }
        }
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(Color(0xFFF0D4CB)).padding(18.dp)) {
            SettingsRow("delete", "Hapus semua data", "Tindakan permanen · perlu konfirmasi", Color(0xFF883F3C)) { sheet = "Hapus semua data" }
        }
    }
    if (sheet != null) ModalBottomSheet(onDismissRequest = { sheet = null },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), dragHandle = null, containerColor = Paper) {
        Column(Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(sheet.orEmpty(), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                IconButton(onClick = { sheet = null }) { Text("×", fontSize = 28.sp, modifier = Modifier.semantics { contentDescription = "Tutup pengaturan" }) }
            }
            HorizontalDivider(color = Ink.copy(alpha = .15f))
            when (sheet) {
                "Nama panggilan" -> {
                    OutlinedTextField(draftName, { draftName = it.take(40) }, label = { Text("Nama panggilan") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(15.dp))
                    Button(onClick = { periodScope.launch { preferences.text("name", draftName.trim()); sheet = null } }, enabled = draftName.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("Simpan") }
                }
                "Avatar" -> {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        avatarColors.forEachIndexed { index, color ->
                            Column(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(color).clickable { periodScope.launch { preferences.avatar(index) } }.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Image(painterResource(R.drawable.joy_profile), contentDescription = "Avatar ${listOf("ungu", "biru", "hijau", "kuning")[index]}", modifier = Modifier.fillMaxWidth().aspectRatio(1f))
                                Text(if (avatar == index) "Dipilih" else "Pilih", fontSize = 10.sp, color = if (index == 0) Color.White else Ink)
                            }
                        }
                    }
                }
                "Periode pencatatan" -> {
                    saved.periods.forEach { p ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("${p.name} · tanggal ${p.day}", modifier = Modifier.weight(1f))
                            TextButton(onClick = { periodId = p.id; periodName = p.name; day = p.day.toString(); periodForm = true }) { Text("Edit") }
                            TextButton(onClick = { deletePeriod = p }) { Text("Hapus") }
                        }
                    }
                    if (periodForm) {
                        OutlinedTextField(periodName, { periodName = it.take(40) }, label = { Text("Nama periode") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(day, { if (it.length <= 2 && it.all { c -> c in '0'..'9' }) day = it }, label = { Text("Tanggal mulai (1–31)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                        if ((day.toIntOrNull() ?: 0) > 28) Text("Jika tanggal tidak tersedia, gunakan hari terakhir bulan tersebut.", fontSize = 12.sp)
                        Button(enabled = periodName.isNotBlank() && day.toIntOrNull() in 1..31, onClick = { periodScope.launch {
                            try { preferences.savePeriod(periodId, periodName, day.toInt()); periodForm = false }
                            catch (e: Exception) { notice = e.message ?: "Periode gagal disimpan." }
                        } }, modifier = Modifier.fillMaxWidth()) { Text("Simpan periode") }
                    } else Button(onClick = { periodId = null; periodName = ""; day = ""; periodForm = true }, modifier = Modifier.fillMaxWidth()) { Text("Tambah periode") }
                }
                "Rentang default laporan" -> {
                    listOf("Harian", "Mingguan", "Bulanan").forEach { option -> SettingsChoice(option, defaultRange == option) { periodScope.launch { preferences.text("range", option) } } }
                    Text("Periode", fontWeight = FontWeight.Bold)
                    if (saved.periods.isEmpty()) TextButton(onClick = { periodForm = false; sheet = "Periode pencatatan" }) { Text("Buat periode") }
                    saved.periods.forEach { p -> SettingsChoice("${p.name} · tanggal ${p.day}", defaultRange == "Periode" && saved.selectedPeriod == p.id) { periodScope.launch { preferences.selectPeriod(p.id) } } }
                }
                "Backup data" -> {
                    BackupActions(restore = false)
                }
                "Restore data" -> {
                    Text("Pemulihan akan menggantikan data saat ini, bukan menggabungkannya.", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    BackupActions(restore = true)
                }
                "Panduan singkat" -> {
                    Text("Catat uang harian", fontWeight = FontWeight.ExtraBold)
                    Text("Pilih kategori di Beranda, lalu isi nominal, catatan, dan tanggal. Ketuk transaksi di Laporan untuk edit atau hapus. Transaksi masa depan memengaruhi saldo saat tanggalnya tiba.", fontSize = 13.sp)
                    Text("Baca laporan", fontWeight = FontWeight.ExtraBold)
                    Text("Lihat Transaksi atau Grafik. Pilih jenis rentang di kiri dan bulan atau minggu sebelumnya di kanan tab Grafik.", fontSize = 13.sp)
                    Text("Sisihkan lewat Tabungan", fontWeight = FontWeight.ExtraBold)
                    Text("Buat nama dan target. Setor berarti uang keluar dari saldo utama dan masuk ke tabungan; Tarik adalah kebalikannya. Ketuk kartu untuk membuka form dan riwayat.", fontSize = 13.sp)
                }
                "Privasi" -> {
                    Text("Tanpa login atau sinkronisasi cloud", fontWeight = FontWeight.ExtraBold)
                    Text("Transaksi manual disimpan lokal di perangkat. Laporan dan Tabungan menggunakan transaksi yang tersimpan. Menghapus aplikasi dapat menghilangkan transaksi. Simpan backup di luar penyimpanan aplikasi.", fontSize = 13.sp)
                    Text("Mikrofon", fontWeight = FontWeight.ExtraBold)
                    Text("Input suara menggunakan layanan pengenalan Android. Pemrosesan belum tentu offline; akses mikrofon dikelola layanan tersebut.", fontSize = 13.sp)
                    Text("File cadangan", fontWeight = FontWeight.ExtraBold)
                    Text("Backup tidak memakai password dan tidak dienkripsi. Siapa pun yang memiliki file dapat membaca isinya. Simpan di tempat aman.", fontSize = 13.sp)
                }
                "Lisensi & atribusi" -> {
                    Text("Tipografi: Nunito dan Manrope. Avatar saat ini berupa ilustrasi vektor khusus Geldburn; aset Notionists lama tetap disertakan dengan atribusinya.", fontSize = 13.sp)
                    licenses.forEach { file ->
                        Text(file, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text(remember(file) { runCatching { context.assets.open("licenses/$file").bufferedReader().use { it.readText() } }.getOrDefault("Lisensi tidak dapat dibaca.") }, fontSize = 11.sp)
                    }
                }
                "Tentang Geldburn" -> {
                    Text("Geldburn $version", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Pencatatan uang harian dan tabungan pribadi. Android · Rupiah · Bahasa Indonesia.", fontSize = 14.sp)
                    Text("Transaksi dan tabungan tersimpan lokal di perangkat.", fontSize = 12.sp)
                }
                "Hapus semua data" -> {
                    var confirmation by remember { mutableStateOf("") }
                    OutlinedTextField(confirmation, { confirmation = it }, label = { Text("Ketik GeldBurnHAPUS untuk konfirmasi") }, modifier = Modifier.fillMaxWidth())
                    Button(enabled = confirmation == "GeldBurnHAPUS", onClick = { periodScope.launch {
                        try { com.geldburn.app.data.BackupStore(context).reset(); sheet = null }
                        catch (_: Exception) { notice = "Penghapusan gagal." }
                    } }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF883F3C)), modifier = Modifier.fillMaxWidth()) { Text("Hapus semua data") }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
    deletePeriod?.let { p -> AlertDialog(onDismissRequest = { deletePeriod = null }, title = { Text("Hapus periode ${p.name}?") }, text = { Text("Transaksi tidak dihapus. Jika periode ini sedang digunakan, rentang default kembali ke Bulanan.") }, dismissButton = { TextButton(onClick = { deletePeriod = null }) { Text("Batal") } }, confirmButton = { TextButton(onClick = { periodScope.launch { preferences.deletePeriod(p.id); deletePeriod = null; periodForm = false } }) { Text("Hapus") } }) }
    notice?.let { message -> AlertDialog(onDismissRequest = { notice = null }, containerColor = Paper,
        title = { Text("Pengaturan") }, text = { Text(message) },
        confirmButton = { TextButton(onClick = { notice = null }) { Text("Mengerti") } }) }
}

@Composable
private fun SettingsGroup(title: String, color: Color, ornament: String, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(color).joyBackdrop(ornament).padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(bottom = 5.dp))
        content()
    }
}

@Composable
private fun SettingsRow(icon: String, title: String, subtitle: String, tint: Color = Ink, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick).heightIn(min = 64.dp).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Glyph(icon, Modifier.size(23.dp), tint)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = tint)
            Text(subtitle, fontSize = 11.sp, color = tint.copy(alpha = .8f))
        }
        Glyph("settings-chevron", Modifier.size(16.dp), tint)
    }
}

@Composable
private fun SettingsToggle(icon: String, title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Glyph(icon, Modifier.size(23.dp), Ink)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ink)
            Text(subtitle, fontSize = 11.sp, color = Ink.copy(alpha = .8f))
        }
        Switch(checked = checked, onCheckedChange = onChange, modifier = Modifier.semantics { contentDescription = title })
    }
}

@Composable
private fun SettingsChoice(title: String, selected: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick).padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
        RadioButton(selected = selected, onClick = onClick)
        Text(title, fontSize = 14.sp, modifier = Modifier.weight(1f))
    }
}
