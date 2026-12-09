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
    val match = Regex("(?i)(?:rp\\s*)?(\\d+(?:[.,]\\d+)?)\\s*(juta|ribu|rb|ribu rupiah|rupiah|k)\\b").find(text) ?: return null
    val number = match.groupValues[1].replace(',', '.').toBigDecimalOrNull() ?: return null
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
