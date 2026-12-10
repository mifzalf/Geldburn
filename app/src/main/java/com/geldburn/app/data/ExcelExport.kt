package com.geldburn.app.data

import java.io.OutputStream
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Two-sheet, offline OOXML report. Formula caches keep previews useful before Excel recalculates. */
object ExcelExport {
    private data class Cell(val value: Any, val style: Int = 0, val formula: String? = null)
    private class Sheet {
        val rows = mutableListOf<List<Cell>>()
        fun row(vararg values: Any): Int { rows += values.map { if (it is Cell) it else Cell(it) }; return rows.size }
        fun heading(vararg labels: String) = row(*labels.map { Cell(it, 1) }.toTypedArray())
        fun money(value: Long, formula: String? = null) = Cell(value, 2, formula)
        fun xml(): String = """<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetViews><sheetView workbookViewId="0"><pane ySplit="4" topLeftCell="A5" activePane="bottomLeft" state="frozen"/></sheetView></sheetViews><cols><col min="1" max="1" width="32" customWidth="1"/><col min="2" max="12" width="23" customWidth="1"/></cols><sheetData>""" + rows.mapIndexed { index, cells ->
            "<row r=\"${index + 1}\">" + cells.mapIndexed { col, cell ->
                val ref = "${('A'.code + col).toChar()}${index + 1}"
                val start = "<c r=\"$ref\" s=\"${cell.style}\""
                if (cell.value is Number) "$start>${cell.formula?.let { "<f>${escape(it)}</f>" }.orEmpty()}<v>${cell.value}</v></c>"
                else "$start t=\"inlineStr\"><is><t xml:space=\"preserve\">${escape(cell.value.toString())}</t></is></c>"
            }.joinToString("") + "</row>"
        }.joinToString("") + "</sheetData></worksheet>"
    }
    private fun escape(s: String) = s.filter { it == '\n' || it == '\t' || it == '\r' || it >= ' ' && it != '\uFFFE' && it != '\uFFFF' }.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")

