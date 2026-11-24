package com.erol.allreader.engine

import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction

/**
 * Dosya adı ve MIME türü işe yaramadığında (uzantısız indirme, `application/octet-stream`) biçimi
 * içeriğinden bulur. Hiçbir şey okumaz: çağıran ilk baytları ve ZIP ise girdi adlarını verir.
 */
object FormatSniffer {
    /** Çağıranın okuması gereken baş kısım uzunluğu. */
    const val HEAD_BYTES = 4096

    private val imageExt = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp")

    fun sniff(head: ByteArray, zipEntryNames: List<String> = emptyList()): DocumentFormat? {
        if (head.isEmpty()) return null
        if (head.startsWith("%PDF")) return DocumentFormat.PDF
        if (head.size >= 4 && head[0] == 0x50.toByte() && head[1] == 0x4B.toByte() && head[2] == 3.toByte() && head[3] == 4.toByte()) {
            return sniffZip(head, zipEntryNames)
        }
        if (head.size >= 68 && String(head, 60, 8, Charsets.ISO_8859_1) == "BOOKMOBI") return DocumentFormat.MOBI
        if (head.startsWith("{\\rtf")) return DocumentFormat.RTF
        if (isImage(head)) return DocumentFormat.IMAGE
        return sniffText(head)
    }

    private fun sniffZip(head: ByteArray, entries: List<String>): DocumentFormat? {
        val names = entries.map { it.lowercase() }
        val headText = String(head, Charsets.ISO_8859_1)
        return when {
            "word/document.xml" in names -> DocumentFormat.DOCX
            "xl/workbook.xml" in names -> DocumentFormat.XLSX
            "ppt/presentation.xml" in names -> DocumentFormat.PPTX
            "application/epub+zip" in headText || "meta-inf/container.xml" in names && names.any { it.endsWith(".opf") } ->
                DocumentFormat.EPUB
            "content.xml" in names && "application/vnd.oasis.opendocument.text" in headText -> DocumentFormat.ODT
            "content.xml" in names && "application/vnd.oasis.opendocument.spreadsheet" in headText -> DocumentFormat.ODS
            "content.xml" in names && "application/vnd.oasis.opendocument.presentation" in headText -> DocumentFormat.ODP
            names.isNotEmpty() && names.count { it.substringAfterLast('.', "") in imageExt } * 2 >= names.size ->
                DocumentFormat.CBZ
            else -> null
        }
    }

    private fun isImage(h: ByteArray): Boolean = when {
        h.size >= 3 && h[0] == 0xFF.toByte() && h[1] == 0xD8.toByte() && h[2] == 0xFF.toByte() -> true
        h.size >= 4 && h[0] == 0x89.toByte() && h[1] == 0x50.toByte() && h[2] == 0x4E.toByte() && h[3] == 0x47.toByte() -> true
        h.startsWith("GIF87a") || h.startsWith("GIF89a") -> true
        h.size >= 12 && h.startsWith("RIFF") && String(h, 8, 4, Charsets.ISO_8859_1) == "WEBP" -> true
        // BMP: "BM" ve ayrılmış 4 bayt sıfır (düz metin "BM..." ile karışmasın).
        h.size >= 10 && h[0] == 'B'.code.toByte() && h[1] == 'M'.code.toByte() && (6..9).all { h[it] == 0.toByte() } -> true
        else -> false
    }

    private fun sniffText(head: ByteArray): DocumentFormat? {
        if (head.any { it == 0.toByte() }) return null
        var start = 0
        if (head.size >= 3 && head[0] == 0xEF.toByte() && head[1] == 0xBB.toByte() && head[2] == 0xBF.toByte()) start = 3
        while (start < head.size && head[start].toInt().toChar().isWhitespace()) start++
        val lead = String(head, start, minOf(head.size - start, 600), Charsets.ISO_8859_1).lowercase()
        when {
            "<fictionbook" in lead -> return DocumentFormat.FB2
            lead.startsWith("<svg") || lead.startsWith("<?xml") && "<svg" in lead -> return DocumentFormat.SVG
            lead.startsWith("<!doctype html") || lead.startsWith("<html") -> return DocumentFormat.HTML
        }
        return if (isValidUtf8(head)) DocumentFormat.TXT else null
    }

    /** Sonda yarım kalmış çok baytlı karaktere (en çok 3 bayt) hoşgörülüdür. */
    private fun isValidUtf8(bytes: ByteArray): Boolean {
        for (cut in 0..3) {
            if (cut > bytes.size) return false
            val decoder = Charsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
            if (runCatching { decoder.decode(ByteBuffer.wrap(bytes, 0, bytes.size - cut)) }.isSuccess) return true
        }
        return false
    }

    private fun ByteArray.startsWith(prefix: String): Boolean =
        size >= prefix.length && prefix.indices.all { this[it] == prefix[it].code.toByte() }
}
