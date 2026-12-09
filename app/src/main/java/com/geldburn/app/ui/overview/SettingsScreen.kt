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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsScreen(onBack: () -> Unit) {
    var sheet by rememberSaveable { mutableStateOf<String?>(null) }
    var name by rememberSaveable { mutableStateOf("Teman Geldburn") }
    var draftName by rememberSaveable { mutableStateOf("") }
    var theme by rememberSaveable { mutableStateOf("Ikuti sistem") }
    var hide by rememberSaveable { mutableStateOf(false) }
    var period by rememberSaveable { mutableStateOf("Bulanan kalender") }
    var day by rememberSaveable { mutableStateOf("25") }
    var defaultRange by rememberSaveable { mutableStateOf("Bulanan") }
    var avatar by rememberSaveable { mutableIntStateOf(0) }
    var notice by remember { mutableStateOf<String?>(null) }
    val avatarColors = listOf(Purple, Color(0xFFB7D3E8), Color(0xFFD9E1CD), Yellow)
    val context = LocalContext.current
    val version = remember { runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "—" }
    val licenses = remember { runCatching { context.assets.list("licenses")?.toList().orEmpty() }.getOrDefault(emptyList()) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Pengaturan", fontFamily = Nunito, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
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
        Text("Pratinjau pengaturan · pilihan belum diterapkan ke aplikasi", fontSize = 11.sp, color = Ink.copy(alpha = .7f))
        SettingsGroup("Tampilan", Color(0xFFD9E1CD), "income") {
            SettingsRow("appearance", "Tema aplikasi", theme) { sheet = "Tema aplikasi" }
            SettingsRow("eye-closed", "Privasi nominal", if (hide) "Sembunyikan saat dibuka" else "Tampilkan saat dibuka") { sheet = "Privasi nominal" }
        }
        SettingsGroup("Periode & laporan", Yellow, "categories") {
            SettingsRow("calendar", "Periode pencatatan", if (period == "Periode khusus") "Mulai tanggal $day" else period) { sheet = "Periode pencatatan" }
            SettingsRow("range-list", "Rentang default laporan", defaultRange) { sheet = "Rentang default laporan" }
        }
        SettingsGroup("Data & cadangan", Color(0xFFB7D3E8), "heatmap") {
            SettingsRow("backup", "Backup data", "Cadangan terakhir: belum ada") { sheet = "Backup data" }
            SettingsRow("restore", "Restore data", "Pulihkan dari file cadangan") { sheet = "Restore data" }
        }
        SettingsGroup("Keamanan", Color(0xFFE4D8EF), "income") {
            SettingsRow("lock", "Kunci aplikasi", "Biometrik atau PIN perangkat · belum aktif") { sheet = "Kunci aplikasi" }
        }
        SettingsGroup("Bantuan & tentang", Color(0xFFEBD5C2), "heatmap") {
            SettingsRow("guide", "Panduan singkat", "Catat, pahami, dan sisihkan") { sheet = "Panduan singkat" }
            SettingsRow("privacy", "Privasi", "Data lokal dan izin perangkat") { sheet = "Privasi" }
            SettingsRow("license", "Lisensi & atribusi", "Font dan ilustrasi") { sheet = "Lisensi & atribusi" }
            SettingsRow("info", "Versi aplikasi", "Geldburn $version · prototipe") { sheet = "Tentang Geldburn" }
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
                    Text("Nama untuk sapaan di Beranda. Saat ini hanya mengubah pratinjau profil.", fontSize = 13.sp)
                    OutlinedTextField(draftName, { draftName = it.take(40) }, label = { Text("Nama panggilan") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(15.dp))
                    Button(onClick = { name = draftName.trim(); sheet = null }, enabled = draftName.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("Simpan pratinjau") }
                }
                "Avatar" -> {
                    Text("Pilih warna latar avatar. Pilihan ilustrasi lain menyusul.", fontSize = 13.sp)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        avatarColors.forEachIndexed { index, color ->
                            Column(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(color).clickable { avatar = index }.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Image(painterResource(R.drawable.joy_profile), contentDescription = "Avatar ${listOf("ungu", "biru", "hijau", "kuning")[index]}", modifier = Modifier.fillMaxWidth().aspectRatio(1f))
                                Text(if (avatar == index) "Dipilih" else "Pilih", fontSize = 10.sp, color = if (index == 0) Color.White else Ink)
                            }
                        }
                    }
                }
                "Tema aplikasi" -> {
                    Text("Pilihan pratinjau. Tema global dan mode gelap belum diterapkan.", fontSize = 13.sp)
                    listOf("Ikuti sistem", "Terang", "Gelap").forEach { option -> SettingsChoice(option, theme == option) { theme = option } }
                }
                "Privasi nominal" -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Sembunyikan nominal saat aplikasi dibuka", modifier = Modifier.weight(1f), fontSize = 14.sp)
                        Switch(checked = hide, onCheckedChange = { hide = it })
                    }
                    Text("Pilihan pratinjau, belum memengaruhi kartu saldo atau tabungan.", fontSize = 12.sp)
                }
                "Periode pencatatan" -> {
                    listOf("Bulanan kalender", "Periode khusus").forEach { option -> SettingsChoice(option, period == option) { period = option } }
                    if (period == "Periode khusus") {
                        OutlinedTextField(day, { if (it.length <= 2 && it.all { char -> char in '0'..'9' }) day = it }, label = { Text("Tanggal mulai (1–28)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth(), isError = day.toIntOrNull() !in 1..28)
                        val d = day.toIntOrNull()
                        if (d in 1..28) Text(if (d == 1) "Contoh: 1 Januari–31 Januari" else "Contoh: $d Januari–${d!! - 1} Februari", fontSize = 13.sp)
                    } else Text("Tanggal 1 sampai hari terakhir setiap bulan.", fontSize = 13.sp)
                    Text("Mengubah periode tidak mereset saldo atau menghapus transaksi. Batas tanggal 1–28 masih rancangan; waktu berlakunya perubahan belum ditetapkan.", fontSize = 12.sp)
                    Button(onClick = { notice = "Pengaturan periode masih pratinjau. Jadwal dan transaksi belum berubah." }, enabled = period != "Periode khusus" || day.toIntOrNull() in 1..28, modifier = Modifier.fillMaxWidth()) { Text("Tinjau perubahan") }
                }
                "Rentang default laporan" -> {
                    listOf("Harian", "Mingguan", "Bulanan", "Periode").forEach { option -> SettingsChoice(option, defaultRange == option) { defaultRange = option } }
                    Text("Pilihan belum diterapkan pada halaman Laporan.", fontSize = 12.sp)
                }
                "Backup data" -> {
                    Text("Simpan transaksi, tabungan, target, riwayat, dan pengaturan dalam satu file cadangan.", fontSize = 14.sp)
                    Text("Cadangan terakhir: belum ada", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text("Nantinya lokasi file dipilih melalui penyimpanan Android. Belum ada file yang dibuat pada pratinjau ini.", fontSize = 12.sp)
                    Button(onClick = { notice = "Backup belum tersedia. Tidak ada file yang dibuat." }, modifier = Modifier.fillMaxWidth()) { Text("Buat backup") }
                }
                "Restore data" -> {
                    Text("Pemulihan akan menggantikan data saat ini, bukan menggabungkannya.", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text("Alur yang direncanakan: pilih file → periksa isi cadangan → backup data lama → konfirmasi penggantian.", fontSize = 13.sp)
                    Text("Pratinjau ini belum membaca file atau mengganti data.", fontSize = 12.sp)
                    Button(onClick = { notice = "Restore belum tersedia. Tidak ada file yang dibaca atau data yang diganti." }, modifier = Modifier.fillMaxWidth()) { Text("Pilih file backup") }
                }
                "Kunci aplikasi" -> {
                    Text("Gunakan biometrik atau PIN perangkat Android, tanpa membuat password baru.", fontSize = 14.sp)
                    Text("Belum aktif. Pratinjau ini tidak mengunci atau melindungi akses aplikasi.", fontSize = 12.sp)
                    Button(onClick = { notice = "Kunci aplikasi belum tersedia. Biometrik dan PIN perangkat belum diminta." }, modifier = Modifier.fillMaxWidth()) { Text("Atur keamanan") }
                }
                "Panduan singkat" -> {
                    Text("Catat uang harian", fontWeight = FontWeight.ExtraBold)
                    Text("Pilih kategori di Beranda, lalu isi nominal, catatan, dan tanggal. Form masih pratinjau.", fontSize = 13.sp)
                    Text("Baca laporan", fontWeight = FontWeight.ExtraBold)
                    Text("Lihat Transaksi atau Grafik. Pilih jenis rentang di kiri dan bulan atau minggu sebelumnya di kanan tab Grafik.", fontSize = 13.sp)
                    Text("Sisihkan lewat Tabungan", fontWeight = FontWeight.ExtraBold)
                    Text("Buat nama dan target. Setor berarti uang keluar dari saldo utama dan masuk ke tabungan; Tarik adalah kebalikannya. Ketuk kartu untuk membuka form dan riwayat.", fontSize = 13.sp)
                }
                "Privasi" -> {
                    Text("Tanpa login atau sinkronisasi cloud", fontWeight = FontWeight.ExtraBold)
                    Text("Geldburn dirancang lokal di perangkat. Saat ini transaksi masih data contoh; penyimpanan keuangan permanen belum tersedia.", fontSize = 13.sp)
                    Text("Mikrofon", fontWeight = FontWeight.ExtraBold)
                    Text("Fitur suara belum aktif. Nantinya izin diminta saat digunakan. Pemrosesan suara Android belum tentu sepenuhnya offline.", fontSize = 13.sp)
                    Text("File cadangan", fontWeight = FontWeight.ExtraBold)
                    Text("Simpan cadangan di tempat aman. Format, enkripsi, dan implementasi backup masih belum tersedia.", fontSize = 13.sp)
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
                    Text("Tahap prototipe UI. Belum digunakan sebagai buku keuangan sungguhan.", fontSize = 12.sp)
                }
                "Hapus semua data" -> {
                    Text("Semua transaksi, tabungan, dan pengaturan akan dihapus saat fitur ini tersedia.", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text("Buat backup terlebih dahulu. Implementasi final memerlukan konfirmasi eksplisit sebelum menghapus. Saat ini tidak ada data yang akan dihapus.", fontSize = 13.sp)
                    Button(onClick = { notice = "Penghapusan belum tersedia. Semua data pratinjau tetap utuh." }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF883F3C)), modifier = Modifier.fillMaxWidth()) { Text("Tinjau penghapusan") }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
    notice?.let { message -> AlertDialog(onDismissRequest = { notice = null }, containerColor = Paper,
        title = { Text("Pratinjau pengaturan") }, text = { Text(message) },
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
private fun SettingsChoice(title: String, selected: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick).padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
        RadioButton(selected = selected, onClick = onClick)
        Text(title, fontSize = 14.sp, modifier = Modifier.weight(1f))
    }
}
