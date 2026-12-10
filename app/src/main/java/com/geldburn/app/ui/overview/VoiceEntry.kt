package com.geldburn.app.ui.overview

import android.app.Activity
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
    val match = Regex("(?i)(?:rp\\s*)?(\\d+(?:[.,]\\d+)*)\\s*(juta|ribu rupiah|ribu|rb|rupiah|k)\\b").find(text) ?: return null
    val rawNumber = match.groupValues[1]
    val number = (if (Regex("\\d{1,3}(\\.\\d{3})+").matches(rawNumber)) rawNumber.replace(".", "") else rawNumber.replace(',', '.')).toBigDecimalOrNull() ?: return null
    val multiplier = when (match.groupValues[2].lowercase()) { "juta" -> 1_000_000; "ribu", "rb", "k", "ribu rupiah" -> 1000; else -> 1 }
    val amount = runCatching { number.multiply(multiplier.toBigDecimal()).longValueExact() }.getOrNull() ?: return null
    if (amount !in 1..999_999_999_999L) return null
    return VoiceDraft(amount, text.removeRange(match.range).trim().take(500))
}

@Composable
internal fun rememberVoiceEntry(onResult: (String) -> Unit): () -> Unit {
    val context = LocalContext.current
    val latest by rememberUpdatedState(onResult)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let { latest(it) }
    }
    return {
        try { launcher.launch(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "id-ID")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Sebut nominal dan catatan")
        }) } catch (_: android.content.ActivityNotFoundException) {
            android.widget.Toast.makeText(context, "Pengenalan suara tidak tersedia. Gunakan input manual.", android.widget.Toast.LENGTH_LONG).show()
        }
    }
}
