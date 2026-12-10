package com.geldburn.app.ui.overview

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.SpeechRecognizer
import android.speech.RecognitionListener
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkOut
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.tween
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.geldburn.app.ui.*
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext

internal data class VoiceDraft(val amount: Long, val note: String)
internal fun parseVoice(text: String): VoiceDraft? {
    val words = mapOf("satu" to 1L, "dua" to 2L, "tiga" to 3L, "empat" to 4L, "lima" to 5L, "enam" to 6L, "tujuh" to 7L, "delapan" to 8L, "sembilan" to 9L, "sepuluh" to 10L, "sebelas" to 11L, "seratus" to 100L, "seribu" to 1000L)
    val tokens = Regex("[a-z]+", RegexOption.IGNORE_CASE).findAll(text).toList()
    val numberWords = words.keys + setOf("belas", "puluh", "ratus", "ribu", "juta", "miliar")
    val start = tokens.indexOfFirst { it.value.lowercase() in words }
    if (start >= 0) {
        val sequence = tokens.drop(start).takeWhile { it.value.lowercase() in numberWords }
        var total = 0L
        var group = 0L
        for (token in sequence) {
            val word = token.value.lowercase()
            when (word) {
                "belas" -> group += 10
                "puluh" -> group += (group % 10) * 9
                "ratus" -> group += (group % 10) * 99
                "ribu", "juta", "miliar" -> {
                    total += group * when (word) { "ribu" -> 1000L; "juta" -> 1_000_000L; else -> 1_000_000_000L }
                    group = 0
                }
                else -> group += words.getValue(word)
            }
        }
        val end = sequence.last().range.last
        val suffix = text.substring(end + 1)
        // Require a currency/scale cue; ordinary notes such as "dua kopi" are not amounts.
        if (sequence.any { it.value.lowercase() in setOf("ribu", "seribu", "juta", "miliar") } || suffix.trimStart().startsWith("rupiah", true)) {
            val amount = total + group
            if (amount in 1..999_999_999_999L) {
                val currency = Regex("^\\s*rupiah\\b", RegexOption.IGNORE_CASE).find(suffix)?.value.orEmpty()
                return VoiceDraft(amount, text.removeRange(tokens[start].range.first, end + 1 + currency.length).trim().take(500))
            }
        }
    }
    val match = Regex("(?i)(?:rp\\s*)?(\\d+(?:[.,]\\d+)*)\\s*(juta|ribu rupiah|ribu|rb|rupiah|k)\\b").find(text)
        ?: Regex("(?i)(?<![\\d.,])(?:rp\\s*)?(\\d+(?:[.,]\\d+)*)\\s*$").find(text)
        ?: return null
    val rawNumber = match.groupValues[1]
    val number = (if (Regex("\\d{1,3}(\\.\\d{3})+").matches(rawNumber)) rawNumber.replace(".", "") else rawNumber.replace(',', '.')).toBigDecimalOrNull() ?: return null
    val multiplier = when (match.groupValues.getOrElse(2) { "" }.lowercase()) { "juta" -> 1_000_000; "ribu", "rb", "k", "ribu rupiah" -> 1000; else -> 1 }
    val amount = runCatching { number.multiply(multiplier.toBigDecimal()).longValueExact() }.getOrNull() ?: return null
    if (amount !in 1..999_999_999_999L) return null
    return VoiceDraft(amount, text.removeRange(match.range).trim().take(500))
}

@Composable
private fun VoiceBars(level: Float) {
    val animated by androidx.compose.animation.core.animateFloatAsState(level, androidx.compose.animation.core.tween(90), label = "Microphone level")
    androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(54.dp)) {
        val count = 23
        val step = size.width / count
        repeat(count) { index ->
            val envelope = 1f - kotlin.math.abs(index - count / 2f) / (count / 2f)
            val variation = if (index % 3 == 0) .65f else 1f
            val height = 4.dp.toPx() + animated * envelope.coerceAtLeast(.15f) * variation * (size.height - 4.dp.toPx())
            drawLine(Purple, androidx.compose.ui.geometry.Offset(step * (index + .5f), (size.height - height) / 2), androidx.compose.ui.geometry.Offset(step * (index + .5f), (size.height + height) / 2), strokeWidth = 5.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
        }
    }
}

@Composable
internal fun rememberVoiceEntry(onResult: (String) -> Unit, onDismiss: () -> Unit = {}): () -> Unit {
    var open by remember { mutableStateOf(false) }
    if (open) VoiceEntrySheet(onDismiss = { open = false; onDismiss() }, onUse = { text -> open = false; onResult(text) })
    return { open = true }
}

