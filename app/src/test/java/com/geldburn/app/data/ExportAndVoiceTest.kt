package com.geldburn.app.data

import com.geldburn.app.ui.overview.parseVoice
import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream

class ExportAndVoiceTest {
    @Test fun voiceRequiresExplicitUnitAndExactPositiveAmount() {
        assertEquals(25000L, parseVoice("makan 25 ribu")?.amount)
        assertEquals(1500000L, parseVoice("bonus 1,5 juta")?.amount)
        assertNull(parseVoice("beli 2 kopi"))
        assertNull(parseVoice("nol rupiah"))
    }
    @Test fun excelIsZipAndUserTextIsNotFormula() {
        val output = ByteArrayOutputStream()
        ExcelExport.write(output, listOf(LedgerEntry(income = false, category = "Makan", amount = 100, note = "=1+1 & <x>", date = "2026-06-01")))
        val files = mutableMapOf<String, String>()
        ZipInputStream(output.toByteArray().inputStream()).use { zip ->
            while (true) { val entry = zip.nextEntry ?: break; files[entry.name] = zip.readBytes().toString(Charsets.UTF_8) }
        }
        assertTrue(files.containsKey("xl/workbook.xml"))
        assertTrue(files.getValue("xl/worksheets/sheet1.xml").contains("=1+1 &amp; &lt;x&gt;"))
        assertFalse(files.getValue("xl/worksheets/sheet1.xml").contains("<f>"))
    }
}
