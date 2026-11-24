package com.erol.allreader.engine

/** Dosyanın hangi okuma motoruna gideceği. */
enum class Engine { PAGE, REFLOW }

enum class DocumentFormat(val engine: Engine, val label: String, vararg val extensions: String) {
    PDF(Engine.PAGE, "PDF", "pdf"),
    CBZ(Engine.PAGE, "CBZ", "cbz"),
    EPUB(Engine.PAGE, "EPUB", "epub"),
    MOBI(Engine.PAGE, "MOBI", "mobi", "azw", "prc"),
    FB2(Engine.PAGE, "FB2", "fb2"),
    XPS(Engine.PAGE, "XPS", "xps", "oxps"),
    SVG(Engine.PAGE, "SVG", "svg"),
    IMAGE(Engine.PAGE, "Görsel", "jpg", "jpeg", "png", "webp", "gif", "bmp"),
    TXT(Engine.REFLOW, "TXT", "txt"),
    MARKDOWN(Engine.REFLOW, "MD", "md", "markdown"),
    DOCX(Engine.REFLOW, "DOCX", "docx"),
    XLSX(Engine.REFLOW, "XLSX", "xlsx"),
    PPTX(Engine.REFLOW, "PPTX", "pptx"),
    HTML(Engine.REFLOW, "HTML", "html", "htm", "xhtml"),
    RTF(Engine.REFLOW, "RTF", "rtf"),
    CSV(Engine.REFLOW, "CSV", "csv", "tsv"),
    ODT(Engine.REFLOW, "ODT", "odt"),
    ODS(Engine.REFLOW, "ODS", "ods"),
    ODP(Engine.REFLOW, "ODP", "odp");

    /** Yeniden akışlı kitaplar: sayfa motoru bunları açarken sayfalar ve yazı boyutuyla yeniden dizer. */
    val isReflowablePage: Boolean get() = this == EPUB || this == MOBI || this == FB2

    companion object {
        /** Uzantıya göre format; uzantısız veya desteklenmeyen dosya için null. */
        fun fromFileName(name: String): DocumentFormat? {
            val ext = name.substringAfterLast('.', "").lowercase()
            if (ext.isEmpty()) return null
            return entries.firstOrNull { ext in it.extensions }
        }

        /** MIME türüne göre format (dosya adı yoksa/uzantısızsa yedek). */
        fun fromMime(mime: String?): DocumentFormat? = when (mime?.lowercase()) {
            "application/pdf" -> PDF
            "application/vnd.comicbook+zip", "application/x-cbz" -> CBZ
            "image/jpeg", "image/png", "image/webp", "image/gif", "image/bmp" -> IMAGE
            "text/plain" -> TXT
            "text/markdown", "text/x-markdown" -> MARKDOWN
            "application/epub+zip" -> EPUB
            "application/x-mobipocket-ebook" -> MOBI
            "application/x-fictionbook+xml", "application/x-fb2+xml" -> FB2
            "application/vnd.ms-xpsdocument", "application/oxps" -> XPS
            "image/svg+xml" -> SVG
            "text/html", "application/xhtml+xml" -> HTML
            "application/rtf", "text/rtf" -> RTF
            "text/csv", "text/tab-separated-values" -> CSV
            "application/vnd.oasis.opendocument.text" -> ODT
            "application/vnd.oasis.opendocument.spreadsheet" -> ODS
            "application/vnd.oasis.opendocument.presentation" -> ODP
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document" -> DOCX
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet" -> XLSX
            "application/vnd.openxmlformats-officedocument.presentationml.presentation" -> PPTX
            else -> null
        }

        fun fromName(name: String): DocumentFormat? = entries.firstOrNull { it.name == name }
    }
}