@Composable
private fun VoiceEntrySheet(onDismiss: () -> Unit, onUse: (String) -> Unit) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    var recognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }
    var state by remember { mutableStateOf("Siap mendengarkan") }
    var text by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var listening by remember { mutableStateOf(false) }
    var processing by remember { mutableStateOf(false) }
    var level by remember { mutableFloatStateOf(0f) }
    var exiting by remember { mutableStateOf(false) }
    var shown by remember { mutableStateOf(false) }
    var accepted by remember { mutableStateOf<String?>(null) }
    fun cancel() {
        listening = false; processing = false
        val session = recognizer
        recognizer = null
        session?.destroy()
    }
    fun start() {
        cancel()
        text = ""; error = null; level = 0f
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            error = "Layanan suara tidak tersedia. Gunakan input manual."; return
        }
        try {
            val session = SpeechRecognizer.createSpeechRecognizer(context)
            recognizer = session
            session.setRecognitionListener(object : RecognitionListener {
                fun current() = recognizer === session
                override fun onReadyForSpeech(params: Bundle?) { if (current()) state = "Mendengarkan…" }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) { if (current()) level = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f) }
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() { if (current()) { listening = false; processing = true; state = "Memproses suara…" } }
                override fun onError(code: Int) {
                    if (!current()) return
                    listening = false; processing = false
                    error = when (code) {
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Izin mikrofon diperlukan. Izinkan melalui pengaturan aplikasi atau isi manual."
                        SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Suara belum dikenali. Coba bicara lebih jelas."
                        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Koneksi layanan suara bermasalah. Periksa jaringan, lalu ulangi."
                        else -> "Pengenalan suara terhenti. Coba lagi atau isi manual."
                    }
                }
                override fun onResults(results: Bundle?) {
                    if (!current()) return
                    listening = false; processing = false
                    text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                    state = "Hasil suara"
                    if (text.isBlank()) error = "Tidak ada ucapan yang dikenali. Silakan ulangi."
                    else if (parseVoice(text) != null) { cancel(); accepted = text; exiting = true }
                    else error = "Nominal belum dikenali. Ucapkan catatan lalu nominal, misalnya ayam goreng 5000."
                }
                override fun onPartialResults(partialResults: Bundle?) { if (current()) text = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty() }
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            listening = true; state = "Menyiapkan mikrofon…"
            session.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "id-ID")
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            })
        } catch (_: Exception) { cancel(); error = "Mikrofon tidak dapat digunakan. Coba lagi atau isi manual." }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) start() else error = "Izin mikrofon ditolak. Izinkan melalui pengaturan aplikasi atau isi manual."
    }
    fun requestStart() {
        if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) start()
        else permission.launch(Manifest.permission.RECORD_AUDIO)
    }
    LaunchedEffect(Unit) { shown = true; requestStart() }
    LaunchedEffect(exiting) {
        if (exiting) {
            kotlinx.coroutines.delay(210)
            accepted?.let(onUse) ?: onDismiss()
        }
    }
    LaunchedEffect(listening, processing) {
        if (listening || processing) {
            kotlinx.coroutines.delay(if (processing) 15000 else 60000)
            cancel(); error = "Layanan suara terlalu lama merespons. Silakan ulangi."
        }
    }
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) { cancel(); state = "Rekaman dihentikan" }
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer); cancel() }
    }
    Dialog(onDismissRequest = { if (!exiting) { cancel(); exiting = true } }, properties = DialogProperties(dismissOnClickOutside = false)) {
        AnimatedVisibility(visible = shown && !exiting,
            enter = scaleIn(initialScale = .94f, animationSpec = tween(220)) + fadeIn(animationSpec = tween(180)),
            exit = shrinkOut(shrinkTowards = Alignment.BottomCenter, animationSpec = tween(200)) +
            slideOutVertically(animationSpec = tween(200)) { it / 3 } + fadeOut(animationSpec = tween(200))) {
            Surface(Modifier.fillMaxWidth().widthIn(max = 360.dp), shape = RoundedCornerShape(30.dp), color = Paper, shadowElevation = 16.dp) {
                Column(Modifier.padding(horizontal = 24.dp, vertical = 20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Box(Modifier.fillMaxWidth()) {
                        Text("Catat dengan suara", modifier = Modifier.align(Alignment.CenterStart).padding(end = 48.dp), fontFamily = Nunito, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                        IconButton(onClick = { cancel(); exiting = true }, modifier = Modifier.align(Alignment.CenterEnd).size(40.dp)) {
                            Text("×", fontSize = 28.sp, color = Ink)
                        }
                    }
                    Box(Modifier.size(72.dp).background(Yellow, RoundedCornerShape(24.dp)), contentAlignment = Alignment.Center) { Glyph("microphone", Modifier.size(34.dp)) }
                    Text(if (error != null) "Belum berhasil" else state, color = Ink, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    if (listening) VoiceBars(level)
                    if (processing) LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = Purple, trackColor = Paper)
                    if (text.isNotBlank() && (listening || processing)) Text(text, textAlign = TextAlign.Center, color = Ink, fontSize = 15.sp)
                    error?.let {
                        Text(it, textAlign = TextAlign.Center, color = Color(0xFF883F3C), fontSize = 13.sp)
                        Button(onClick = { requestStart() }, colors = ButtonDefaults.buttonColors(containerColor = Ink, contentColor = Paper)) { Text("Ulangi") }
                    }
                }
            }
        }
    }
}
