package com.geldburn.app.ui.overview

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.border
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import com.geldburn.app.R
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import kotlinx.coroutines.launch
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.semantics.Role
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

private val id = Locale.forLanguageTag("id-ID")
private val expenseCategories = listOf("Makan", "Transport", "Belanja", "Tagihan", "Hiburan", "Lainnya")
private val incomeCategories = listOf("Gaji", "Bonus", "Hadiah", "Penjualan", "Lainnya")

// Gently bowed edges and unequal corners, matching Joy's hand-shaped balance card.
private val FlameShape = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    moveTo(.53f*w, 0f)
    cubicTo(.68f*w,.3f*h,.94f*w,.3f*h,.95f*w,.62f*h)
    cubicTo(w,.88f*h,.75f*w,h,.5f*w,h)
    cubicTo(.18f*w,h,0f,.82f*h,.06f*w,.56f*h)
    cubicTo(.1f*w,.39f*h,.23f*w,.29f*h,.28f*w,.17f*h)
    cubicTo(.29f*w,.35f*h,.34f*w,.4f*h,.4f*w,.43f*h)
    cubicTo(.51f*w,.29f*h,.56f*w,.14f*h,.53f*w,0f)
    close()
}

private val BalanceShape = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    // Parallel waves translated vertically; identical straight sides and corner radii.
    moveTo(.1f*w, .05f*h)
    cubicTo(.25f*w, .05f*h, .32f*w, .025f*h, .5f*w, .05f*h)
    cubicTo(.68f*w, .075f*h, .75f*w, .05f*h, .9f*w, .05f*h)
    cubicTo(.96f*w, .05f*h, w, .1f*h, w, .19f*h)
    lineTo(w, .81f*h)
    cubicTo(w, .9f*h, .96f*w, .95f*h, .9f*w, .95f*h)
    cubicTo(.75f*w, .95f*h, .68f*w, .975f*h, .5f*w, .95f*h)
    cubicTo(.32f*w, .925f*h, .25f*w, .95f*h, .1f*w, .95f*h)
    cubicTo(.04f*w, .95f*h, 0f, .9f*h, 0f, .81f*h)
    lineTo(0f, .19f*h)
    cubicTo(0f, .1f*h, .04f*w, .05f*h, .1f*w, .05f*h)
    close()
}

// UI-only daily fixture: no income today. Replace with date-filtered ledger totals later.
private val dailyPreviewTotals = listOf("Total pengeluaran" to 59000L, "Total pemasukan" to 0L)

