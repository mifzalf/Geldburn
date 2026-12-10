package com.geldburn.app.ui.overview

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.geldburn.app.data.LedgerEntry
import com.geldburn.app.ui.LocalAmountsHidden
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

class ReportRegressionTest {
    @get:Rule val compose = createComposeRule()

    @Test fun otherCategoriesRenderAndOpenEditing() {
        val today = LocalDate.now()
        val entries = listOf(true, false).map { LedgerEntry(income = it, category = "Lainnya", amount = 1234, note = if (it) "Masuk uji" else "Keluar uji", date = today.toString()) }
        var edited: LedgerEntry? = null
        compose.setContent { MaterialTheme {
            Column {
                Glyph("unknown-category", Modifier.size(24.dp))
                ReportTransactions("Bulanan", entries, today, onEdit = { edited = it })
            }
        } }
        compose.onNodeWithText("Masuk uji").performClick()
        compose.runOnIdle { assertEquals(entries.first(), edited) }
        compose.onNodeWithText("Keluar uji").assertExists()
    }

    @Test fun reportPrivacyHidesAmounts() {
        val today = LocalDate.now()
        compose.setContent { MaterialTheme {
            CompositionLocalProvider(LocalAmountsHidden provides true) {
                ReportTransactions("Bulanan", listOf(LedgerEntry(income = true, category = "Lainnya", amount = 1234, note = "Privasi uji", date = today.toString())), today, onEdit = {})
            }
        } }
        compose.onNodeWithText("••••••").assertExists()
        compose.onNodeWithText("+Rp1.234").assertDoesNotExist()
    }
}
