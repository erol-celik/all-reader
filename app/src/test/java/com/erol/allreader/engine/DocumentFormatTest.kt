package com.erol.allreader.engine

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DocumentFormatTest {
    @Test
    fun mapsExtensionsToFormats() {
        assertEquals(DocumentFormat.PDF, DocumentFormat.fromFileName("kitap.pdf"))
        assertEquals(DocumentFormat.IMAGE, DocumentFormat.fromFileName("foto.JPEG"))
        assertEquals(DocumentFormat.MARKDOWN, DocumentFormat.fromFileName("not.markdown"))
        assertEquals(DocumentFormat.DOCX, DocumentFormat.fromFileName("rapor.docx"))
    }

    @Test
    fun extensionIsCaseInsensitive() {
        assertEquals(DocumentFormat.PDF, DocumentFormat.fromFileName("BÜYÜK DOSYA.PDF"))
        assertEquals(DocumentFormat.XLSX, DocumentFormat.fromFileName("Tablo.XlSx"))
    }

    @Test
    fun turkishDefaultLocaleDoesNotBreakDottedAndDotlessI() {
        val old = Locale.getDefault()
        try {
            Locale.setDefault(Locale.forLanguageTag("tr-TR"))
            assertEquals(DocumentFormat.IMAGE, DocumentFormat.fromFileName("FOTO.GIF"))
            assertEquals(DocumentFormat.PPTX, DocumentFormat.fromFileName("SUNUM.PPTX"))
        } finally {
            Locale.setDefault(old)
        }
    }

    @Test
    fun unsupportedOrMissingExtensionReturnsNull() {
        assertNull(DocumentFormat.fromFileName("README"))
        assertNull(DocumentFormat.fromFileName("eski.doc"))
        assertNull(DocumentFormat.fromFileName("eski.xls"))
        assertNull(DocumentFormat.fromFileName("bitis."))
        assertNull(DocumentFormat.fromFileName(""))
    }

    @Test
    fun onlyLastExtensionCounts() {
        assertEquals(DocumentFormat.TXT, DocumentFormat.fromFileName("arsiv.pdf.txt"))
        assertEquals(DocumentFormat.PDF, DocumentFormat.fromFileName("a.b.c.pdf"))
    }

    @Test
    fun enginesMatchPlan() {
        assertEquals(Engine.PAGE, DocumentFormat.PDF.engine)
        assertEquals(Engine.PAGE, DocumentFormat.CBZ.engine)
        assertEquals(Engine.REFLOW, DocumentFormat.DOCX.engine)
        assertEquals(Engine.REFLOW, DocumentFormat.TXT.engine)
    }

    @Test
    fun mapsMimeTypesAsFallback() {
        assertEquals(DocumentFormat.PDF, DocumentFormat.fromMime("application/pdf"))
        assertEquals(DocumentFormat.DOCX, DocumentFormat.fromMime("application/vnd.openxmlformats-officedocument.wordprocessingml.document"))
        assertEquals(DocumentFormat.TXT, DocumentFormat.fromMime("TEXT/PLAIN"))
        assertNull(DocumentFormat.fromMime("application/zip"))
        assertNull(DocumentFormat.fromMime(null))
    }
    @Test
    fun mapsNewExtensions() {
        assertEquals(DocumentFormat.EPUB, DocumentFormat.fromFileName("kitap.EPUB"))
        assertEquals(DocumentFormat.MOBI, DocumentFormat.fromFileName("a.mobi"))
        assertEquals(DocumentFormat.MOBI, DocumentFormat.fromFileName("a.azw"))
        assertEquals(DocumentFormat.FB2, DocumentFormat.fromFileName("x.fb2"))
        assertEquals(DocumentFormat.XPS, DocumentFormat.fromFileName("a.oxps"))
        assertEquals(DocumentFormat.SVG, DocumentFormat.fromFileName("cizim.svg"))
        assertEquals(DocumentFormat.HTML, DocumentFormat.fromFileName("a.htm"))
        assertEquals(DocumentFormat.RTF, DocumentFormat.fromFileName("a.rtf"))
        assertEquals(DocumentFormat.CSV, DocumentFormat.fromFileName("a.tsv"))
        assertEquals(DocumentFormat.ODT, DocumentFormat.fromFileName("a.odt"))
        assertEquals(DocumentFormat.ODS, DocumentFormat.fromFileName("a.ods"))
        assertEquals(DocumentFormat.ODP, DocumentFormat.fromFileName("a.odp"))
    }

    @Test
    fun mapsNewMimeTypes() {
        assertEquals(DocumentFormat.EPUB, DocumentFormat.fromMime("application/epub+zip"))
        assertEquals(DocumentFormat.HTML, DocumentFormat.fromMime("text/html"))
        assertEquals(DocumentFormat.RTF, DocumentFormat.fromMime("application/rtf"))
        assertEquals(DocumentFormat.CSV, DocumentFormat.fromMime("text/csv"))
        assertEquals(DocumentFormat.CSV, DocumentFormat.fromMime("text/tab-separated-values"))
        assertEquals(DocumentFormat.ODT, DocumentFormat.fromMime("application/vnd.oasis.opendocument.text"))
        assertEquals(DocumentFormat.ODS, DocumentFormat.fromMime("application/vnd.oasis.opendocument.spreadsheet"))
        assertEquals(DocumentFormat.ODP, DocumentFormat.fromMime("application/vnd.oasis.opendocument.presentation"))
        assertEquals(DocumentFormat.SVG, DocumentFormat.fromMime("image/svg+xml"))
        assertEquals(DocumentFormat.MOBI, DocumentFormat.fromMime("application/x-mobipocket-ebook"))
        assertEquals(DocumentFormat.FB2, DocumentFormat.fromMime("application/x-fictionbook+xml"))
        assertEquals(DocumentFormat.XPS, DocumentFormat.fromMime("application/vnd.ms-xpsdocument"))
    }

    @Test
    fun onlyBooksAreReflowablePages() {
        assertEquals(true, DocumentFormat.EPUB.isReflowablePage)
        assertEquals(true, DocumentFormat.MOBI.isReflowablePage)
        assertEquals(true, DocumentFormat.FB2.isReflowablePage)
        assertEquals(false, DocumentFormat.PDF.isReflowablePage)
        assertEquals(false, DocumentFormat.XPS.isReflowablePage)
    }
}
