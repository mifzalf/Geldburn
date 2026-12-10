package com.geldburn.app.data

import org.apache.poi.xssf.usermodel.XSSFWorkbook
import org.apache.poi.ss.usermodel.CellType
import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.time.LocalDate

class CompleteExportTest {
    @Test fun completeReportBalancesAndFormulaCachesAgree() {
        val account = SavingsAccount("a", "Laptop", 1000, false)
        fun entry(date: String, amount: Long, income: Boolean, savings: String? = null) = LedgerEntry(income = income, category = if (savings != null) "Simpanan" else if (income) "Gaji" else "Makan", amount = amount, note = "=1+1 & <aman>", date = date, savingsId = savings)
        val entries = listOf(entry("2026-05-31", 1000, true), entry("2026-06-01", 500, true), entry("2026-06-02", 100, false), entry("2026-06-03", 300, false, "a"), entry("2026-06-04", 50, true, "a"), entry("2026-06-20", 200, false), entry("2026-07-01", 900, true))
        val out = ByteArrayOutputStream()
        ExcelExport.write(out, entries, listOf(account), LocalDate.parse("2026-06-01"), LocalDate.parse("2026-06-30"), "Gajian", LocalDate.parse("2026-06-10"))
        XSSFWorkbook(out.toByteArray().inputStream()).use { book ->
            assertEquals(2, book.numberOfSheets)
            assertEquals("Laporan Keuangan", book.getSheetName(0))
            assertEquals("Simpanan", book.getSheetName(1))
            val report = book.getSheetAt(0)
            fun value(label: String): Double = report.first { it.getCell(0)?.toString() == label }.getCell(1).numericCellValue
            assertEquals(1000.0, value("Saldo awal utama"), 0.0)
            assertEquals(500.0, value("Pemasukan"), 0.0)
            assertEquals(300.0, value("Pengeluaran"), 0.0)
            assertEquals(1150.0, value("Saldo utama sekarang"), 0.0)
            assertEquals(250.0, value("Saldo tabungan sekarang"), 0.0)
            assertEquals(950.0, value("Saldo akhir utama (proyeksi)"), 0.0)
            assertEquals(1400.0, value("Total dana sekarang"), 0.0)
            val evaluator = book.creationHelper.createFormulaEvaluator()
            book.forEach { sheet -> sheet.forEach { row -> row.forEach { cell ->
                if (cell.cellType == CellType.FORMULA) {
                    val cached = cell.numericCellValue
                    val calculated = evaluator.evaluate(cell)
                    assertEquals("${sheet.sheetName}!${cell.address}: ${cell.cellFormula}", CellType.NUMERIC, calculated.cellType)
                    assertEquals("${sheet.sheetName}!${cell.address}", cached, calculated.numberValue, 0.00001)
                }
            } } }
            val savingsRow = book.getSheetAt(1).getRow(6)
            assertEquals(250.0, savingsRow.getCell(2).numericCellValue, 0.0)
            assertEquals(0.25, savingsRow.getCell(4).numericCellValue, 0.0)
        }
    }

    @Test fun emptyReportHasValidZeroFormulas() {
        val out = ByteArrayOutputStream()
        ExcelExport.write(out, emptyList())
        XSSFWorkbook(out.toByteArray().inputStream()).use { book ->
            val evaluator = book.creationHelper.createFormulaEvaluator()
            book.forEach { sheet -> sheet.forEach { row -> row.forEach { cell ->
                if (cell.cellType == CellType.FORMULA) assertEquals(0.0, evaluator.evaluate(cell).numberValue, 0.0)
            } } }
        }
    }
}
