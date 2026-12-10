package com.geldburn.app.ui.overview

import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.geldburn.app.ui.*
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private data class ChartDay(val date: LocalDate, val incoming: Long, val outgoing: Long)
private val ChartGreen = Color(0xFF526C43)
private val ChartRed = Color(0xFFAC5750)
private val chartLocale = Locale.forLanguageTag("id-ID")
private fun rupiah(value: Long) = "Rp${NumberFormat.getIntegerInstance(chartLocale).format(value)}"

@Composable
internal fun ReportCharts(rangeType: String, rangeOffset: Int = 0, entries: List<com.geldburn.app.data.LedgerEntry> = emptyList(), bounds: Pair<LocalDate, LocalDate>? = null, arrival: Float = 1f) {
    val privacy = LocalAmountsHidden.current
    var hidden by rememberSaveable(privacy) { mutableStateOf(privacy) }
    fun displayed(value: Long) = if (hidden) "••••••" else rupiah(value)
    val now = LocalDate.now()
    val today = bounds?.second ?: when (rangeType) {
        "Harian" -> now.minusDays(rangeOffset.toLong())
        "Mingguan" -> if (rangeOffset == 0) now else now.minusDays((now.dayOfWeek.value - 1).toLong()).minusWeeks(rangeOffset.toLong()).plusDays(6)
        "Bulanan" -> if (rangeOffset == 0) now else now.withDayOfMonth(1).minusMonths(rangeOffset.toLong()).let { it.withDayOfMonth(it.lengthOfMonth()) }
        else -> now
    }
    val start = bounds?.first ?: when (rangeType) {
        "Harian" -> today
        "Mingguan" -> today.minusDays((today.dayOfWeek.value - 1).toLong())
        else -> today.withDayOfMonth(1)
    }
    val grouped = entries.filter { it.date <= now.toString() }.groupBy { it.date }
    val days = (0..java.time.temporal.ChronoUnit.DAYS.between(start, today).toInt()).map { index ->
        val date = start.plusDays(index.toLong())
        val rows = grouped[date.toString()].orEmpty()
        ChartDay(date, rows.filter { it.income }.sumOf { it.amount }, rows.filter { !it.income }.sumOf { it.amount })
    }
    val incoming = days.sumOf { it.incoming }
    val outgoing = days.sumOf { it.outgoing }
    val net = incoming - outgoing
    var selected by rememberSaveable(rangeType, rangeOffset) { mutableIntStateOf(-1) }
    var selectedIncome by rememberSaveable { mutableStateOf(true) }
    var incomeCategories by rememberSaveable { mutableStateOf(false) }
    val dateFormat = DateTimeFormatter.ofPattern("d MMM", chartLocale)
    days.getOrNull(selected)?.let { selection ->
        AlertDialog(onDismissRequest = { selected = -1 },
            containerColor = if (selectedIncome) Color(0xFFD9E1CD) else Color(0xFFF0D4CB),
            shape = RoundedCornerShape(24.dp),
            title = { Text(if (selectedIncome) "Pemasukan" else "Pengeluaran") },
            text = { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(selection.date.format(DateTimeFormatter.ofPattern("d MMMM yyyy", chartLocale)))
                Text("${if (selectedIncome) "+" else "−"}${displayed(if (selectedIncome) selection.incoming else selection.outgoing)}", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
            } },
            confirmButton = { TextButton(onClick = { selected = -1 }) { Text("Tutup") } })
    }
    val maxIncoming = days.maxOf { it.incoming }.coerceAtLeast(1L)
    val maxOutgoing = days.maxOf { it.outgoing }.coerceAtLeast(1L)
    val greens = listOf(Color(0xFFE3E7D7), Color(0xFFB9D3A1), Color(0xFF87AF6C), Color(0xFF598449), Color(0xFF305631))
    val reds = listOf(Color(0xFFF0E2D9), Color(0xFFE8B7AC), Color(0xFFD58D80), Color(0xFFB65F56), Color(0xFF873E3B))
    fun level(value: Long, maximum: Long) = if (value == 0L) 0 else kotlin.math.ceil(value.toDouble() / maximum * 4).toInt().coerceIn(1, 4)

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("${start.format(dateFormat)} – ${today.format(DateTimeFormatter.ofPattern("d MMM yyyy", chartLocale))}",
            color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Column(Modifier.fillMaxWidth().graphicsLayer {
            translationY = (1f - arrival) * (-25).dp.toPx()
            scaleX = .96f + .04f * arrival
            scaleY = .96f + .04f * arrival
        }.rotate(2.5f).drawBehind {
            drawRoundRect(Color(0xFF4B365F).copy(alpha = .65f), topLeft = Offset(3.dp.toPx(), 6.dp.toPx()),
                size = size, cornerRadius = CornerRadius(28.dp.toPx()))
        }.clip(RoundedCornerShape(28.dp))
            .background(Color(0xFF285D70)).joyBackdrop("summary").padding(horizontal = 26.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Selisih", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                CardOrnament("summary", Modifier.size(38.dp))
                IconButton(onClick = { hidden = !hidden }) {
                    Glyph(if (hidden) "eye-closed" else "eye", Modifier.size(22.dp).semantics {
                        contentDescription = if (hidden) "Tampilkan nominal" else "Sembunyikan nominal"
                    }, Color.White)
                }
            }
            Text(if (hidden) "••••••" else "${if (net >= 0) "+" else "−"}${rupiah(kotlin.math.abs(net))}",
                fontSize = 32.sp, lineHeight = 38.sp, letterSpacing = (-1.1).sp, fontFamily = Nunito,
                fontWeight = FontWeight.ExtraBold, color = Color.White)
            HorizontalDivider(Modifier.padding(top = 10.dp), color = Color.White.copy(alpha = .3f))
            listOf("Total pengeluaran" to "−${rupiah(outgoing)}", "Total pemasukan" to "+${rupiah(incoming)}").forEach { (label, value) ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(label, color = Color.White, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    Text(if (hidden) "••••" else value, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
        Column(Modifier.fillMaxWidth().graphicsLayer {
            translationY = (1f - arrival) * (-25).dp.toPx()
            scaleX = .96f + .04f * arrival
            scaleY = .96f + .04f * arrival
        }.padding(vertical = 8.dp).rotate(-2.5f).drawBehind {
            drawRoundRect(Color(0xFF4B365F).copy(alpha = .55f), topLeft = Offset(3.dp.toPx(), 6.dp.toPx()), size = size, cornerRadius = CornerRadius(28.dp.toPx()))
        }.clip(RoundedCornerShape(28.dp)).background(Paper).joyBackdrop("heatmap").padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val periodLabel = when (rangeType) {
                "Harian" -> today.format(DateTimeFormatter.ofPattern("d MMM", chartLocale))
                "Mingguan" -> "${start.format(dateFormat)}–${start.plusDays(6).format(dateFormat)}"
                "Periode", "Rentang khusus" -> "${start.format(dateFormat)}–${today.format(dateFormat)}"
                else -> today.format(DateTimeFormatter.ofPattern("MMMM yyyy", chartLocale)).replaceFirstChar { it.titlecase(chartLocale) }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Arus uang", fontFamily = Nunito, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                Text(periodLabel, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                    textAlign = androidx.compose.ui.text.style.TextAlign.End, modifier = Modifier.widthIn(max = 125.dp))
            }
            val gridStart = start.minusDays((start.dayOfWeek.value - 1).toLong())
            val gridEnd = if (rangeType == "Mingguan") gridStart.plusDays(6) else if (rangeType == "Harian") today else today.withDayOfMonth(today.lengthOfMonth())
            val weekCount = (java.time.temporal.ChronoUnit.DAYS.between(gridStart, gridEnd).toInt() / 7) + 1
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                repeat(weekCount) { week ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        repeat(7) { weekday ->
                            val date = gridStart.plusDays((week * 7 + weekday).toLong())
                            val index = java.time.temporal.ChronoUnit.DAYS.between(start, date).toInt()
                            val day = days.getOrNull(index)
                            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                listOf(true, false).forEach { incomingCell ->
                                    val value = if (incomingCell) day?.incoming else day?.outgoing
                                    val palette = if (incomingCell) greens else reds
                                    Box(Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(3.dp))
                                        .background(if (value == null) Ink.copy(alpha = .06f) else palette[level(value, if (incomingCell) maxIncoming else maxOutgoing)])
                                        .clickable(enabled = day != null, onClickLabel = "Lihat nominal") { selectedIncome = incomingCell; selected = index }
                                        .semantics { contentDescription = "${date.format(dateFormat)}, ${if (incomingCell) "masuk" else "keluar"}, ${value?.let { displayed(it) } ?: "belum ada data"}" })
                                }
                            }
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf("Masuk" to greens, "Keluar" to reds).forEach { (label, palette) ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(label, fontSize = 10.sp)
                        palette.forEach { Box(Modifier.size(9.dp).background(it, RoundedCornerShape(2.dp))) }
                    }
                }
            }
        }
        Column(Modifier.fillMaxWidth().padding(vertical = 6.dp).drawBehind {
            drawRoundRect(Color(0xFF4B365F).copy(alpha = .55f), topLeft = Offset(3.dp.toPx(), 6.dp.toPx()), size = size, cornerRadius = CornerRadius(28.dp.toPx()))
        }.clip(RoundedCornerShape(28.dp)).background(Yellow).joyBackdrop("categories").padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(0.dp)) {
                    Text("Kategori", fontSize = 22.sp, lineHeight = 25.sp, fontWeight = FontWeight.ExtraBold)
                    Text(when (rangeType) {
                        "Harian" -> today.format(DateTimeFormatter.ofPattern("d MMM yyyy", chartLocale))
                        "Mingguan" -> "${start.format(dateFormat)}–${start.plusDays(6).format(dateFormat)}"
                        "Periode", "Rentang khusus" -> "${start.format(dateFormat)}–${today.format(dateFormat)}"
                        else -> today.format(DateTimeFormatter.ofPattern("MMMM yyyy", chartLocale)).replaceFirstChar { it.titlecase(chartLocale) }
                    }, fontSize = 11.sp, color = Ink.copy(alpha = .8f))
                }
                FilledTonalButton(onClick = { incomeCategories = !incomeCategories }, colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = if (incomeCategories) Color(0xFF365A42) else Color(0xFF65428C), contentColor = Color.White
                )) { Text(if (incomeCategories) "Masuk ⇄" else "Keluar ⇄", fontSize = 12.sp) }
            }
            val categories = com.geldburn.app.data.LedgerMath.categories(entries.filter { it.date <= now.toString() }, start, today, incomeCategories)
            val visibleCategories = categories.filter { it.second > 0 }.sortedByDescending { it.second }
            val largest = visibleCategories.maxOfOrNull { it.second } ?: 1L
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.Bottom) {
                visibleCategories.forEach { (name, amount) ->
                    Column(Modifier.width(88.dp).semantics { contentDescription = "$name, ${displayed(amount)}" },
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(displayed(amount), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                        Box(Modifier.fillMaxWidth().height(155.dp).clip(RoundedCornerShape(40.dp)).background(Paper), contentAlignment = Alignment.BottomCenter) {
                            Box(Modifier.fillMaxWidth().fillMaxHeight(amount.toFloat() / largest)
                                .background(if (incomeCategories) Color(0xFF526C43) else Purple, RoundedCornerShape(40.dp)))
                        }
                        Text(name, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
