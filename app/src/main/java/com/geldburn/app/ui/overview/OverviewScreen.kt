package com.geldburn.app.ui.overview

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.foundation.combinedClickable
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
import com.geldburn.app.data.LedgerEntry
import com.geldburn.app.data.LedgerMath
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

private val id = Locale.forLanguageTag("id-ID")
internal val expenseCategories = listOf("Makan", "Jajan", "Rumah Tangga", "Transport", "Belanja", "Tagihan", "Hiburan", "Lainnya")
internal val incomeCategories = listOf("Gaji", "Bonus", "Pemberian", "Hadiah", "Penjualan", "Lainnya")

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

/** Home, savings, and reports share the persisted local ledger. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun OverviewScreen(modifier: Modifier = Modifier) {
    val appContext = LocalContext.current
    val prefs by remember { com.geldburn.app.data.PreferencesStore(appContext) }.values.collectAsState(initial = com.geldburn.app.data.AppPreferences())
    var page by rememberSaveable { mutableStateOf("Beranda") }
    val pageScroll = rememberScrollState()
    LaunchedEffect(page) { pageScroll.scrollTo(0) }
    var income by rememberSaveable { mutableStateOf(false) }
    val swapScale = remember { Animatable(1f) }
    var swapReady by remember { mutableStateOf(false) }
    LaunchedEffect(income) {
        if (swapReady) {
            swapScale.snapTo(.92f)
            swapScale.animateTo(1f, spring(dampingRatio = .55f, stiffness = 450f))
        }
        swapReady = true
    }
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    var voiceEntry by remember { mutableStateOf<String?>(null) }
    var voiceDraft by remember { mutableStateOf<VoiceDraft?>(null) }
    var closeLedger by remember { mutableStateOf(false) }
    var hidden by rememberSaveable(prefs.hide) { mutableStateOf(prefs.hide) }
    val ledger: LedgerViewModel = viewModel()
    val storedEntries by ledger.entries.collectAsStateWithLifecycle()
    val entries = storedEntries.orEmpty()
    val today by ledger.today.collectAsStateWithLifecycle()
    val busy by ledger.busy.collectAsStateWithLifecycle()
    val saveError by ledger.error.collectAsStateWithLifecycle()
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    val editing = entries.firstOrNull { it.id == editingId }
    val dailyTotals = listOf("Total pengeluaran" to LedgerMath.totals(entries, today, today, false), "Total pemasukan" to LedgerMath.totals(entries, today, today, true))
    val motionEnabled = android.provider.Settings.Global.getFloat(appContext.contentResolver,
        android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
    val countArrival = remember { Animatable(if (motionEnabled) 0f else 1f) }
    LaunchedEffect(storedEntries != null) {
        if (storedEntries != null && motionEnabled) countArrival.animateTo(1f, tween(350))
    }
    val selectedNavigation = if (page == "Profil") "Beranda" else page
    val homeArrival = remember { Animatable(if (motionEnabled) 0f else 1f) }
    val cardArrival = remember { Animatable(if (motionEnabled) 0f else 1f) }
    val savingsArrival = remember { Animatable(if (motionEnabled) 0f else 1f) }
    LaunchedEffect(page, motionEnabled) {
        if (page == "Laporan") {
            if (motionEnabled) {
                homeArrival.snapTo(0f)
                homeArrival.animateTo(1f, tween(170))
            } else homeArrival.snapTo(1f)
        }
        if (page == "Tabungan") {
            if (motionEnabled) {
                savingsArrival.snapTo(0f)
                savingsArrival.animateTo(1f, tween(170))
            } else savingsArrival.snapTo(1f)
        }
    }
    LaunchedEffect(page, motionEnabled) {
        if (page == "Beranda") {
            if (motionEnabled) {
                homeArrival.snapTo(0f)
                cardArrival.snapTo(0f)
                homeArrival.animateTo(1f, tween(170))
            } else homeArrival.snapTo(1f)
        }
    }
    LaunchedEffect(page, motionEnabled) {
        if (page == "Beranda") {
            if (motionEnabled) {
                cardArrival.snapTo(0f)
                cardArrival.animateTo(1f, tween(190))
            } else cardArrival.snapTo(1f)
        }
    }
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
            BoxWithConstraints(
                Modifier.padding(top = 64.dp).navigationBarsPadding().padding(horizontal = 22.dp, vertical = 12.dp)
                    .fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Ink).padding(6.dp),
            ) {
                val labels = listOf("Beranda", "Laporan", "Tabungan")
                val gap = 4.dp
                val slot = (maxWidth - gap * 2) / 3
                // The white pill is one continuous surface that moves between fixed hit targets.
                val pillOffset by androidx.compose.animation.core.animateDpAsState(
                    (slot + gap) * labels.indexOf(selectedNavigation).coerceAtLeast(0),
                    tween(if (motionEnabled) 190 else 0), label = "Posisi pill navigasi")
                Box(Modifier.offset(x = pillOffset).width(slot).height(48.dp)
                    .background(Color.White, RoundedCornerShape(22.dp)))
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    labels.forEach { label ->
                        val active = selectedNavigation == label
                        TextButton(
                            onClick = { page = label }, modifier = Modifier.width(slot).heightIn(min = 48.dp),
                            contentPadding = PaddingValues(0.dp), shape = RoundedCornerShape(22.dp),
                            colors = ButtonDefaults.textButtonColors(
                                containerColor = Color.Transparent,
                                contentColor = if (active) Ink else Color.White,
                            ),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                Glyph(when (label) { "Beranda" -> "home"; "Laporan" -> "chart"; else -> "savings" },
                                    Modifier.size(21.dp).semantics { contentDescription = label }, if (active) Ink else Color(0xFFBBBBBB))
                                if (active) Text(label, fontSize = 11.sp, lineHeight = 14.sp)
                            }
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
                .verticalScroll(pageScroll)
                .padding(start = 22.dp, end = 22.dp, top = 24.dp,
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
                    Text("Halo, ${prefs.name}.", fontSize = 10.sp, lineHeight = 15.sp, color = if (page == "Laporan") Color.White.copy(alpha = .85f) else Color(0xFF655764))
                }
                Box(
                    Modifier.size(58.dp).rotate(-4f)
                        .clip(RoundedCornerShape(topStart = 21.dp, topEnd = 25.dp, bottomEnd = 20.dp, bottomStart = 24.dp))
                        .background(listOf(Purple, Color(0xFFB7D3E8), Color(0xFFD9E1CD), Yellow)[prefs.avatar.coerceIn(0, 3)])
                        .clickable(onClickLabel = "Buka profil dan pengaturan") { page = "Profil" },
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    Image(painterResource(R.drawable.joy_profile), contentDescription = "Profil dan pengaturan", modifier = Modifier.size(58.dp).offset(y = 2.dp))
                }
            }
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(24.dp)) {
            when (page) {
                "Beranda" -> {
                    Row(Modifier.fillMaxWidth().height(108.dp).graphicsLayer {
                        translationY = (1f - homeArrival.value) * 10.dp.toPx()
                        alpha = .75f + .25f * homeArrival.value
                    }, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("hari ini adalah", color = Ink, fontFamily = Manrope, fontSize = 25.sp, lineHeight = 28.sp, letterSpacing = (-0.9).sp)
                            Text("Harimu.", color = Ink, fontFamily = Nunito, fontWeight = FontWeight.ExtraBold, fontSize = 44.sp, lineHeight = 50.sp, letterSpacing = (-1.1).sp)
                        }
                        TodayCalendar(homeArrival.value)
                    }
                    Column(
                        Modifier.fillMaxWidth().graphicsLayer {
                            translationY = (1f - cardArrival.value) * (-10).dp.toPx()
                            scaleX = .98f + .02f * cardArrival.value
                            scaleY = .98f + .02f * cardArrival.value
                            rotationZ = 2.5f
                        }.clip(RoundedCornerShape(28.dp))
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
                            Text(if (hidden) "••••••" else if (storedEntries == null) "…" else "Rp${java.text.NumberFormat.getIntegerInstance(id).format(if (countArrival.value >= 1f) LedgerMath.balance(entries, today) else (LedgerMath.balance(entries, today).toDouble() * countArrival.value.toDouble()).toLong())}", fontSize = 32.sp, lineHeight = 38.sp, letterSpacing = (-1.1).sp, fontFamily = Nunito, fontWeight = FontWeight.ExtraBold, color = Color.White)
                        }
                        val visibleTotals = dailyTotals.filter { it.second > 0 }
                        if (visibleTotals.isNotEmpty()) {
                            HorizontalDivider(Modifier.padding(top = 10.dp), color = Color.White.copy(alpha = .3f))
                            Text("Hari ini", color = Color.White.copy(alpha = .85f), fontSize = 11.sp)
                            visibleTotals.forEach { (label, total) ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(label, color = Color.White, fontSize = 12.sp, modifier = Modifier.weight(1f))
                                    Text(if (hidden) "••••" else "${if (label == "Total pengeluaran") "−" else "+"}Rp${java.text.NumberFormat.getIntegerInstance(id).format(if (countArrival.value >= 1f) total else (total.toDouble() * countArrival.value.toDouble()).toLong())}", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }
                    Column(Modifier.graphicsLayer {
                        translationY = (1f - homeArrival.value) * 8.dp.toPx()
                        alpha = .75f + .25f * homeArrival.value
                    }, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            AnimatedContent(targetState = income, modifier = Modifier.weight(1f), transitionSpec = {
                                (fadeIn(tween(170)) + slideInHorizontally(tween(200)) { it / 5 }) togetherWith
                                    (fadeOut(tween(110)) + slideOutHorizontally(tween(150)) { -it / 5 })
                            }, label = "Judul catatan") { isIncome ->
                                Text(if (isIncome) "Catat pemasukan" else "Catat pengeluaran", color = Ink, style = MaterialTheme.typography.titleMedium)
                            }
                            FilledTonalButton(onClick = { income = !income }, modifier = Modifier.graphicsLayer { scaleX = swapScale.value; scaleY = swapScale.value }, contentPadding = PaddingValues(12.dp), border = androidx.compose.foundation.BorderStroke(1.dp, if (income) Color(0xFF708565) else Color(0xFFB87570)), colors = ButtonDefaults.filledTonalButtonColors(containerColor = if (income) Color(0xFFD9E1CD) else Color(0xFFF0D4CB), contentColor = if (income) Color(0xFF36502F) else Color(0xFF883F3C))) {
                                Text(if (income) "Masuk ⇄" else "Keluar ⇄", fontSize = 12.sp)
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(bottom = 8.dp)) {
                            items(count = if (income) incomeCategories.size else expenseCategories.size) { index ->
                                val category = (if (income) incomeCategories else expenseCategories)[index]
                                Column(
                                    Modifier.width(74.dp).clip(RoundedCornerShape(18.dp)).combinedClickable(enabled = storedEntries != null && !busy, onLongClickLabel = "Isi $category dengan suara", onLongClick = { editingId = null; ledger.error.value = null; selected = null; voiceEntry = category }, onClick = { voiceEntry = null; closeLedger = false; editingId = null; ledger.error.value = null; selected = category }).padding(vertical = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    AnimatedContent(targetState = category to income, transitionSpec = {
                                        (fadeIn(tween(160)) + scaleIn(initialScale = .72f, animationSpec = tween(220))) togetherWith
                                            (fadeOut(tween(120)) + scaleOut(targetScale = .78f, animationSpec = tween(160)))
                                    }, label = "Ganti ikon kategori") { (name, isIncome) ->
                                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Box(Modifier.size(56.dp).background(Color(0xFFE7DFC3), RoundedCornerShape(18.dp)), contentAlignment = Alignment.Center) {
                                                Glyph(if (name == "Lainnya") { if (isIncome) "income-other" else "expense-other" } else name, Modifier.size(24.dp))
                                            }
                                            Text(name, fontSize = 11.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    FlowCardStack(hidden, entries, today)

                }
                "Laporan" -> {
                    ReportLanding(entries, today, homeArrival.value) { entry -> editingId = entry.id; income = entry.income; selected = entry.category; ledger.error.value = null }
                }
                "Profil" -> SettingsScreen(onBack = { page = "Beranda" })
                "Tabungan" -> {
                    SavingsScreen(savingsArrival.value)
                }
                else -> Unit
            }
            }
        }
    }
    val voice = rememberVoiceEntry(onResult = { text ->
        parseVoice(text)?.let { draft ->
            val category = voiceEntry
            if (category != null) {
                voiceEntry = null
                closeLedger = false
                selected = category
                // The result is passed into the newly opened bottom sheet, not saved yet.
                voiceDraft = draft
            }
        }
    }, onDismiss = { voiceEntry = null })
    LaunchedEffect(voiceEntry) { if (voiceEntry != null) voice() }
    selected?.takeIf { storedEntries != null && (editingId == null || editing != null) }?.let { category ->
        LedgerTransactionSheet(category, income, editing, entries, today, busy, saveError,
            onSave = { entry -> ledger.save(entry, editing != null) { closeLedger = true } },
            onDelete = { entry -> ledger.delete(entry) { closeLedger = true } },
            onDismiss = { selected = null; editingId = null; ledger.error.value = null; voiceDraft = null; closeLedger = false }, initialVoiceDraft = voiceDraft, closeRequested = closeLedger)
    }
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
private fun FlowCardStack(hidden: Boolean, entries: List<LedgerEntry>, today: LocalDate) {
    var incomeInFront by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val preferences by remember { com.geldburn.app.data.PreferencesStore(context) }.values.collectAsState(initial = com.geldburn.app.data.AppPreferences())
    val legacyPeriods by remember { com.geldburn.app.data.GeldburnDatabase.get(context).ledger() }.periods().collectAsState(initial = emptyList())
    val usePeriod = preferences.range == "Periode"
    val selectedPeriod = preferences.periods.find { it.id == preferences.selectedPeriod }
    val bounds = if (usePeriod) selectedPeriod?.range(today) ?: com.geldburn.app.data.Periods.range(today, legacyPeriods) else LedgerMath.calendarMonth(today)
    val rangeLabel = if (usePeriod) "${selectedPeriod?.name ?: "Periode"} · ${bounds.first.format(DateTimeFormatter.ofPattern("d MMM yyyy", id))}–${bounds.second.format(DateTimeFormatter.ofPattern("d MMM yyyy", id))}" else "Bulanan · ${today.format(DateTimeFormatter.ofPattern("MMM yyyy", id))}"
    Column {
        Box(Modifier.fillMaxWidth().padding(horizontal = 6.dp)) {
            listOf(false, true).forEach { isIncome ->
                val front = isIncome == incomeInFront
                val angle by animateFloatAsState(if (front) -2f else 3.5f, tween(320), label = "card tilt")
                val shift by animateFloatAsState(if (front) 30f else 0f, tween(320), label = "card offset")
                val scale by animateFloatAsState(if (front) 1f else .97f, tween(320), label = "card scale")
                val rows = LedgerMath.categories(entries, bounds.first, today, isIncome)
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
                    Text(rangeLabel, fontSize = 11.sp)
                    if (rows.isEmpty()) Text(if (usePeriod) "Belum ada transaksi periode ini" else "Belum ada transaksi bulan ini", fontSize = 12.sp)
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
private fun TodayCalendar(arrival: Float) {
    val today = LocalDate.now()
    Box(Modifier.padding(end = 5.dp).graphicsLayer {
        rotationZ = 5f
        scaleX = 1f + (1f - arrival) * .11f
        scaleY = 1f - (1f - arrival) * .16f
    }) {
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
private fun ReportLanding(entries: List<LedgerEntry>, today: LocalDate, arrival: Float, onEdit: (LedgerEntry) -> Unit) {
    var showCharts by rememberSaveable { mutableStateOf(false) }
    val contextForMotion = LocalContext.current
    val motionEnabled = android.provider.Settings.Global.getFloat(contextForMotion.contentResolver,
        android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
    val chartArrival = remember { Animatable(if (motionEnabled) 0f else 1f) }
    LaunchedEffect(showCharts, motionEnabled) {
        if (showCharts) {
            if (motionEnabled) {
                chartArrival.snapTo(0f)
                chartArrival.animateTo(1f, tween(170))
            } else chartArrival.snapTo(1f)
        }
    }
    var rangeMenu by remember { mutableStateOf(false) }
    val reportContext = LocalContext.current
    val reportPrefs by remember { com.geldburn.app.data.PreferencesStore(reportContext) }.values.collectAsState(initial = com.geldburn.app.data.AppPreferences())
    var rangeType by rememberSaveable(reportPrefs.range) { mutableStateOf(reportPrefs.range) }
    var exportNotice by remember { mutableStateOf(false) }
    var confirmExport by remember { mutableStateOf(false) }
    var transactionFilter by rememberSaveable { mutableStateOf("Semua") }
    var historyMenu by remember { mutableStateOf(false) }
    var chartOffset by rememberSaveable(rangeType, reportPrefs.selectedPeriod, reportPrefs.periods) { mutableStateOf(0) }
    val context = LocalContext.current
    val periodDao = remember { com.geldburn.app.data.GeldburnDatabase.get(context).ledger() }
    val periods by periodDao.periods().collectAsState(initial = emptyList())
    fun periodRange(date: LocalDate) = reportPrefs.periods.find { it.id == reportPrefs.selectedPeriod }?.range(date)
        ?: com.geldburn.app.data.Periods.range(date, periods)
    var customStart by rememberSaveable { mutableStateOf(today.withDayOfMonth(1).toString()) }
    var customEnd by rememberSaveable { mutableStateOf(today.toString()) }
    val bounds = when (rangeType) {
        "Harian" -> today.minusDays(chartOffset.toLong()).let { it to it }
        "Mingguan" -> today.minusDays((today.dayOfWeek.value - 1).toLong()).minusWeeks(chartOffset.toLong()).let { it to minOf(it.plusDays(6), today) }
        "Periode" -> {
            var r = periodRange(today)
            repeat(chartOffset) { r = periodRange(r.first.minusDays(1)) }
            r.first to minOf(r.second, today)
        }
        "Rentang khusus" -> LocalDate.parse(customStart) to LocalDate.parse(customEnd)
        else -> today.withDayOfMonth(1).minusMonths(chartOffset.toLong()).let { it to minOf(it.withDayOfMonth(it.lengthOfMonth()), today) }
    }
    fun chooseCustom() {
        val start = LocalDate.parse(customStart)
        android.app.DatePickerDialog(context, { _, y, m, d ->
            val chosen = LocalDate.of(y, m + 1, d)
            android.app.DatePickerDialog(context, { _, ey, em, ed ->
                val end = LocalDate.of(ey, em + 1, ed)
                if (end >= chosen && java.time.temporal.ChronoUnit.DAYS.between(chosen, end) <= 366) { customStart = chosen.toString(); customEnd = end.toString() }
                else android.widget.Toast.makeText(context, "Rentang harus berurutan dan maksimal 367 hari.", android.widget.Toast.LENGTH_LONG).show()
            }, chosen.year, chosen.monthValue - 1, chosen.dayOfMonth).show()
        }, start.year, start.monthValue - 1, start.dayOfMonth).show()
    }
    val reportEnd = if (chartOffset == 0) when (rangeType) { "Bulanan" -> today.withDayOfMonth(today.lengthOfMonth()); "Mingguan" -> today.plusDays((7 - today.dayOfWeek.value).toLong()); "Periode" -> periodRange(today).second; else -> bounds.second } else bounds.second
    val dateFormat = DateTimeFormatter.ofPattern("d MMM yyyy", id)
    val exportScope = rememberCoroutineScope()
    val exportLauncher = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")) { uri ->
        if (uri != null) exportScope.launch {
            try { kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                val snapshot = com.geldburn.app.data.BackupStore(reportContext).snapshot()
                val name = if (rangeType == "Periode") reportPrefs.periods.find { it.id == reportPrefs.selectedPeriod }?.name ?: rangeType else rangeType
                com.geldburn.app.data.ExcelExport.write(requireNotNull(reportContext.contentResolver.openOutputStream(uri, "wt")), snapshot.entries, snapshot.accounts, bounds.first, reportEnd, name)
            }; android.widget.Toast.makeText(reportContext, "Laporan disimpan", android.widget.Toast.LENGTH_SHORT).show() }
            catch (_: Exception) { exportNotice = true }
        }
    }
    if (confirmExport) AlertDialog(
        onDismissRequest = { confirmExport = false }, title = { Text("Ekspor laporan lengkap?") },
        text = { Text("Dua sheet: Laporan Keuangan dan Simpanan. Rentang ${bounds.first} sampai $reportEnd. Semua jenis transaksi disertakan, tanpa mengikuti filter Masuk/Keluar. File memuat nominal lengkap meskipun privasi nominal aktif. Simpan di tempat aman.") },
        confirmButton = { TextButton(onClick = { confirmExport = false; exportLauncher.launch("geldburn-${bounds.first}-$reportEnd.xlsx") }) { Text("Ekspor") } },
        dismissButton = { TextButton(onClick = { confirmExport = false }) { Text("Batal") } },
    )
    if (exportNotice) AlertDialog(
        onDismissRequest = { exportNotice = false }, title = { Text("Ekspor Excel") },
        text = { Text("Ekspor gagal. Silakan pilih lokasi penyimpanan lain.") },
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
                            onClick = { rangeType = option; rangeMenu = false; if (option == "Rentang khusus") chooseCustom() },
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
                FilledTonalIconButton(onClick = { if (showCharts) historyMenu = true else confirmExport = true }, modifier = Modifier.size(48.dp), colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = if (showCharts) Yellow else Color(0xFFD9E1CD), contentColor = Ink)) {
                    Glyph(if (showCharts) "range-list" else "excel-export", Modifier.size(23.dp).semantics {
                        contentDescription = if (showCharts) "Pilih $rangeType sebelumnya" else "Ekspor laporan ke Excel"
                    })
                }
                DropdownMenu(expanded = historyMenu && showCharts, onDismissRequest = { historyMenu = false },
                    offset = androidx.compose.ui.unit.DpOffset(0.dp, 10.dp),
                    modifier = Modifier.width(240.dp).heightIn(max = 360.dp), shape = RoundedCornerShape(22.dp),
                    containerColor = Yellow) {
                    if (rangeType == "Rentang khusus") {
                        DropdownMenuItem(text = { Text("Pilih tanggal", fontSize = 13.sp) }, onClick = { historyMenu = false; chooseCustom() })
                    } else if (rangeType == "Periode") {
                        var r = periodRange(today)
                        repeat(12) { offset ->
                            val label = "${r.first.format(dateFormat)} – ${r.second.format(dateFormat)}"
                            DropdownMenuItem(text = { Text(label, fontSize = 13.sp) }, onClick = { chartOffset = offset; historyMenu = false })
                            r = periodRange(r.first.minusDays(1))
                        }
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
            fadeIn(tween(100)) togetherWith fadeOut(tween(70))
        }, label = "Report mode transition") { charts ->
        if (!charts) {
            ReportTransactions(rangeType, entries.filter { it.date >= bounds.first.toString() && it.date <= reportEnd.toString() }, today, onEdit, transactionFilter, arrival) { transactionFilter = it }
        } else {
            ReportCharts(rangeType, chartOffset, entries, bounds, chartArrival.value)
        }
        }
    }
}

@Composable
internal fun ReportTransactions(rangeType: String, entries: List<LedgerEntry>, today: LocalDate, onEdit: (LedgerEntry) -> Unit, transactionFilter: String = "Semua", arrival: Float = 1f, onFilterChange: (String) -> Unit = {}) {
    val filterScale = remember { Animatable(1f) }
    var filterReady by remember { mutableStateOf(false) }
    LaunchedEffect(transactionFilter) {
        if (filterReady) {
            filterScale.snapTo(.92f)
            filterScale.animateTo(1f, spring(dampingRatio = .55f, stiffness = 450f))
        }
        filterReady = true
    }
    val dates = remember(entries, today) { (entries.map { LocalDate.parse(it.date) } + today).distinct().sortedDescending() }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val activeIndex by remember(dates) { derivedStateOf { listState.firstVisibleItemIndex.coerceIn(dates.indices) } }
    val activeDate = dates[activeIndex]
    var calendarDate by remember { mutableStateOf(activeDate) }
    val latestDate by rememberUpdatedState(activeDate)
    val latestDates by rememberUpdatedState(dates)
    LaunchedEffect(Unit) {
        snapshotFlow { latestDate }.collect {
            // Finish each step before accepting the latest scroll destination.
            // Do not queue obsolete destinations from a fast fling.
            while (calendarDate != latestDate) {
                val ordered = (latestDates + calendarDate + latestDate).distinct().sorted()
                val current = ordered.indexOf(calendarDate)
                val target = ordered.indexOf(latestDate)
                calendarDate = ordered[current + if (target > current) 1 else -1]
                kotlinx.coroutines.delay(140)
            }
        }
    }
    val blue = Color(0xFF7E9FC7)
    val heading = when (rangeType) {
        "Mingguan" -> "M${(calendarDate.dayOfMonth - 1) / 7 + 1} ${calendarDate.format(DateTimeFormatter.ofPattern("MMMM", id))}"
        "Periode" -> "Periode"
        "Harian" -> calendarDate.format(DateTimeFormatter.ofPattern("d MMMM", id))
        "Rentang khusus" -> "Rentang pilihan"
        else -> calendarDate.format(DateTimeFormatter.ofPattern("MMMM", id)).replaceFirstChar { it.titlecase(id) }
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(heading, modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            fontFamily = Nunito, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
        AnimatedContent(targetState = calendarDate, modifier = Modifier.graphicsLayer {
            scaleX = 1f + (1f - arrival) * .07f
            scaleY = 1f - (1f - arrival) * .1f
        }, transitionSpec = {
            val direction = if (targetState.isBefore(initialState)) -1 else 1
            (slideInHorizontally(tween(120)) { direction * it / 3 } + fadeIn(tween(100))) togetherWith
                (slideOutHorizontally(tween(120)) { -direction * it / 3 } + fadeOut(tween(90)))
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
                onFilterChange(when (transactionFilter) { "Semua" -> "Keluar"; "Keluar" -> "Masuk"; else -> "Semua" })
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
                        entries.filter { it.date == date.toString() && (transactionFilter == "Semua" || it.income == (transactionFilter == "Masuk")) }
                            .forEach { entry ->
                            val incoming = entry.income
                            val note = entry.note.ifBlank { entry.category }
                            val category = entry.category
                            val amount = "${if (incoming) "+" else "−"}Rp${java.text.NumberFormat.getIntegerInstance(id).format(entry.amount)}"
                            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(enabled = entry.savingsId == null) { onEdit(entry) }.background(if (incoming) Color(0xFFD9E1CD) else Color(0xFFF0D4CB)).padding(horizontal = 10.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Box(Modifier.size(38.dp).background(if (incoming) Color(0xFFC0D0AF) else Color(0xFFE8B7AC), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                                    Glyph(if (entry.savingsId != null) "transfer" else if (category == "Lainnya") { if (incoming) "income-other" else "expense-other" } else category, Modifier.size(20.dp), if (incoming) Color(0xFF36502F) else Color(0xFF883F3C))
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(note, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    Text(category, fontSize = 11.sp, color = Ink.copy(alpha = .65f))
                                }
                                Text(if (LocalAmountsHidden.current) "••••••" else amount, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (incoming) Color(0xFF36502F) else Color(0xFF883F3C))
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
            "Jajan" -> { line(4f,9f,18f,9f); line(5f,9f,7f,20f); line(18f,9f,16f,20f); line(7f,20f,16f,20f); line(18f,3f,14f,14f); line(13f,5f,21f,5f) }
            "Rumah Tangga" -> { outline(2f to 11f,12f to 3f,22f to 11f,20f to 11f,20f to 21f,4f to 21f,4f to 11f); rect(10f,14f,4f,7f) }
            "Belanja" -> { rect(4f,7f,16f,14f); arc(8f,2f,8f,10f,180f,180f) }
            "Hiburan" -> { rect(3f,6f,18f,12f); line(7f,9f,7f,15f); line(4f,12f,10f,12f); dot(16f,10f); dot(18f,14f) }
            "expense-other", "Lainnya" -> { rect(3f,3f,6f,6f); rect(15f,3f,6f,6f); rect(3f,15f,6f,6f); rect(15f,15f,6f,6f) }
            "Gaji" -> { rect(3f,8f,18f,12f); rect(8f,3f,8f,5f); line(3f,13f,21f,13f); line(10f,13f,10f,16f); line(10f,16f,14f,16f); line(14f,16f,14f,13f) }
            "Bonus" -> { outline(12f to 2f,15f to 8f,22f to 9f,17f to 14f,18f to 21f,12f to 18f,6f to 21f,7f to 14f,2f to 9f,9f to 8f) }
            "Hadiah" -> { rect(3f,8f,18f,5f); rect(5f,13f,14f,8f); line(12f,8f,12f,21f); arc(5f,2f,7f,6f,0f,360f); arc(12f,2f,7f,6f,0f,360f) }
            "Pemberian" -> { circle(12f,7f,3f); line(5f,19f,5f,16f); line(5f,16f,10f,13f); line(10f,13f,16f,15f); line(16f,15f,21f,12f); line(21f,12f,21f,17f); line(21f,17f,15f,21f); line(15f,21f,9f,21f) }
            "Penjualan" -> { outline(3f to 3f,12f to 3f,22f to 13f,13f to 22f,3f to 12f); circle(7f,7f,1.5f); line(11f,14f,15f,10f) }
            "income-other" -> { line(12f,3f,12f,14f); line(8f,10f,12f,14f); line(16f,10f,12f,14f); line(3f,14f,3f,21f); line(3f,21f,21f,21f); line(21f,21f,21f,14f) }
            "motorcycle" -> { circle(5f,17f,3f); circle(19f,17f,3f); line(5f,17f,10f,11f); line(10f,11f,16f,11f); line(16f,11f,19f,17f); line(16f,11f,15f,6f); line(15f,6f,19f,6f); line(6f,10f,11f,10f) }
            "transfer" -> { line(3f,7f,21f,7f); line(17f,3f,21f,7f); line(17f,11f,21f,7f); line(21f,17f,3f,17f); line(7f,13f,3f,17f); line(7f,21f,3f,17f) }
            "payday" -> { rect(3f,5f,18f,16f); line(3f,9f,21f,9f); line(7f,2f,7f,7f); line(17f,2f,17f,7f); line(8f,15f,11f,18f); line(11f,18f,17f,12f) }
            else -> { rect(3f,3f,6f,6f); rect(15f,3f,6f,6f); rect(3f,15f,6f,6f); rect(15f,15f,6f,6f) }
        }
    }
}
