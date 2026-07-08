package com.colinho.tangible

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color as AColor
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.colinho.tangible.data.Category
import com.colinho.tangible.data.Record
import com.colinho.tangible.ui.money
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Generates a two-page A4 PDF wealth statement from the current records,
 * writes it to cache, and returns a share Intent. Uses only the Android SDK.
 */
object ReportGenerator {

    // A4 at 72dpi ≈ 595 x 842 points
    private const val W = 595
    private const val H = 842
    private const val MARGIN = 40f

    private val jade = AColor.rgb(0x2F, 0x6F, 0x5E)
    private val jadeDeep = AColor.rgb(0x1D, 0x47, 0x3C)
    private val ink = AColor.rgb(0x10, 0x22, 0x1B)
    private val slate = AColor.rgb(0x6F, 0x7A, 0x74)
    private val line = AColor.rgb(0xDC, 0xD6, 0xC8)
    private val gain = AColor.rgb(0x2F, 0x6F, 0x5E)
    private val loss = AColor.rgb(0xB1, 0x54, 0x3B)

    private val catColors = mapOf(
        Category.CASH to AColor.rgb(0x2F, 0x6F, 0x5E),
        Category.CPF to AColor.rgb(0xB6, 0x88, 0x3E),
        Category.INVESTMENT to AColor.rgb(0x5B, 0x7E, 0x9C),
        Category.INSURANCE to AColor.rgb(0xB1, 0x54, 0x3B),
        Category.PROPERTY to AColor.rgb(0x7A, 0x6F, 0x9C)
    )

