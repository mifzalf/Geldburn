package com.geldburn.app.ui.overview

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

/** Group only the display; form state and saved Rupiah amounts remain plain digits. */
internal val rupiahInputTransformation = VisualTransformation { text ->
    val raw = text.text
    val grouped = raw.reversed().chunked(3).joinToString(".").reversed()
    val offsets = IntArray(raw.length + 1) { index ->
        index + (1..index).count { it < raw.length && (raw.length - it) % 3 == 0 }
    }
    TransformedText(AnnotatedString(grouped), object : OffsetMapping {
        override fun originalToTransformed(offset: Int): Int = offsets[offset.coerceIn(0, raw.length)]
        override fun transformedToOriginal(offset: Int): Int = grouped.take(offset.coerceIn(0, grouped.length)).count { it != '.' }
    })
}