    fun write(output: OutputStream, entries: List<LedgerEntry>, accounts: List<SavingsAccount> = emptyList(),
        start: LocalDate = LocalDate.now().withDayOfMonth(1), end: LocalDate = LocalDate.now(),
        rangeName: String = "Rentang laporan", today: LocalDate = LocalDate.now(), exportedAt: LocalDateTime = LocalDateTime.now()) {
        require(start <= end)
        val ordered = entries.sortedWith(compareBy<LedgerEntry> { it.date }.thenBy { it.createdAt }.thenBy { it.id })
        val selected = ordered.filter { it.date >= start.toString() && it.date <= end.toString() }
        val names = accounts.associate { it.id to it.name }
        fun mainBalance(date: LocalDate) = LedgerMath.balance(entries, date)
        fun saved(id: String?, date: LocalDate) = -LedgerMath.balance(entries.filter { it.savingsId != null && (id == null || it.savingsId == id) }, date)
        fun sum(rows: List<LedgerEntry>, income: Boolean, transfer: Boolean) = rows.filter { it.income == income && (it.savingsId != null) == transfer }.fold(0L) { a, e -> Math.addExact(a, e.amount) }
        val report = Sheet()
        val savings = Sheet()
        report.heading("LAPORAN KEUANGAN · GELDBURN")
        report.row("Rentang", rangeName, start.toString(), end.toString())
        report.row("Diekspor", exportedAt.toString(), "Saldo sekarang per", today.toString())
        report.row("Sumber", "Snapshot data lokal Geldburn. Semua jenis transaksi; filter layar tidak membatasi ekspor.")
        report.row("Keterangan", "Setor/tarik bukan pemasukan/pengeluaran. Nilai awal dan sekarang adalah snapshot, bukan input transaksi.")
        report.row("Jadwal", "Tanggal setelah hari ini belum memengaruhi saldo sekarang. Saldo akhir masa depan adalah proyeksi.")
        report.row("Privasi", "File memuat nominal lengkap, termasuk saat privasi nominal aplikasi aktif. Simpan dengan aman.")
        report.heading("RINGKASAN", "Rupiah")
        val opening = mainBalance(start.minusDays(1))
        val openingRow = report.row(if (start > today) "Saldo awal utama (proyeksi)" else "Saldo awal utama", report.money(opening))
        val incomeRow = report.row("Pemasukan", report.money(sum(selected, true, false)))
        val expenseRow = report.row("Pengeluaran", report.money(sum(selected, false, false)))
        report.row("Selisih pemasukan–pengeluaran", report.money(sum(selected, true, false) - sum(selected, false, false), "B$incomeRow-B$expenseRow"))
        val depositRow = report.row("Setor ke tabungan", report.money(sum(selected, false, true)))
        val withdrawalRow = report.row("Tarik dari tabungan", report.money(sum(selected, true, true)))
        report.row(if (end > today) "Saldo akhir utama (proyeksi)" else "Saldo akhir utama", report.money(mainBalance(end), "B$openingRow+B$incomeRow-B$expenseRow-B$depositRow+B$withdrawalRow"))
        val currentRow = report.row("Saldo utama sekarang", report.money(mainBalance(today)))
        val savedRow = report.row("Saldo tabungan sekarang", report.money(saved(null, today)))
        report.row("Total dana sekarang", report.money(Math.addExact(mainBalance(today), saved(null, today)), "B$currentRow+B$savedRow"))
        report.row("Jumlah transaksi rentang", selected.size)
        report.row("Jumlah transaksi terjadwal", selected.count { it.date > today.toString() })
        report.row()
        report.heading("DETAIL TRANSAKSI", "Jenis", "Kategori", "Catatan", "Masuk utama", "Keluar utama", "Saldo utama berjalan", "Status tanggal", "Tabungan", "ID transaksi")
        val first = report.rows.size + 1
        var balance = opening
        selected.forEach { e ->
            balance = if (e.income) Math.addExact(balance, e.amount) else Math.subtractExact(balance, e.amount)
            val r = report.rows.size + 1
            report.row(e.date, if (e.savingsId != null) { if (e.income) "Tarik tabungan" else "Setor tabungan" } else if (e.income) "Pemasukan" else "Pengeluaran", e.category, e.note,
                report.money(if (e.income) e.amount else 0), report.money(if (!e.income) e.amount else 0),
                report.money(balance, "${if (r == first) "B$openingRow" else "G${r - 1}"}+E$r-F$r"),
                if (e.date > today.toString()) "Terjadwal / proyeksi" else "Tercatat", names[e.savingsId].orEmpty(), e.id)
        }
        if (selected.isEmpty()) report.row("Tidak ada transaksi dalam rentang.")
        val last = maxOf(first, first + selected.size - 1)
        fun sumif(type: String, column: String) = "SUMIF(B$first:B$last,\"$type\",$column$first:$column$last)"
        listOf(Triple(incomeRow, "Pemasukan", "E"), Triple(expenseRow, "Pengeluaran", "F"), Triple(depositRow, "Setor tabungan", "F"), Triple(withdrawalRow, "Tarik tabungan", "E")).forEach { (r, type, col) ->
            val row = report.rows[r - 1]
            report.rows[r - 1] = listOf(row[0], row[1].copy(formula = sumif(type, col)))
        }
        report.row()
        report.heading("REKAP KATEGORI", "Jenis", "Total Rupiah", "Jumlah transaksi")
        selected.filter { it.savingsId == null }.groupBy { it.income to it.category }.toSortedMap(compareBy<Pair<Boolean, String>> { !it.first }.thenBy { it.second }).forEach { (key, rows) ->
            val r = report.rows.size + 1
            val col = if (key.first) "E" else "F"
            val total = rows.fold(0L) { a, e -> Math.addExact(a, e.amount) }
            report.row(key.second, if (key.first) "Pemasukan" else "Pengeluaran", report.money(total, "SUMIFS($col$first:$col$last,C$first:C$last,A$r,B$first:B$last,B$r)"), rows.size)
        }
        report.row()
        report.heading("REKAP HARIAN", "Pemasukan", "Pengeluaran", "Setor", "Tarik", "Saldo akhir hari")
        selected.groupBy { it.date }.forEach { (date, rows) ->
            val r = report.rows.size + 1
            fun daily(type: String, col: String) = "SUMIFS($col$first:$col$last,A$first:A$last,A$r,B$first:B$last,\"$type\")"
            report.row(date, report.money(sum(rows, true, false), daily("Pemasukan", "E")), report.money(sum(rows, false, false), daily("Pengeluaran", "F")),
                report.money(sum(rows, false, true), daily("Setor tabungan", "F")), report.money(sum(rows, true, true), daily("Tarik tabungan", "E")),
                report.money(mainBalance(LocalDate.parse(date)), "B$openingRow+SUMIF(A$first:A$last,\"<=\"&A$r,E$first:E$last)-SUMIF(A$first:A$last,\"<=\"&A$r,F$first:F$last)"))
        }
        savings.heading("SIMPANAN · GELDBURN")
        savings.row("Rentang", rangeName, start.toString(), end.toString())
        savings.row("Saldo sekarang per", today.toString(), "Diekspor", exportedAt.toString())
        savings.row("Keterangan", "Semua tujuan, termasuk arsip. Saldo sekarang tidak memasukkan jadwal masa depan.")
        savings.row("Status", "Status arsip adalah status saat ekspor. Saldo akhir rentang masa depan adalah proyeksi.")
        savings.heading("Nama tabungan", "Target", "Saldo sekarang", "Sisa target", "Pencapaian", "Status", if (start > today) "Saldo awal (proyeksi)" else "Saldo awal", "Setor rentang", "Tarik rentang", if (end > today) "Saldo akhir (proyeksi)" else "Saldo akhir", "ID tabungan")
        val accountFirst = savings.rows.size + 1
        accounts.forEach { a ->
            val r = savings.rows.size + 1
            val rows = selected.filter { it.savingsId == a.id }
            val current = saved(a.id, today)
            val initial = saved(a.id, start.minusDays(1))
            savings.row(a.name, savings.money(a.target), savings.money(current), savings.money(maxOf(0L, a.target - current), "MAX(0,B$r-C$r)"), Cell(current.toDouble() / a.target, 3, "IFERROR(C$r/B$r,0)"), if (a.archived) "Diarsipkan" else if (current >= a.target) "Tercapai" else "Aktif", savings.money(initial), savings.money(sum(rows, false, true)), savings.money(sum(rows, true, true)), savings.money(saved(a.id, end), "G$r+H$r-I$r"), a.id)
        }
        val accountLast = savings.rows.size
        if (accounts.isEmpty()) savings.row("Belum ada tabungan.")
        savings.row()
        savings.heading("TOTAL SIMPANAN", "Target", "Saldo sekarang", "Sisa target", "", "", "Saldo awal", "Setor", "Tarik", "Saldo akhir")
        savings.row("Semua tujuan", *listOf("B", "C", "D", "E", "F", "G", "H", "I", "J").map { col ->
            if (col == "E" || col == "F") Cell("") else {
                val index = col[0] - 'A'
                val value = if (accounts.isEmpty()) 0L else (accountFirst..accountLast).sumOf { (savings.rows[it - 1][index].value as Number).toLong() }
                savings.money(value, if (accounts.isEmpty()) "0" else "SUM($col$accountFirst:$col$accountLast)")
            }
        }.toTypedArray())
        savings.row()
        savings.heading("MUTASI TABUNGAN", "Nama tabungan", "Jenis", "Catatan", "Setor", "Tarik", "Saldo berjalan", "Status tanggal", "ID tabungan", "ID transaksi")
        val mutationFirst = savings.rows.size + 1
        val balances = accounts.associate { it.id to saved(it.id, start.minusDays(1)) }.toMutableMap()
        val previous = mutableMapOf<String, Int>()
        selected.filter { it.savingsId != null }.forEach { e ->
            val id = requireNotNull(e.savingsId)
            val r = savings.rows.size + 1
            val a = accounts.indexOfFirst { it.id == id }
            require(a >= 0) { "Tabungan transaksi tidak ditemukan." }
            val value = Math.addExact(balances.getValue(id), if (e.income) -e.amount else e.amount)
            val base = previous[id]?.let { "G$it" } ?: "G${accountFirst + a}"
            savings.row(e.date, names.getValue(id), if (e.income) "Tarik" else "Setor", e.note, savings.money(if (!e.income) e.amount else 0), savings.money(if (e.income) e.amount else 0), savings.money(value, "$base+E$r-F$r"), if (e.date > today.toString()) "Terjadwal / proyeksi" else "Tercatat", id, e.id)
            balances[id] = value; previous[id] = r
        }
        if (savings.rows.size < mutationFirst) savings.row("Tidak ada mutasi dalam rentang.")
        val mutationLast = savings.rows.size
        accounts.indices.forEach { index ->
            val r = accountFirst + index
            savings.rows[r - 1] = savings.rows[r - 1].mapIndexed { col, cell ->
                if (col == 7 || col == 8) cell.copy(formula = "SUMIF(I$mutationFirst:I$mutationLast,K$r,${if (col == 7) "E" else "F"}$mutationFirst:${if (col == 7) "E" else "F"}$mutationLast)") else cell
            }
        }
        ZipOutputStream(output).use { zip ->
            fun file(name: String, text: String) { zip.putNextEntry(ZipEntry(name)); zip.write(text.toByteArray(Charsets.UTF_8)); zip.closeEntry() }
            file("[Content_Types].xml", """<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/><Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>""" + (1..2).joinToString("") { """<Override PartName="/xl/worksheets/sheet$it.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>""" } + "</Types>")
            file("_rels/.rels", """<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/></Relationships>""")
            file("xl/workbook.xml", """<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><sheets><sheet name="Laporan Keuangan" sheetId="1" r:id="rId1"/><sheet name="Simpanan" sheetId="2" r:id="rId2"/></sheets><calcPr calcId="191029" fullCalcOnLoad="1"/></workbook>""")
            file("xl/_rels/workbook.xml.rels", """<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/><Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet2.xml"/><Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/></Relationships>""")
            file("xl/styles.xml", """<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><numFmts count="1"><numFmt numFmtId="164" formatCode="&quot;Rp&quot; #,##0;[Red](&quot;Rp&quot; #,##0);&quot;Rp&quot; 0"/></numFmts><fonts count="2"><font><sz val="11"/><name val="Arial"/></font><font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Arial"/></font></fonts><fills count="3"><fill><patternFill patternType="none"/></fill><fill><patternFill patternType="gray125"/></fill><fill><patternFill patternType="solid"><fgColor rgb="FF72509A"/><bgColor indexed="64"/></patternFill></fill></fills><borders count="1"><border/></borders><cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs><cellXfs count="4"><xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/><xf numFmtId="0" fontId="1" fillId="2" borderId="0" xfId="0" applyAlignment="1"><alignment wrapText="1"/></xf><xf numFmtId="164" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1"/><xf numFmtId="10" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1"/></cellXfs><cellStyles count="1"><cellStyle name="Normal" xfId="0" builtinId="0"/></cellStyles></styleSheet>""")
            file("xl/worksheets/sheet1.xml", report.xml())
            file("xl/worksheets/sheet2.xml", savings.xml())
        }
    }
}