    private val serif = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
    private val serifBold = Typeface.create(Typeface.SERIF, Typeface.BOLD)
    private val sans = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    private val sansBold = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)

    private fun paint(color: Int, size: Float, tf: Typeface, right: Boolean = false) = Paint().apply {
        this.color = color
        textSize = size
        typeface = tf
        isAntiAlias = true
        textAlign = if (right) Paint.Align.RIGHT else Paint.Align.LEFT
    }

    fun generate(context: Context, records: List<Record>): Intent {
        val now = Date()
        val stamp = SimpleDateFormat("d MMMM yyyy, h:mm a", Locale.ENGLISH).format(now)
        val fileStamp = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH).format(now)

        val doc = PdfDocument()
        drawSummary(doc, records, stamp)
        drawHoldings(doc, records, stamp)

        val file = File(context.cacheDir, "Tangible_Wealth_$fileStamp.pdf")
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Tangible Wealth Statement")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private fun contribByCategory(records: List<Record>, cat: Category) =
        records.filter { it.category == cat }.sumOf { it.netContribution() }

    private fun drawSummary(doc: PdfDocument, records: List<Record>, stamp: String) {
        val page = doc.startPage(PdfDocument.PageInfo.Builder(W, H, 1).create())
        val c = page.canvas
        val net = records.sumOf { it.netContribution() }
        val locked = records.filter {
            (it.category == Category.CPF && (it.subType == "SA" || it.subType == "MA")) ||
                (it.category == Category.CASH && it.subType == "SRS cash")
        }.sumOf { it.netContribution() }
        val liquid = net - locked

        // header band
        c.drawRect(0f, 0f, W.toFloat(), 118f, Paint().apply { color = jadeDeep })
        val paper = AColor.rgb(0xEE, 0xF3, 0xEF)
        c.drawText("TANGIBLE", MARGIN, 42f, paint(paper, 11f, sansBold).apply { letterSpacing = 0.22f })
        c.drawText("Wealth Statement", MARGIN, 74f, paint(paper, 24f, serifBold))
        c.drawText("Generated $stamp  ·  All figures in SGD", MARGIN, 98f, paint(AColor.rgb(0xCF, 0xE9, 0xD8), 10f, sans))

        var y = 158f
        c.drawText("TOTAL NET WORTH", MARGIN, y, paint(slate, 10f, sansBold).apply { letterSpacing = 0.14f })
        c.drawText(money(net), MARGIN, y + 34f, paint(jadeDeep, 32f, serifBold))
        // right split
        val rx = W - MARGIN
        c.drawText("Liquid  ${money(liquid)}", rx, y + 6f, paint(slate, 10.5f, sans, right = true))
        c.drawText("Locked (SA/MA/SRS)  ${money(locked)}", rx, y + 22f, paint(slate, 10.5f, sans, right = true))
        c.drawText("Records tracked  ${records.size}", rx, y + 38f, paint(slate, 10.5f, sans, right = true))
        y += 56f
        c.drawLine(MARGIN, y, W - MARGIN, y, Paint().apply { color = line; strokeWidth = 2f })

        // allocation bar
        y += 28f
        c.drawText("Allocation by category", MARGIN, y, paint(jadeDeep, 13f, serifBold))
        y += 12f
        val barW = W - 2 * MARGIN
        var bx = MARGIN
        Category.entries.forEach { cat ->
            val v = contribByCategory(records, cat)
            if (v > 0 && net > 0) {
                val w = (v / net * barW).toFloat()
                c.drawRect(bx, y, bx + w, y + 12f, Paint().apply { color = catColors[cat]!! })
                bx += w
            }
        }

        // table
        y += 40f
        c.drawText("CATEGORY", MARGIN, y, paint(slate, 9f, sansBold))
        c.drawText("VALUE", W - MARGIN - 90f, y, paint(slate, 9f, sansBold, right = true).apply { textAlign = Paint.Align.RIGHT })
        c.drawText("SHARE", W - MARGIN, y, paint(slate, 9f, sansBold, right = true))
        y += 6f
        c.drawLine(MARGIN, y, W - MARGIN, y, Paint().apply { color = line; strokeWidth = 1f })
        y += 20f

        Category.entries.forEach { cat ->
            val v = contribByCategory(records, cat)
            val pct = if (net > 0) (v / net * 100).toInt() else 0
            c.drawCircle(MARGIN + 5f, y - 4f, 4.5f, Paint().apply { color = catColors[cat]!!; isAntiAlias = true })
            c.drawText(catLabel(cat), MARGIN + 16f, y, paint(ink, 12.5f, sansBold))
            c.drawText(money(v), W - MARGIN - 90f, y, paint(ink, 12.5f, sans, right = true).apply { textAlign = Paint.Align.RIGHT })
            c.drawText("$pct%", W - MARGIN, y, paint(slate, 11f, sans, right = true))
            y += 22f
        }
        c.drawLine(MARGIN, y - 8f, W - MARGIN, y - 8f, Paint().apply { color = line; strokeWidth = 2f })
        c.drawText("Total net worth", MARGIN, y + 8f, paint(jadeDeep, 13f, serifBold))
        c.drawText(money(net), W - MARGIN, y + 8f, paint(jadeDeep, 13f, serifBold, right = true))

        // footnote
        val note = "Net worth = cash + CPF + investments + insurance surrender value + (property valuation − mortgage). " +
            "Insurance sum assured is protection and is not included. Personal record generated by Tangible; not financial advice."
        drawWrapped(c, note, MARGIN, H - 70f, W - 2 * MARGIN, paint(slate, 9f, sans), 12f)

        doc.finishPage(page)
    }

    private fun drawHoldings(doc: PdfDocument, records: List<Record>, stamp: String) {
        val page = doc.startPage(PdfDocument.PageInfo.Builder(W, H, 2).create())
        val c = page.canvas
        var y = 54f
        c.drawText("Holdings breakdown", MARGIN, y, paint(jadeDeep, 15f, serifBold))
        y += 24f

        for (cat in Category.entries) {
            val items = records.filter { it.category == cat }
            if (items.isEmpty()) continue
            val catTotal = items.sumOf { it.netContribution() }

            if (y > H - 90f) { // simple overflow guard
                c.drawText("… continued (open app for full detail)", MARGIN, y, paint(slate, 10f, sans))
                break
            }

            c.drawText(catLabel(cat), MARGIN, y, paint(ink, 12f, sansBold))
            c.drawText(money(catTotal), W - MARGIN, y, paint(jadeDeep, 12f, serifBold, right = true))
            y += 6f
            c.drawLine(MARGIN, y, W - MARGIN, y, Paint().apply { color = line; strokeWidth = 1f })
            y += 16f

            val show = items.take(8)
            for (r in show) {
                if (y > H - 70f) break
                c.drawText(r.name, MARGIN, y, paint(ink, 11f, sans))
                val sub = holdingSub(r)
                if (sub.isNotEmpty())
                    c.drawText(sub, MARGIN, y + 12f, paint(slate, 9.5f, sans))
                c.drawText(money(r.netContribution()), W - MARGIN, y, paint(ink, 11f, sans, right = true))
                gainPct(r)?.let { (txt, up) ->
                    c.drawText(txt, W - MARGIN, y + 12f, paint(if (up) gain else loss, 9.5f, sansBold, right = true))
                }
                y += if (sub.isEmpty()) 18f else 28f
            }
            if (items.size > show.size) {
                val rest = items.drop(show.size).sumOf { it.netContribution() }
                c.drawText("+ ${items.size - show.size} more", MARGIN, y, paint(slate, 10f, sans))
                c.drawText(money(rest), W - MARGIN, y, paint(slate, 10f, sans, right = true))
                y += 18f
            }
            y += 12f
        }

        c.drawText(
            "Tangible · Wealth Statement · Generated $stamp · Private & confidential",
            MARGIN, H - 40f, paint(slate, 9f, sans)
        )
        doc.finishPage(page)
    }

    private fun catLabel(cat: Category): String = when (cat) {
        Category.INSURANCE -> "Insurance (cash value)"
        Category.PROPERTY -> "Properties (net equity)"
        else -> cat.label
    }

    private fun holdingSub(r: Record): String {
        val parts = mutableListOf<String>()
        if (r.subType.isNotBlank()) parts += r.subType
        when (r.category) {
            Category.INVESTMENT -> {
                r.shares?.let { parts += "${trimNum(it)} sh" }
                if (r.accountNo.isNotBlank()) parts += r.accountNo
                r.investedCost?.let { parts += "cost ${money(it)}" }
            }
            Category.INSURANCE -> r.sumAssured?.let { if (it > 0) parts += "assured ${money(it)}" }
            Category.PROPERTY -> r.mortgage?.let { if (it > 0) parts += "− mortgage ${money(it)}" }
            else -> if (r.note.isNotBlank()) parts += r.note
        }
        return parts.joinToString(" · ")
    }

    private fun gainPct(r: Record): Pair<String, Boolean>? {
        val cost = r.investedCost ?: return null
        if (cost <= 0) return null
        val pct = (r.value - cost) / cost * 100
        val up = pct >= 0
        return "${if (up) "▲" else "▼"}${Math.abs(pct.toInt())}%" to up
    }

    private fun trimNum(d: Double): String =
        if (d == d.toLong().toDouble()) "%,d".format(d.toLong()) else d.toString()

    private fun drawWrapped(c: Canvas, text: String, x: Float, y: Float, maxW: Float, p: Paint, lh: Float) {
        val words = text.split(" ")
        var lineStr = ""
        var yy = y
        for (w in words) {
            val test = if (lineStr.isEmpty()) w else "$lineStr $w"
            if (p.measureText(test) > maxW) {
                c.drawText(lineStr, x, yy, p)
                yy += lh
                lineStr = w
            } else lineStr = test
        }
        if (lineStr.isNotEmpty()) c.drawText(lineStr, x, yy, p)
    }
}
