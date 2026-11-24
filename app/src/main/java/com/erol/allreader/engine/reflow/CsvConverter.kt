package com.erol.allreader.engine.reflow

/** CSV/TSV → HTML tablo. İlk satır başlık sayılır; ayırıcı (`,` `;` sekme) ilk satırdan anlaşılır. */
object CsvConverter {
    const val MAX_CHARS = 2_000_000
    const val MAX_ROWS = 10_000

    fun toHtml(text: String): String {
        val input = text.removePrefix("\uFEFF")
        if (input.isBlank()) return "<p class=\"note\">Boş dosya</p>"
        val truncatedByChars = input.length > MAX_CHARS
        val body = if (truncatedByChars) input.substring(0, MAX_CHARS).substringBeforeLast('\n') else input
        val rows = parse(body, detectDelimiter(body))
        val truncated = truncatedByChars || rows.size > MAX_ROWS
        val shown = if (rows.size > MAX_ROWS) rows.subList(0, MAX_ROWS) else rows
        val columns = shown.maxOf { it.size }.coerceAtLeast(1)
        val sb = StringBuilder(body.length * 2)
        sb.append("<div class=\"table-wrap\"><table class=\"sheet-table\">")
        shown.forEachIndexed { index, row ->
            val tag = if (index == 0) "th" else "td"
            sb.append("<tr>")
            for (c in 0 until columns) {
                sb.append('<').append(tag).append('>')
                sb.append(cell(row.getOrElse(c) { "" }))
                sb.append("</").append(tag).append('>')
            }
            sb.append("</tr>")
        }
        sb.append("</table></div>")
        if (truncated) sb.append("<p class=\"note\">Dosya büyük: ilk bölümü gösteriliyor.</p>")
        return sb.toString()
    }

    private fun cell(raw: String): String = PlainTextConverter.escape(raw).replace("\r\n", "\n").replace("\n", "<br>")

    private fun detectDelimiter(text: String): Char {
        val firstLine = text.lineSequence().first()
        return charArrayOf(',', ';', '\t').maxBy { d -> firstLine.count { it == d } }.takeIf { d -> firstLine.any { it == d } } ?: ','
    }

    /** RFC 4180'e yakın: tırnaklı alan ayırıcı ve satır sonu taşıyabilir, `""` bir tırnaktır. */
    private fun parse(text: String, delimiter: Char): List<List<String>> {
        val rows = ArrayList<List<String>>()
        var row = ArrayList<String>()
        val field = StringBuilder()
        var quoted = false
        var i = 0
        fun endField() {
            row.add(field.toString())
            field.setLength(0)
        }
        fun endRow() {
            endField()
            if (!(row.size == 1 && row[0].isEmpty())) rows.add(row)
            row = ArrayList()
        }
        while (i < text.length) {
            val c = text[i]
            when {
                quoted && c == '"' && i + 1 < text.length && text[i + 1] == '"' -> { field.append('"'); i++ }
                quoted && c == '"' -> quoted = false
                quoted -> field.append(c)
                c == '"' && field.isEmpty() -> quoted = true
                c == delimiter -> endField()
                c == '\r' && i + 1 < text.length && text[i + 1] == '\n' -> { endRow(); i++ }
                c == '\n' || c == '\r' -> endRow()
                else -> field.append(c)
            }
            i++
        }
        if (field.isNotEmpty() || row.isNotEmpty()) endRow()
        return rows
    }
}
