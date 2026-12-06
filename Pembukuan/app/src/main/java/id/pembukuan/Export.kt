package id.pembukuan

import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import java.io.OutputStream
import java.text.NumberFormat
import java.time.LocalDate
import java.util.Locale

fun rp(n: Long): String = "Rp " + NumberFormat.getInstance(Locale("id", "ID")).format(n)

private fun esc(s: String) = "\"" + s.replace("\"", "\"\"") + "\""

fun buildCsv(list: List<Trx>): String {
    val sb = StringBuilder("Tanggal,Jenis,Kategori,Catatan,Jumlah\n")
    for (t in list.sortedBy { it.date }) {
        sb.append(LocalDate.ofEpochDay(t.date)).append(',')
            .append(if (t.isIncome) "Pemasukan" else "Pengeluaran").append(',')
            .append(esc(t.category)).append(',')
            .append(esc(t.note)).append(',')
            .append(t.amount).append('\n')
    }
    return sb.toString()
}

fun buildPdf(title: String, list: List<Trx>, out: OutputStream) {
    val doc = PdfDocument()
    val normal = Paint().apply { textSize = 11f }
    val bold = Paint().apply { textSize = 14f; isFakeBoldText = true }
    var n = 1
    var page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, n).create())
    var c = page.canvas
    var y = 50f

    val inc = list.filter { it.isIncome }.sumOf { it.amount }
    val exp = list.filter { !it.isIncome }.sumOf { it.amount }

    c.drawText(title, 40f, y, bold); y += 26f
    c.drawText("Pemasukan   : " + rp(inc), 40f, y, normal); y += 16f
    c.drawText("Pengeluaran : " + rp(exp), 40f, y, normal); y += 16f
    c.drawText("Saldo       : " + rp(inc - exp), 40f, y, bold); y += 28f
    c.drawText("Tanggal", 40f, y, bold); c.drawText("Kategori / Catatan", 130f, y, bold)
    c.drawText("Jumlah", 440f, y, bold); y += 20f

    for (t in list.sortedBy { it.date }) {
        if (y > 800f) {
            doc.finishPage(page); n++
            page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, n).create())
            c = page.canvas; y = 50f
        }
        val desc = (t.category + if (t.note.isNotBlank()) " - " + t.note else "").take(50)
        c.drawText(LocalDate.ofEpochDay(t.date).toString(), 40f, y, normal)
        c.drawText(desc, 130f, y, normal)
        c.drawText((if (t.isIncome) "+" else "-") + rp(t.amount), 440f, y, normal)
        y += 17f
    }
    doc.finishPage(page)
    doc.writeTo(out)
    doc.close()
}