/** UI prototype only: no ledger, persistence, microphone or financial mutations. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun OverviewScreen(modifier: Modifier = Modifier) {
    var page by rememberSaveable { mutableStateOf("Beranda") }
    var income by rememberSaveable { mutableStateOf(false) }
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    var hidden by rememberSaveable { mutableStateOf(false) }
    var notice by rememberSaveable { mutableStateOf(false) }
    Scaffold(
        modifier = modifier,
        containerColor = if (page == "Laporan") Purple else Paper,
        bottomBar = {
            Box {
                // Soft white haze behind navigation, not on its icons or touch targets.
                Box(Modifier.matchParentSize().background(Brush.verticalGradient(
                    0f to Color.White.copy(alpha = 0f),
                    .15f to Color.White.copy(alpha = .18f),
                    .3f to Color.White.copy(alpha = .60f),
                    .45f to Color.White.copy(alpha = .85f),
                    .7f to Color.White.copy(alpha = .94f),
                    1f to Color.White.copy(alpha = .98f),
                )))
            Row(
                Modifier.padding(top = 64.dp).navigationBarsPadding().padding(horizontal = 22.dp, vertical = 12.dp)
                    .fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Ink).padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                listOf("Beranda", "Laporan", "Tabungan").forEach { label ->
                    TextButton(
                        onClick = { page = label }, modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        contentPadding = PaddingValues(0.dp),
                        shape = RoundedCornerShape(22.dp),
                        colors = ButtonDefaults.textButtonColors(
                            containerColor = if (page == label) Color.White else Color.Transparent,
                            contentColor = if (page == label) Ink else Color.White,
                        ),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            Glyph(when (label) { "Beranda" -> "home"; "Laporan" -> "chart"; else -> "savings" }, Modifier.size(21.dp).semantics { contentDescription = label }, if (page == label) Ink else Color(0xFFBBBBBB))
                            if (page == label) Text(label, fontSize = 11.sp, lineHeight = 14.sp)
                        }
                    }
                }
            }
            }
        },
    ) { padding ->
        Column(
            // Only the top inset clips the viewport; content scrolls behind the floating nav.
            Modifier.padding(top = padding.calculateTopPadding()).fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = if (page == "Laporan") 10.dp else 22.dp, end = if (page == "Laporan") 10.dp else 22.dp, top = 24.dp,
                    // The 64 dp haze is an overlay, not extra clearance below the last card.
                    bottom = (padding.calculateBottomPadding() - 64.dp).coerceAtLeast(0.dp) + 8.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(40.dp, 48.dp).background(Yellow, FlameShape), contentAlignment = Alignment.BottomCenter) {
                    Text("g", fontFamily = Nunito, fontWeight = FontWeight.ExtraBold, fontSize = 35.sp, lineHeight = 40.sp, color = Color.White)
                }
                Column(Modifier.weight(1f).padding(start = 10.dp)) {
                    Text("geldburn", fontFamily = Nunito, fontWeight = FontWeight.Bold, fontSize = 22.sp, letterSpacing = (-1).sp, lineHeight = 28.sp, color = if (page == "Laporan") Color.White else Ink)
                    Text("Halo, selamat sore.", fontSize = 10.sp, lineHeight = 15.sp, color = if (page == "Laporan") Color.White.copy(alpha = .85f) else Color(0xFF655764))
                }
                Box(
                    Modifier.size(58.dp).rotate(-4f)
                        .clip(RoundedCornerShape(topStart = 21.dp, topEnd = 25.dp, bottomEnd = 20.dp, bottomStart = 24.dp))
                        .background(if (page == "Laporan") Color(0xFFD9E1CD) else Purple)
                        .clickable(onClickLabel = "Buka profil dan pengaturan") { page = "Profil" },
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    Image(painterResource(R.drawable.joy_profile), contentDescription = "Profil dan pengaturan", modifier = Modifier.size(58.dp).offset(y = 2.dp))
                }
            }
            when (page) {
                "Beranda" -> {
                    Row(Modifier.fillMaxWidth().height(108.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("hari ini adalah", fontFamily = Manrope, fontSize = 25.sp, lineHeight = 28.sp, letterSpacing = (-0.9).sp)
                            Text("Harimu.", fontFamily = Nunito, fontWeight = FontWeight.ExtraBold, fontSize = 44.sp, lineHeight = 50.sp, letterSpacing = (-1.1).sp)
                        }
                        TodayCalendar()
                    }
                    Column(
                        Modifier.fillMaxWidth().rotate(2.5f).clip(RoundedCornerShape(28.dp))
                            .background(Purple).joyBackdrop("saldo").padding(horizontal = 26.dp, vertical = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("Saldo", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                            CardOrnament("saldo", Modifier.size(38.dp))
                            IconButton(onClick = { hidden = !hidden }) {
                                Glyph(if (hidden) "eye-closed" else "eye", Modifier.size(22.dp).semantics { contentDescription = if (hidden) "Tampilkan saldo" else "Sembunyikan saldo" }, Color.White)
                            }
                        }
                        Column {
                            Text(if (hidden) "••••••" else "Rp4.250.000", fontSize = 32.sp, lineHeight = 38.sp, letterSpacing = (-1.1).sp, fontFamily = Nunito, fontWeight = FontWeight.ExtraBold, color = Color.White)
                        }
                        val visibleTotals = dailyPreviewTotals.filter { it.second > 0 }
                        if (visibleTotals.isNotEmpty()) {
                            HorizontalDivider(Modifier.padding(top = 10.dp), color = Color.White.copy(alpha = .3f))
                            Text("Hari ini · contoh", color = Color.White.copy(alpha = .85f), fontSize = 11.sp)
                            visibleTotals.forEach { (label, total) ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(label, color = Color.White, fontSize = 12.sp, modifier = Modifier.weight(1f))
                                    Text(if (hidden) "••••" else "${if (label == "Total pengeluaran") "−" else "+"}Rp${java.text.NumberFormat.getIntegerInstance(id).format(total)}", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(if (income) "Catat pemasukan" else "Catat pengeluaran", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            FilledTonalButton(onClick = { income = !income }, contentPadding = PaddingValues(12.dp), border = androidx.compose.foundation.BorderStroke(1.dp, if (income) Color(0xFF708565) else Color(0xFFB87570)), colors = ButtonDefaults.filledTonalButtonColors(containerColor = if (income) Color(0xFFD9E1CD) else Color(0xFFF0D4CB), contentColor = if (income) Color(0xFF36502F) else Color(0xFF883F3C))) {
                                Text(if (income) "Masuk ⇄" else "Keluar ⇄", fontSize = 12.sp)
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(bottom = 8.dp)) {
                            items(if (income) incomeCategories else expenseCategories) { category ->
                                Column(
                                    Modifier.width(74.dp).clip(RoundedCornerShape(18.dp)).clickable { selected = category }.padding(vertical = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(Modifier.size(56.dp).background(Color(0xFFE7DFC3), RoundedCornerShape(18.dp)), contentAlignment = Alignment.Center) {
                                        Glyph(if (category == "Lainnya") { if (income) "income-other" else "expense-other" } else category, Modifier.size(24.dp))
                                    }
                                    Text(category, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                    FlowCardStack(hidden)
                }
                "Laporan" -> ReportLanding()
                "Profil" -> {
                    Text("Profil & pengaturan", style = MaterialTheme.typography.titleLarge)
                    Text("Geldburn di perangkat ini", style = MaterialTheme.typography.titleMedium)
                    Text("Tanpa akun atau login. Data tampilan saat ini masih berupa contoh.", fontSize = 13.sp)
                    Text("Pengaturan belum tersedia pada tahap pratinjau tampilan ini.", fontSize = 13.sp)
                    TextButton(onClick = { page = "Beranda" }) { Text("Kembali ke beranda") }
                }
                "Tabungan" -> SavingsScreen()
                else -> Unit
            }
        }
    }
    selected?.let { category ->
        ModalBottomSheet(onDismissRequest = { selected = null }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), dragHandle = null, containerColor = Paper) {
            var amount by rememberSaveable(category) { mutableStateOf("") }
            var note by rememberSaveable(category) { mutableStateOf("") }
            var transactionDate by rememberSaveable(category) { mutableStateOf(LocalDate.now().toString()) }
            val context = LocalContext.current
            val date = LocalDate.parse(transactionDate)
            val typeColor = if (income) Color(0xFF36502F) else Color(0xFF883F3C)
            val typeBackground = if (income) Color(0xFFD9E1CD) else Color(0xFFF0D4CB)
            Column(Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(category, style = MaterialTheme.typography.titleLarge)
                        Text(if (income) "Pemasukan" else "Pengeluaran", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = typeColor,
                            modifier = Modifier.background(typeBackground, RoundedCornerShape(50)).border(1.dp, typeColor.copy(alpha = .65f), RoundedCornerShape(50)).padding(horizontal = 12.dp, vertical = 5.dp))
                    }
                    IconButton(onClick = {
                        android.app.DatePickerDialog(context, { _, year, month, day ->
                            transactionDate = LocalDate.of(year, month + 1, day).toString()
                        }, date.year, date.monthValue - 1, date.dayOfMonth).show()
                    }) {
                        Glyph("calendar", Modifier.size(24.dp).semantics { contentDescription = "Ubah tanggal transaksi" })
                    }
                    Spacer(Modifier.width(8.dp))
                    IconButton(onClick = { selected = null }) {
                        Text("×", fontSize = 28.sp, modifier = Modifier.semantics { contentDescription = "Tutup form" })
                    }
                }
                Text(date.format(java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy", id)), fontSize = 12.sp, color = Ink.copy(alpha = .75f))
                HorizontalDivider(color = Ink.copy(alpha = .16f))
                Text("Nominal", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                OutlinedTextField(amount, { value -> if (value.all(Char::isDigit) && value.length <= 12) amount = value }, prefix = { Text("Rp", fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }, placeholder = { Text("0", fontSize = 14.sp) }, textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.sp), shape = RoundedCornerShape(15.dp), colors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = Color(0xFFFFFDF4), focusedContainerColor = Color(0xFFFFFDF4)), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Nominal Rupiah" })
                Text("Catatan", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                OutlinedTextField(note, { note = it.take(500) }, placeholder = { Text("Contoh: kopi sore") }, shape = RoundedCornerShape(15.dp), colors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = Color(0xFFFFFDF4), focusedContainerColor = Color(0xFFFFFDF4)), modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Catatan" })
                HorizontalDivider(color = Ink.copy(alpha = .12f))
                Text("Riwayat bulan ini", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                // Explicit UI fixtures, not a persisted or date-filtered ledger.
                val previous = when (category) {
                    "Makan" -> listOf(35000L to "Kopi sore", 25000L to "Makan siang")
                    "Transport" -> listOf(24000L to "Ojek pulang")
                    "Belanja" -> listOf(150000L to "Belanja kebutuhan")
                    "Gaji" -> listOf(4500000L to "Gaji bulanan")
                    else -> emptyList()
                }
                if (previous.isEmpty()) {
                    Text("Belum ada contoh transaksi kategori ini.", fontSize = 12.sp, color = Ink.copy(alpha = .65f))
                } else {
                    Text("Data contoh · ketuk untuk mengisi", fontSize = 11.sp, color = Ink.copy(alpha = .65f))
                    Column(Modifier.fillMaxWidth().heightIn(max = 116.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    previous.forEach { (oldAmount, oldNote) ->
                        Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFFE4D8EF))
                            .clickable(onClickLabel = "Gunakan transaksi $oldNote") { amount = oldAmount.toString(); note = oldNote }
                            .padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Glyph("history", Modifier.size(19.dp), Color(0xFF674A79))
                            Spacer(Modifier.width(10.dp))
                            Text(oldNote, fontSize = 12.sp, modifier = Modifier.weight(1f))
                            Spacer(Modifier.width(8.dp))
                            Text("${if (income) "+" else "−"}Rp${java.text.NumberFormat.getIntegerInstance(id).format(oldAmount)}", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                }
                Text("Pratinjau · transaksi belum disimpan.", fontSize = 11.sp)
                Button(onClick = { selected = null; notice = true }, enabled = (amount.toLongOrNull() ?: 0) > 0, modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp), colors = ButtonDefaults.buttonColors(containerColor = Ink, contentColor = Paper), shape = RoundedCornerShape(24.dp)) { Text("Simpan transaksi") }
            }
        }
    }
    if (notice) AlertDialog(
        onDismissRequest = { notice = false }, title = { Text("Pratinjau selesai") },
        text = { Text("Belum ada transaksi yang disimpan. Kita sedang menguji tampilan dan alur form.") },
        confirmButton = { TextButton(onClick = { notice = false }) { Text("Mengerti") } },
    )
}

// Drawn inside each card's existing clip, behind all text and controls.
internal fun Modifier.cardBackdrop(kind: String): Modifier = drawBehind {
    val w = size.width
    val h = size.height
    val unit = 1.dp.toPx()
    when (kind) {
        "categories" -> {
            val tint = Color(0xFF8C4C43).copy(alpha = .15f)
            repeat(4) { row ->
                repeat(5) { col ->
                    val x = w * (.08f + col * .22f)
                    val y = h * (.12f + row * .25f)
                    if ((row + col) % 2 == 0) {
                        drawCircle(tint, 11 * unit, Offset(x, y), style = Stroke(1.6f * unit))
                        drawCircle(tint, 5 * unit, Offset(x, y), style = Stroke(1.2f * unit))
                    } else {
                        val sparkle = Path().apply {
                            moveTo(x, y - 8 * unit); lineTo(x + 3 * unit, y - 2 * unit)
                            lineTo(x + 9 * unit, y); lineTo(x + 3 * unit, y + 3 * unit)
                            lineTo(x, y + 9 * unit); lineTo(x - 3 * unit, y + 3 * unit)
                            lineTo(x - 8 * unit, y); lineTo(x - 3 * unit, y - 2 * unit); close()
                        }
                        drawPath(sparkle, tint, style = Stroke(1.3f * unit))
                    }
                }
            }
            repeat(2) { index ->
                val y = h * (.38f + index * .4f)
                val curl = Path().apply {
                    moveTo(-10 * unit, y)
                    cubicTo(w * .25f, y - h * .3f, w * .5f, y + h * .3f, w * .7f, y)
                    cubicTo(w * .85f, y - h * .15f, w * .95f, y + h * .1f, w * 1.1f, y)
                }
                drawPath(curl, tint, style = Stroke(2 * unit, cap = StrokeCap.Round))
            }
        }
        "heatmap" -> {
            // Small calendar-like confetti along the edges, away from the data grid.
            val tint = Color(0xFFB7A86D).copy(alpha = .18f)
            repeat(3) { index ->
                drawRoundRect(tint, topLeft = Offset(w - (26 + index * 19) * unit, h - (8 + index % 2 * 6) * unit),
                    size = androidx.compose.ui.geometry.Size(12 * unit, 12 * unit),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(3 * unit), style = Stroke(1.5f * unit))
            }
            drawCircle(tint, 25 * unit, Offset(-7 * unit, 12 * unit), style = Stroke(2 * unit))
            drawCircle(tint, 34 * unit, Offset(-7 * unit, 12 * unit), style = Stroke(1.2f * unit))
            val ribbon = Path().apply {
                moveTo(w * .35f, -4 * unit)
                cubicTo(w * .4f, 13 * unit, w * .47f, -12 * unit, w * .53f, 5 * unit)
            }
            drawPath(ribbon, tint, style = Stroke(2 * unit, cap = StrokeCap.Round))
            // A quiet pattern across the center, still behind the opaque heatmap cells.
            repeat(3) { row ->
                repeat(5) { col ->
                    val x = w * (.15f + col * .18f)
                    val y = h * (.28f + row * .25f)
                    when ((row + col) % 3) {
                        0 -> drawCircle(tint, 7 * unit, Offset(x, y), style = Stroke(1.4f * unit))
                        1 -> drawRoundRect(tint, topLeft = Offset(x - 5 * unit, y - 5 * unit),
                            size = androidx.compose.ui.geometry.Size(10 * unit, 10 * unit),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(3 * unit), style = Stroke(1.4f * unit))
                        else -> {
                            drawLine(tint, Offset(x - 5 * unit, y), Offset(x + 5 * unit, y), strokeWidth = 1.5f * unit, cap = StrokeCap.Round)
                            drawLine(tint, Offset(x, y - 5 * unit), Offset(x, y + 5 * unit), strokeWidth = 1.5f * unit, cap = StrokeCap.Round)
                        }
                    }
                }
            }
            val centerWave = Path().apply {
                moveTo(w * .08f, h * .65f)
                cubicTo(w * .3f, h * .3f, w * .5f, h * .95f, w * .72f, h * .56f)
                cubicTo(w * .82f, h * .38f, w * .9f, h * .48f, w * 1.03f, h * .33f)
            }
            drawPath(centerWave, tint, style = Stroke(1.5f * unit, cap = StrokeCap.Round))
        }
        "summary" -> {
            repeat(3) { index ->
                val y = h * (.13f + index * .14f)
                val wave = Path().apply {
                    moveTo(w * .68f, y)
                    cubicTo(w * .8f, y - h * .16f, w * .94f, y + h * .2f, w * 1.12f, y)
                }
                drawPath(wave, Color(0xFFBCE1DC).copy(alpha = .22f), style = Stroke(2f * unit, cap = StrokeCap.Round))
            }
            drawCircle(Color(0xFFBCE1DC).copy(alpha = .08f), w * .2f, Offset(w * .03f, h * 1.08f))
        }
        "saldo" -> {
            val tint = Color(0xFFFFE7B4).copy(alpha = .16f)
            for (radius in listOf(.23f, .32f, .41f)) {
                drawCircle(tint, w * radius, Offset(w * 1.08f, h * .18f), style = Stroke(1.5f * unit))
            }
            drawCircle(Color.White.copy(alpha = .06f), w * .23f, Offset(-w * .06f, h * 1.08f))
        }
        "expense" -> {
            val tint = Color(0xFF985928).copy(alpha = .13f)
            repeat(3) { i ->
                val x = w * (.86f + i * .07f)
                val p = Path().apply {
                    moveTo(x, -h * .08f)
                    cubicTo(x - w * .3f, h * .18f, x + w * .18f, h * .28f, x, h * .48f)
                    cubicTo(x - w * .2f, h * .7f, x + w * .14f, h * .8f, x - w * .05f, h * 1.08f)
                }
                drawPath(p, tint, style = Stroke(1.5f * unit, cap = StrokeCap.Round))
            }
            drawCircle(Color.White.copy(alpha = .12f), w * .19f, Offset(0f, h))
        }
        "income" -> {
            val tint = Color(0xFF52664B).copy(alpha = .1f)
            val stem = Path().apply {
                moveTo(w * 1.03f, h * .92f)
                cubicTo(w * .7f, h * .65f, w * .95f, h * .33f, w * .9f, -h * .08f)
            }
            drawPath(stem, tint, style = Stroke(2f * unit))
            repeat(3) { i ->
                val y = h * (.12f + i * .25f)
                val leaf = Path().apply {
                    moveTo(w * .9f, y + h * .18f)
                    cubicTo(w * .67f, y + h * .17f, w * .67f, y, w * .7f, y - h * .02f)
                    cubicTo(w * .87f, y, w * .94f, y + h * .09f, w * .9f, y + h * .18f)
                    close()
                    moveTo(w * .9f, y + h * .16f)
                    cubicTo(w * .93f, y - h * .02f, w * 1.08f, y - h * .04f, w * 1.12f, y)
                    cubicTo(w * 1.1f, y + h * .16f, w, y + h * .19f, w * .9f, y + h * .16f)
                    close()
                }
                drawPath(leaf, tint)
            }
        }
    }
}

// Decorative drawings only: no click target or accessibility announcement.
@Composable
internal fun CardOrnament(kind: String, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val s = size.minDimension / 48f
        val ink = if (kind == "saldo") Color(0xFFFFE69B) else Ink.copy(alpha = .8f)
        fun stroke(vararg points: Pair<Float, Float>) {
            val p = Path().apply {
                moveTo(points.first().first * s, points.first().second * s)
                points.drop(1).forEach { (x, y) -> lineTo(x * s, y * s) }
            }
            drawPath(p, ink, style = Stroke(1.6f * s, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
        }
        when (kind) {
            "summary" -> {
                val tint = Color(0xFFDAE9BA)
                val arrows = Path().apply {
                    moveTo(7*s,17*s); cubicTo(15*s,7*s,29*s,7*s,38*s,16*s)
                    moveTo(38*s,8*s); lineTo(38*s,16*s); lineTo(30*s,16*s)
                    moveTo(41*s,31*s); cubicTo(32*s,41*s,18*s,41*s,9*s,32*s)
                    moveTo(9*s,40*s); lineTo(9*s,32*s); lineTo(17*s,32*s)
                }
                drawPath(arrows, tint, style = Stroke(2f*s, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
            }
            "saldo" -> {
                val p = Path().apply {
                    moveTo(22*s,5*s); quadraticTo(23*s,22*s,36*s,24*s)
                    quadraticTo(23*s,26*s,22*s,42*s); quadraticTo(20*s,27*s,8*s,24*s)
                    quadraticTo(20*s,22*s,22*s,5*s); close()
                }
                drawPath(p, ink)
                stroke(37f to 5f,37f to 13f); stroke(33f to 9f,41f to 9f)
                drawCircle(ink, 1.5f*s, Offset(8*s,39*s))
            }
            "expense" -> {
                val p = Path().apply {
                    moveTo(6*s,34*s); cubicTo(25*s,43*s,33*s,23*s,21*s,22*s)
                    cubicTo(8*s,21*s,21*s,5*s,40*s,12*s)
                }
                drawPath(p, ink, style = Stroke(1.8f*s, cap = StrokeCap.Round))
                stroke(34f to 5f,41f to 12f,34f to 18f)
                stroke(8f to 13f,11f to 9f); stroke(5f to 23f,2f to 22f)
                drawCircle(ink, 1.5f*s, Offset(39*s,36*s))
            }
            else -> {
                stroke(24f to 40f,24f to 20f)
                val leaves = Path().apply {
                    moveTo(24*s,29*s); cubicTo(9*s,31*s,7*s,19*s,8*s,16*s)
                    cubicTo(19*s,15*s,25*s,21*s,24*s,29*s); close()
                    moveTo(24*s,23*s); cubicTo(22*s,11*s,32*s,6*s,40*s,8*s)
                    cubicTo(40*s,19*s,33*s,24*s,24*s,23*s); close()
                }
                drawPath(leaves, Color(0xFF708565))
                drawPath(leaves, ink, style = Stroke(1.4f*s))
                stroke(16f to 23f,24f to 29f); stroke(24f to 23f,33f to 14f)
                stroke(16f to 41f,32f to 41f)
                drawCircle(ink, 1.4f*s, Offset(10*s,7*s))
            }
        }
    }
}

@Composable
private fun FlowCardStack(hidden: Boolean) {
    var incomeInFront by rememberSaveable { mutableStateOf(false) }
    Column {
        Box(Modifier.fillMaxWidth().padding(horizontal = 6.dp)) {
            listOf(false, true).forEach { isIncome ->
                val front = isIncome == incomeInFront
                val angle by animateFloatAsState(if (front) -2f else 3.5f, tween(320), label = "card tilt")
                val shift by animateFloatAsState(if (front) 30f else 0f, tween(320), label = "card offset")
                val scale by animateFloatAsState(if (front) 1f else .97f, tween(320), label = "card scale")
                val rows = if (isIncome) listOf("Gaji" to 4500000L, "Bonus" to 350000L, "Hadiah" to 150000L)
                    else listOf("Makan" to 450000L, "Transport" to 200000L, "Belanja" to 600000L)
                val total = rows.sumOf { it.second }
                Column(
                    Modifier.fillMaxWidth().zIndex(if (front) 1f else 0f)
                        .graphicsLayer { rotationZ = angle; translationY = shift.dp.toPx(); scaleX = scale; scaleY = scale }
                        .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 38.dp, bottomEnd = 24.dp, bottomStart = 34.dp))
                        .background(if (isIncome) Color(0xFFD9E1CD) else Yellow)
                        .joyBackdrop(if (isIncome) "income" else "expense")
                        .clickable(onClickLabel = if (front) "Tampilkan kartu ${if (isIncome) "arus keluar" else "arus masuk"}" else "Bawa kartu ke depan") { incomeInFront = if (front) !incomeInFront else isIncome }
                        .padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(if (isIncome) "Arus masuk" else "Arus keluar", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                        CardOrnament(if (isIncome) "income" else "expense", Modifier.size(44.dp))
                    }
                    Text("Bulanan · Jun 2026", fontSize = 11.sp)
                    Text(if (hidden) "••••••" else "${if (isIncome) "+" else "−"}Rp${java.text.NumberFormat.getIntegerInstance(id).format(total)}", fontFamily = Nunito, fontWeight = FontWeight.ExtraBold, fontSize = 27.sp)
                    rows.forEach { (category, amount) ->
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(category, fontSize = 12.sp)
                                Text(if (hidden) "••••" else "${if (isIncome) "+" else "−"}Rp${java.text.NumberFormat.getIntegerInstance(id).format(amount)}", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            // Hide proportions too while privacy is enabled.
                            Box(Modifier.fillMaxWidth().height(9.dp).clip(RoundedCornerShape(5.dp)).background(Color.White.copy(alpha = .45f))) {
                                if (!hidden) Box(Modifier.fillMaxWidth(amount.toFloat() / total).fillMaxHeight().background(if (isIncome) Color(0xFF52664B) else Ink, RoundedCornerShape(5.dp)))
                            }
                        }
                    }
                }
            }
        }
        // Reserve only the front card's animated 30 dp offset plus its tilted edge.
        Spacer(Modifier.height(36.dp))
    }
}

@Composable
private fun Amount(label: String, amount: String) {
    Column { Text(label, fontSize = 12.sp); Text(amount, fontFamily = Nunito, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, letterSpacing = (-0.5).sp) }
}

@Composable
private fun TodayCalendar() {
    val today = LocalDate.now()
    Box(Modifier.padding(end = 5.dp).rotate(5f)) {
    Box(Modifier.offset(x = 3.dp, y = 5.dp).matchParentSize().background(Color(0xFFDFCFEC), RoundedCornerShape(14.dp)))
    Column(
        Modifier.width(94.dp).border(1.5.dp, Ink, RoundedCornerShape(14.dp))
            .padding(1.5.dp).clip(RoundedCornerShape(12.5.dp)).background(Color(0xFFFFFDF4)),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.fillMaxWidth().background(Yellow).padding(vertical = 5.dp), contentAlignment = Alignment.Center) {
            Text(today.format(DateTimeFormatter.ofPattern("EEEE", id)), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
        }
        Text(today.dayOfMonth.toString(), fontSize = 36.sp, lineHeight = 42.sp, fontFamily = Nunito, fontWeight = FontWeight.ExtraBold)
        Text(today.format(DateTimeFormatter.ofPattern("MMM yyyy", id)), fontSize = 10.sp, modifier = Modifier.padding(bottom = 7.dp))
    }
    listOf(20.dp, 67.dp).forEach { left ->
        Box(Modifier.offset(x = left, y = (-7).dp).size(7.dp, 16.dp).background(Color(0xFFFFFDF4), RoundedCornerShape(5.dp)).border(1.5.dp, Ink, RoundedCornerShape(5.dp)))
    }
    }
}

@Composable
private fun ReportLanding() {
    var showCharts by rememberSaveable { mutableStateOf(false) }
    var rangeMenu by remember { mutableStateOf(false) }
    var rangeType by rememberSaveable { mutableStateOf("Bulanan") }
    var exportNotice by remember { mutableStateOf(false) }
    var historyMenu by remember { mutableStateOf(false) }
    var chartOffset by rememberSaveable(rangeType) { mutableStateOf(0) }
    val today = LocalDate.now()
    val month = java.time.YearMonth.from(today)
    val dateFormat = DateTimeFormatter.ofPattern("d MMM yyyy", id)
    val range = when (rangeType) {
        "Harian" -> today.format(dateFormat)
        "Mingguan" -> {
            val start = today.minusDays((today.dayOfWeek.value - 1).toLong())
            "${start.format(dateFormat)} – ${start.plusDays(6).format(dateFormat)}"
        }
        "Bulanan" -> "1–${month.lengthOfMonth()} ${today.format(DateTimeFormatter.ofPattern("MMM yyyy", id))}"
        "Periode" -> "Jadwal periode belum diatur"
        else -> "Pemilihan tanggal belum tersedia"
    }
    if (exportNotice) AlertDialog(
        onDismissRequest = { exportNotice = false }, title = { Text("Ekspor Excel") },
        text = { Text("Ekspor belum tersedia pada pratinjau ini. Belum ada file yang dibuat.") },
        confirmButton = { TextButton(onClick = { exportNotice = false }) { Text("Mengerti") } },
    )
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box {
                FilledTonalIconButton(onClick = { rangeMenu = true }, modifier = Modifier.size(48.dp), colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = Yellow, contentColor = Ink)) {
                    Glyph("calendar", Modifier.size(22.dp).semantics { contentDescription = "Ubah rentang laporan" })
                }
                DropdownMenu(
                    expanded = rangeMenu, onDismissRequest = { rangeMenu = false },
                    offset = androidx.compose.ui.unit.DpOffset(0.dp, 10.dp),
                    modifier = Modifier.width(204.dp).rotate(-2f),
                    shape = RoundedCornerShape(22.dp), containerColor = Yellow,
                    tonalElevation = 0.dp, shadowElevation = 4.dp,
                ) {
                    listOf("Harian", "Mingguan", "Bulanan", "Periode", "Rentang khusus").forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option, color = Ink, fontSize = 14.sp, fontWeight = if (option == rangeType) FontWeight.ExtraBold else FontWeight.SemiBold) },
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp).clip(RoundedCornerShape(14.dp))
                                .background(if (option == rangeType) Color.White.copy(alpha = .4f) else Color.Transparent),
                            trailingIcon = { if (option == rangeType) Text("✓", color = Ink, fontWeight = FontWeight.Bold) },
                            onClick = { rangeType = option; rangeMenu = false },
                        )
                    }
                }
            }
        Row(
            Modifier.weight(1f).selectableGroup().clip(RoundedCornerShape(24.dp))
                .background(Color(0xFFE4D8EF)).padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            listOf(false, true).forEach { charts ->
                val active = showCharts == charts
                val tabScale = remember { Animatable(1f) }
                var tabReady by remember { mutableStateOf(false) }
                LaunchedEffect(active) {
                    if (tabReady && active) {
                        tabScale.snapTo(.92f)
                        tabScale.animateTo(1f, spring(dampingRatio = .55f, stiffness = 450f))
                    }
                    tabReady = true
                }
                Row(
                    Modifier.weight(1f).graphicsLayer { scaleX = tabScale.value; scaleY = tabScale.value }.clip(RoundedCornerShape(19.dp))
                        .background(if (active) Ink else Color.Transparent)
                        .selectable(selected = active, role = Role.Tab, onClick = { showCharts = charts })
                        .heightIn(min = 48.dp).padding(horizontal = 4.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(if (charts) "Grafik" else "Transaksi", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (active) Paper else Ink)
                }
            }
        }
            Box {
                FilledTonalIconButton(onClick = { if (showCharts) historyMenu = true else exportNotice = true }, modifier = Modifier.size(48.dp), colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = if (showCharts) Yellow else Color(0xFFD9E1CD), contentColor = Ink)) {
                    Glyph(if (showCharts) "range-list" else "excel-export", Modifier.size(23.dp).semantics {
                        contentDescription = if (showCharts) "Pilih $rangeType sebelumnya" else "Ekspor laporan ke Excel"
                    })
                }
                DropdownMenu(expanded = historyMenu && showCharts, onDismissRequest = { historyMenu = false },
                    offset = androidx.compose.ui.unit.DpOffset(0.dp, 10.dp),
                    modifier = Modifier.width(240.dp).heightIn(max = 360.dp), shape = RoundedCornerShape(22.dp),
                    containerColor = Yellow) {
                    if (rangeType == "Periode" || rangeType == "Rentang khusus") {
                        DropdownMenuItem(text = { Text(if (rangeType == "Periode") "Jadwal periode belum diatur" else "Rentang khusus belum tersedia", fontSize = 13.sp) }, onClick = { historyMenu = false })
                    } else {
                        repeat(if (rangeType == "Harian") 31 else 12) { offset ->
                            val date = when (rangeType) {
                                "Harian" -> today.minusDays(offset.toLong())
                                "Mingguan" -> today.minusDays((today.dayOfWeek.value - 1).toLong()).minusWeeks(offset.toLong())
                                else -> today.withDayOfMonth(1).minusMonths(offset.toLong())
                            }
                            val label = when (rangeType) {
                                "Harian" -> date.format(dateFormat)
                                "Mingguan" -> "${date.format(DateTimeFormatter.ofPattern("d MMM", id))} – ${date.plusDays(6).format(dateFormat)}"
                                else -> date.format(DateTimeFormatter.ofPattern("MMMM yyyy", id)).replaceFirstChar { it.titlecase(id) }
                            }
                            DropdownMenuItem(text = { Text(label, fontSize = 13.sp, fontWeight = if (chartOffset == offset) FontWeight.ExtraBold else FontWeight.Normal) },
                                trailingIcon = { if (chartOffset == offset) Text("✓") },
                                onClick = { chartOffset = offset; historyMenu = false })
                        }
                    }
                }
            }
        }
        AnimatedContent(targetState = showCharts, transitionSpec = {
            val direction = if (targetState) 1 else -1
            (slideInHorizontally(tween(380)) { direction * it / 5 } + fadeIn(tween(300))) togetherWith
                (slideOutHorizontally(tween(380)) { -direction * it / 5 } + fadeOut(tween(220)))
        }, label = "Report mode transition") { charts ->
        if (!charts) {
            ReportTransactions(rangeType)
        } else {
            ReportCharts(rangeType, chartOffset)
        }
        }
    }
}

@Composable
private fun ReportTransactions(rangeType: String) {
    var transactionFilter by rememberSaveable { mutableStateOf("Semua") }
    val filterScale = remember { Animatable(1f) }
    var filterReady by remember { mutableStateOf(false) }
    LaunchedEffect(transactionFilter) {
        if (filterReady) {
            filterScale.snapTo(.92f)
            filterScale.animateTo(1f, spring(dampingRatio = .55f, stiffness = 450f))
        }
        filterReady = true
    }
    val today = LocalDate.now()
    // Relative-date fixtures for the linked calendar/list interaction, not ledger data.
    val dates = remember(today) { (0..20).map { today.minusDays(it.toLong()) } }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val activeIndex by remember { derivedStateOf { listState.firstVisibleItemIndex.coerceIn(dates.indices) } }
    val activeDate = dates[activeIndex]
    val blue = Color(0xFF7E9FC7)
    val heading = when (rangeType) {
        "Mingguan" -> "M${(activeDate.dayOfMonth - 1) / 7 + 1} ${activeDate.format(DateTimeFormatter.ofPattern("MMMM", id))}"
        "Periode" -> "Periode 1"
        "Harian" -> activeDate.format(DateTimeFormatter.ofPattern("d MMMM", id))
        "Rentang khusus" -> "Rentang pilihan"
        else -> activeDate.format(DateTimeFormatter.ofPattern("MMMM", id)).replaceFirstChar { it.titlecase(id) }
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(heading, modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            fontFamily = Nunito, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
        AnimatedContent(targetState = activeDate, transitionSpec = {
            val direction = if (targetState.isBefore(initialState)) -1 else 1
            (slideInHorizontally(spring(dampingRatio = .85f, stiffness = 180f)) { direction * it / 2 } + fadeIn(tween(340))) togetherWith
                (slideOutHorizontally(tween(420)) { -direction * it / 2 } + fadeOut(tween(300)))
        }, label = "Calendar slide") { displayedDate ->
        Row(Modifier.fillMaxWidth().height(132.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf(-1, 0, 1).forEach { offset ->
                val date = displayedDate.plusDays(offset.toLong())
                val main = offset == 0
                Column(Modifier.weight(1f).graphicsLayer {
                    alpha = if (main) 1f else .48f
                    scaleX = if (main) 1f else .9f
                    scaleY = if (main) 1f else .9f
                    // Keep the offset shadow outside the layer bounds from being clipped by alpha.
                    compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.ModulateAlpha
                    rotationZ = if (main) 5f else if (offset > 0) -6f else 7f
                }
                    .drawBehind {
                        // Compensate for the card rotation so the light stays at screen top-left.
                        val angle = Math.toRadians((if (main) 5.0 else if (offset > 0) -6.0 else 7.0))
                        val dx = 5.dp.toPx()
                        val dy = 8.dp.toPx()
                        val shadowOffset = Offset(
                            (dx * kotlin.math.cos(angle) + dy * kotlin.math.sin(angle)).toFloat(),
                            (-dx * kotlin.math.sin(angle) + dy * kotlin.math.cos(angle)).toFloat(),
                        )
                        drawRoundRect(Color(0xFF63477E), topLeft = shadowOffset, size = size,
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(18.dp.toPx()))
                    }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFFFFFDF4)).border(1.5.dp, Ink, RoundedCornerShape(18.dp))
                        .clickable(enabled = date in dates, onClickLabel = "Lihat transaksi tanggal ${date.dayOfMonth}") {
                            scope.launch { listState.animateScrollToItem(dates.indexOf(date)) }
                        }, horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(date.format(DateTimeFormatter.ofPattern("EEE", id)), fontSize = 12.sp, fontWeight = FontWeight.Bold,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().background(if (main) Yellow else blue).padding(vertical = 7.dp))
                        Text(date.dayOfMonth.toString(), fontFamily = Nunito, fontSize = 36.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 3.dp, bottom = 2.dp))
                        Box(Modifier.width(44.dp).height(4.dp).background(if (main) Yellow else blue, RoundedCornerShape(2.dp)))
                        Spacer(Modifier.height(10.dp))
                    }
                }
            }
        }
        }
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(Paper).padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 18.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text("Histori", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
        FilledTonalButton(
            modifier = Modifier.graphicsLayer { scaleX = filterScale.value; scaleY = filterScale.value },
            onClick = {
                transactionFilter = when (transactionFilter) { "Semua" -> "Keluar"; "Keluar" -> "Masuk"; else -> "Semua" }
            },
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = when (transactionFilter) { "Keluar" -> Color(0xFFF0D4CB); "Masuk" -> Color(0xFFD9E1CD); else -> Yellow },
                contentColor = when (transactionFilter) { "Keluar" -> Color(0xFF883F3C); "Masuk" -> Color(0xFF36502F); else -> Ink },
            ),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        ) { Text("$transactionFilter ⇄", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
        }
        LazyColumn(state = listState, modifier = Modifier.fillMaxWidth().height(360.dp).drawWithContent {
            drawContent()
            // Blend the list into the fixed header instead of a hard cut at its edge.
            val fadeHeight = 8.dp.toPx()
            drawRect(Brush.verticalGradient(listOf(Paper, Paper.copy(alpha = 0f)), endY = fadeHeight), size = androidx.compose.ui.geometry.Size(size.width, fadeHeight))
        }, verticalArrangement = Arrangement.spacedBy(18.dp), contentPadding = PaddingValues(bottom = 120.dp)) {
            items(dates, key = { it.toString() }) { date ->
                val current = date == activeDate
                val markerColor by animateColorAsState(if (current) Yellow else blue, tween(280), label = "Active transaction day")
                Row(Modifier.animateItem().fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.width(4.dp).fillMaxHeight().background(markerColor, RoundedCornerShape(2.dp)))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(if (date == today) "Hari ini" else date.format(DateTimeFormatter.ofPattern("d MMMM yyyy", id)), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        listOf(Triple("Makan siang", "Makan", "−Rp25.000"), Triple("Perjalanan pulang", "Transport", "−Rp24.000"), Triple("Bonus pekerjaan", "Bonus", "+Rp100.000"))
                            .filter { (_, _, amount) -> transactionFilter == "Semua" || amount.startsWith(if (transactionFilter == "Masuk") "+" else "−") }
                            .forEach { (note, category, amount) ->
                            val incoming = amount.startsWith("+")
                            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(if (incoming) Color(0xFFD9E1CD) else Color(0xFFF0D4CB)).padding(horizontal = 10.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Box(Modifier.size(38.dp).background(if (incoming) Color(0xFFC0D0AF) else Color(0xFFE8B7AC), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                                    Glyph(category, Modifier.size(20.dp), if (incoming) Color(0xFF36502F) else Color(0xFF883F3C))
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(note, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    Text(category, fontSize = 11.sp, color = Ink.copy(alpha = .65f))
                                }
                                Text(amount, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (incoming) Color(0xFF36502F) else Color(0xFF883F3C))
                            }
                        }
                    }
                    Box(Modifier.width(4.dp).fillMaxHeight().background(markerColor, RoundedCornerShape(2.dp)))
                }
            }
        }
    }
}

}

@Composable
private fun History() {
    var filter by rememberSaveable { mutableStateOf("Semua") }
    Text("Buku catatan Anda", fontSize = 12.sp, color = Color(0xFF6A635D))
    Text("Setiap transaksi,\nlebih jelas.", fontFamily = Nunito, fontSize = 40.sp, lineHeight = 45.sp, letterSpacing = (-1.6).sp)
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("Semua", "Keluar", "Masuk", "Transfer").forEach { label -> FilterChip(selected = filter == label, onClick = { filter = label }, label = { Text(label, fontSize = 12.sp) }, shape = RoundedCornerShape(22.dp), border = null, colors = FilterChipDefaults.filterChipColors(containerColor = Color(0xFFFFFDF4), selectedContainerColor = Yellow, selectedLabelColor = Ink)) }
    }
    val rows = listOf(Triple("Kopi sore", "−Rp35.000", "Keluar"), Triple("Ojek pulang", "−Rp24.000", "Keluar"), Triple("Ke Tabungan", "Rp500.000", "Transfer"), Triple("Gaji Juni", "+Rp5.000.000", "Masuk"))
    Column {
        rows.filter { filter == "Semua" || it.third == filter }.forEach { (title, amount, type) ->
            Row(Modifier.fillMaxWidth().padding(vertical = 15.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                Box(Modifier.size(42.dp).background(Color(0xFFFFFDF4), RoundedCornerShape(50)), contentAlignment = Alignment.Center) {
                    Glyph(when (title) { "Kopi sore" -> "coffee"; "Ojek pulang" -> "motorcycle"; "Ke Tabungan" -> "transfer"; else -> "payday" }, Modifier.size(21.dp))
                }
                Column(Modifier.weight(1f)) { Text(title, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp); Text("$type · Juni 2026", fontSize = 10.sp, color = Color(0xFF6A635D)) }
                Text(amount, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
            }
            HorizontalDivider(color = Ink.copy(alpha = .12f))
        }
    }
    Text("Daftar contoh untuk meninjau tampilan, bukan ledger lengkap.", fontSize = 12.sp)
}

/** Small locally drawn line-icon set; no extra icon dependency. */
@Composable
internal fun Glyph(name: String, modifier: Modifier = Modifier, color: Color = Ink) {
    Canvas(modifier) {
        val scale = size.width / 24f
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) = drawLine(color, Offset(x1 * scale, y1 * scale), Offset(x2 * scale, y2 * scale), strokeWidth = 1.7f * scale)
        fun rect(x: Float, y: Float, w: Float, h: Float) = drawRect(color, Offset(x*scale,y*scale), androidx.compose.ui.geometry.Size(w*scale,h*scale), style = Stroke(1.7f*scale))
        fun arc(x: Float, y: Float, w: Float, h: Float, start: Float, sweep: Float) = drawArc(color,start,sweep,false,Offset(x*scale,y*scale),androidx.compose.ui.geometry.Size(w*scale,h*scale),style=Stroke(1.7f*scale))
        fun circle(x: Float, y: Float, r: Float) = drawCircle(color,r*scale,Offset(x*scale,y*scale),style=Stroke(1.7f*scale))
        fun dot(x: Float, y: Float) = drawCircle(color,scale,Offset(x*scale,y*scale))
        fun outline(vararg points: Pair<Float, Float>) {
            val path = Path().apply {
                moveTo(points.first().first*scale, points.first().second*scale)
                points.drop(1).forEach { (x,y) -> lineTo(x*scale,y*scale) }
                close()
            }
            drawPath(path,color,style=Stroke(1.7f*scale))
        }
        when (name) {
            "settings-chevron" -> { line(9f,5f,16f,12f); line(16f,12f,9f,19f) }
            "appearance" -> {
                circle(12f,12f,4f)
                line(12f,2f,12f,4f); line(12f,20f,12f,22f)
                line(2f,12f,4f,12f); line(20f,12f,22f,12f)
                line(5f,5f,6.5f,6.5f); line(17.5f,17.5f,19f,19f)
                line(5f,19f,6.5f,17.5f); line(17.5f,6.5f,19f,5f)
            }
            "backup" -> {
                line(3f,15f,3f,21f); line(3f,21f,21f,21f); line(21f,21f,21f,15f)
                line(12f,16f,12f,3f); line(7f,8f,12f,3f); line(12f,3f,17f,8f)
            }
            "restore" -> {
                outline(5f to 2f,15f to 2f,20f to 7f,20f to 22f,5f to 22f)
                line(15f,2f,15f,7f); line(15f,7f,20f,7f)
                line(12f,10f,12f,18f); line(8f,14f,12f,18f); line(12f,18f,16f,14f)
            }
            "lock" -> {
                rect(5f,10f,14f,11f); arc(8f,2f,8f,12f,180f,180f)
                line(8f,8f,8f,10f); line(16f,8f,16f,10f); line(12f,14f,12f,17f)
            }
            "privacy" -> {
                outline(12f to 2f,21f to 6f,19f to 16f,12f to 22f,5f to 16f,3f to 6f)
                line(8f,12f,11f,15f); line(11f,15f,16f,9f)
            }
            "guide" -> {
                outline(2f to 4f,8f to 4f,12f to 6f,16f to 4f,22f to 4f,22f to 20f,16f to 20f,12f to 22f,8f to 20f,2f to 20f)
                line(12f,6f,12f,22f); line(5f,9f,8f,9f); line(16f,9f,19f,9f)
            }
            "license" -> {
                rect(4f,2f,16f,15f); line(7f,6f,17f,6f); line(7f,9f,14f,9f)
                circle(12f,15f,3f); line(10f,18f,9f,23f); line(9f,23f,12f,21f)
                line(12f,21f,15f,23f); line(15f,23f,14f,18f)
            }
            "info" -> { circle(12f,12f,9f); dot(12f,7f); line(12f,11f,12f,17f) }
            "delete" -> {
                line(3f,6f,21f,6f); line(9f,3f,15f,3f); line(9f,3f,9f,6f); line(15f,3f,15f,6f)
                outline(5f to 6f,7f to 22f,17f to 22f,19f to 6f)
                line(10f,10f,10f,18f); line(14f,10f,14f,18f)
            }
            "more-options" -> {
                dot(12f,5f); dot(12f,12f); dot(12f,19f)
            }
            "savings" -> {
                // Piggy bank silhouette: slot, ear, snout and two feet.
                val pig = Path().apply {
                    moveTo(5*scale,8*scale)
                    cubicTo(8*scale,5*scale,13*scale,5*scale,16*scale,7*scale)
                    lineTo(18*scale,4*scale); lineTo(19*scale,9*scale)
                    lineTo(22*scale,10*scale); lineTo(22*scale,15*scale)
                    lineTo(19*scale,16*scale); lineTo(18*scale,20*scale)
                    lineTo(15*scale,20*scale); lineTo(15*scale,18*scale)
                    lineTo(8*scale,18*scale); lineTo(8*scale,20*scale)
                    lineTo(5*scale,20*scale); lineTo(4*scale,16*scale)
                    cubicTo(2*scale,13*scale,2*scale,10*scale,5*scale,8*scale)
                    close()
                }
                drawPath(pig,color,style=Stroke(1.7f*scale))
                line(8f,9f,12f,9f); dot(18f,12f)
                line(3f,11f,1f,9f)
            }
            "range-list" -> {
                dot(4f,5f); dot(4f,12f); dot(4f,19f)
                line(9f,5f,21f,5f); line(9f,12f,21f,12f); line(9f,19f,16f,19f)
            }
            "excel-export" -> {
                // Spreadsheet grid and download arrow; no X/delete-like mark.
                line(3f,3f,20f,3f); line(3f,3f,3f,20f); line(3f,20f,11f,20f)
                line(20f,3f,20f,10f); line(3f,8f,20f,8f)
                line(3f,14f,11f,14f); line(9f,8f,9f,20f)
                line(18f,12f,18f,22f); line(14f,18f,18f,22f); line(18f,22f,22f,18f)
            }
            "calendar" -> {
                rect(3f,5f,18f,16f); line(3f,10f,21f,10f)
                line(8f,2f,8f,7f); line(16f,2f,16f,7f)
                dot(8f,14f); dot(12f,14f); dot(16f,14f); dot(8f,18f); dot(12f,18f)
            }
            "microphone" -> {
                arc(8f,2f,8f,8f,180f,180f); line(8f,6f,8f,11f); line(16f,6f,16f,11f)
                arc(8f,7f,8f,8f,0f,180f); arc(5f,5f,14f,14f,0f,180f)
                line(12f,19f,12f,22f); line(8f,22f,16f,22f)
            }
            "profile" -> { circle(12f,7f,4f); arc(4f,13f,16f,14f,180f,180f); line(4f,20f,20f,20f) }
            "home" -> { line(3f,11f,12f,3f); line(12f,3f,21f,11f); line(5f,10f,5f,21f); line(5f,21f,19f,21f); line(19f,21f,19f,10f); line(10f,21f,10f,14f); line(10f,14f,14f,14f); line(14f,14f,14f,21f) }
            "chart" -> { line(5f,20f,5f,12f); line(12f,20f,12f,4f); line(19f,20f,19f,8f) }
            "history" -> { drawCircle(color,9*scale,style=Stroke(1.7f*scale)); line(12f,6f,12f,12f); line(12f,12f,16f,14f) }
            "arrow" -> { line(5f,12f,19f,12f); line(13f,6f,19f,12f); line(19f,12f,13f,18f) }
            "Tagihan" -> {
                // Receipt with a serrated edge, rather than a wallet.
                outline(5f to 2f,19f to 2f,19f to 22f,16f to 20f,12f to 22f,8f to 20f,5f to 22f)
                line(8f,7f,16f,7f); line(8f,11f,16f,11f); line(8f,15f,13f,15f)
            }
            "plus" -> { line(12f, 5f, 12f, 19f); line(5f, 12f, 19f, 12f) }
            "eye-closed" -> { arc(2f,5f,20f,12f,0f,180f); line(4f,15f,2f,18f); line(8f,17f,7f,20f); line(16f,17f,17f,20f); line(20f,15f,22f,18f) }
            "eye" -> { drawOval(color, Offset(2 * scale, 6 * scale), androidx.compose.ui.geometry.Size(20 * scale, 12 * scale), style = Stroke(1.7f * scale)); drawCircle(color, 3 * scale, style = Stroke(1.7f * scale)) }
            "coffee" -> { line(4f, 8f, 17f, 8f); line(4f, 8f, 4f, 19f); line(4f, 19f, 17f, 19f); line(17f, 19f, 17f, 8f); line(7f, 3f, 7f, 5f); line(12f, 3f, 12f, 5f); drawArc(color, -90f, 180f, false, Offset(15 * scale, 9 * scale), androidx.compose.ui.geometry.Size(7 * scale, 7 * scale), style = Stroke(1.7f * scale)) }
            "Transport" -> {
                // Side-view car: distinct roof, hood, windows and two visible wheels.
                line(2f,17f,2f,12f); line(2f,12f,5f,11f)
                line(5f,11f,8f,6f); line(8f,6f,15f,6f); line(15f,6f,18f,11f)
                line(18f,11f,22f,12f); line(22f,12f,22f,17f)
                line(2f,17f,4f,17f); line(9f,17f,15f,17f); line(20f,17f,22f,17f)
                line(5f,11f,18f,11f); line(12f,6f,12f,11f)
                circle(6.5f,17f,2.5f); circle(17.5f,17f,2.5f)
            }
            "Makan" -> { line(4f,3f,4f,9f); line(7f,3f,7f,21f); line(10f,3f,10f,9f); line(4f,9f,10f,9f); line(18f,3f,18f,21f); line(18f,3f,15f,11f); line(15f,11f,18f,11f) }
            "Belanja" -> { rect(4f,7f,16f,14f); arc(8f,2f,8f,10f,180f,180f) }
            "Hiburan" -> { rect(3f,6f,18f,12f); line(7f,9f,7f,15f); line(4f,12f,10f,12f); dot(16f,10f); dot(18f,14f) }
            "expense-other" -> { rect(3f,3f,6f,6f); rect(15f,3f,6f,6f); rect(3f,15f,6f,6f); rect(15f,15f,6f,6f) }
            "Gaji" -> { rect(3f,8f,18f,12f); rect(8f,3f,8f,5f); line(3f,13f,21f,13f); line(10f,13f,10f,16f); line(10f,16f,14f,16f); line(14f,16f,14f,13f) }
            "Bonus" -> { outline(12f to 2f,15f to 8f,22f to 9f,17f to 14f,18f to 21f,12f to 18f,6f to 21f,7f to 14f,2f to 9f,9f to 8f) }
            "Hadiah" -> { rect(3f,8f,18f,5f); rect(5f,13f,14f,8f); line(12f,8f,12f,21f); arc(5f,2f,7f,6f,0f,360f); arc(12f,2f,7f,6f,0f,360f) }
            "Penjualan" -> { outline(3f to 3f,12f to 3f,22f to 13f,13f to 22f,3f to 12f); circle(7f,7f,1.5f); line(11f,14f,15f,10f) }
            "income-other" -> { line(12f,3f,12f,14f); line(8f,10f,12f,14f); line(16f,10f,12f,14f); line(3f,14f,3f,21f); line(3f,21f,21f,21f); line(21f,21f,21f,14f) }
            "motorcycle" -> { circle(5f,17f,3f); circle(19f,17f,3f); line(5f,17f,10f,11f); line(10f,11f,16f,11f); line(16f,11f,19f,17f); line(16f,11f,15f,6f); line(15f,6f,19f,6f); line(6f,10f,11f,10f) }
            "transfer" -> { line(3f,7f,21f,7f); line(17f,3f,21f,7f); line(17f,11f,21f,7f); line(21f,17f,3f,17f); line(7f,13f,3f,17f); line(7f,21f,3f,17f) }
            "payday" -> { rect(3f,5f,18f,16f); line(3f,9f,21f,9f); line(7f,2f,7f,7f); line(17f,2f,17f,7f); line(8f,15f,11f,18f); line(11f,18f,17f,12f) }
            else -> error("Unknown Joy icon: $name")
        }
    }
}
