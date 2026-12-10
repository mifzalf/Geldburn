package com.geldburn.app.data

import com.geldburn.app.ui.overview.parseVoice
import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream

class ExportAndVoiceTest {
    @Test fun voiceRequiresExplicitUnitAndExactPositiveAmount() {
        assertEquals(25000L, parseVoice("makan 25 ribu")?.amount)
        assertEquals(25000L, parseVoice("makan 25.000 rupiah")?.amount)
        assertEquals(1250000L, parseVoice("gaji 1.250.000 rupiah")?.amount)
        assertEquals(1500000L, parseVoice("bonus 1,5 juta")?.amount)
        assertNull(parseVoice("beli 2 kopi"))
        assertNull(parseVoice("nol rupiah"))
    }
    @Test fun trailingAmountNeedsNoCurrencyUnit() {
        assertEquals(5000L, parseVoice("ayam goreng 5000")?.amount)
        assertEquals("ayam goreng", parseVoice("ayam goreng 5000")?.note)
        assertEquals(5000L, parseVoice("ayam goreng 5.000")?.amount)
        assertNull(parseVoice("beli 2 kopi"))
        assertNull(parseVoice("ayam goreng 0"))
    }
    @Test fun spokenIndonesianAmounts() {
        mapOf("makan dua puluh lima ribu" to 25000L, "gaji dua juta lima ratus ribu" to 2500000L, "belanja seratus dua puluh lima ribu" to 125000L, "parkir seribu rupiah" to 1000L, "bonus sebelas juta" to 11000000L).forEach { (text, amount) -> assertEquals(text, amount, parseVoice(text)?.amount) }
        assertEquals("makan", parseVoice("makan dua puluh lima ribu rupiah")?.note)
        assertNull(parseVoice("beli dua kopi"))
    }
    @Test fun excelIsZipAndUserTextIsNotFormula() {
        val output = ByteArrayOutputStream()
        ExcelExport.write(output, listOf(LedgerEntry(income = false, category = "Makan", amount = 100, note = "=1+1 & <x>", date = "2026-06-01")), start = java.time.LocalDate.parse("2026-06-01"), end = java.time.LocalDate.parse("2026-06-30"))
        val files = mutableMapOf<String, String>()
        ZipInputStream(output.toByteArray().inputStream()).use { zip ->
            while (true) { val entry = zip.nextEntry ?: break; files[entry.name] = zip.readBytes().toString(Charsets.UTF_8) }
        }
        assertTrue(files.containsKey("xl/workbook.xml"))
        assertTrue(files.getValue("xl/worksheets/sheet1.xml").contains("=1+1 &amp; &lt;x&gt;"))
        assertFalse(files.getValue("xl/worksheets/sheet1.xml").contains("<f>1+1"))
        assertTrue(files.getValue("xl/workbook.xml").contains("Simpanan"))
        assertTrue(files.containsKey("xl/worksheets/sheet2.xml"))
    }
}
