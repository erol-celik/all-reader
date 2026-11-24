package com.erol.allreader.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FormatSnifferTest {
    private fun b(s: String) = s.toByteArray(Charsets.ISO_8859_1)
    private val zipHead = byteArrayOf(0x50, 0x4B, 0x03, 0x04) + ByteArray(40)

    @Test fun pdf() = assertEquals(DocumentFormat.PDF, FormatSniffer.sniff(b("%PDF-1.7\n1 0 obj")))

    @Test fun fb2() =
        assertEquals(DocumentFormat.FB2, FormatSniffer.sniff(b("<?xml version=\"1.0\"?>\n<FictionBook xmlns=\"x\">")))

    @Test fun epubFromZipEntries() = assertEquals(
        DocumentFormat.EPUB,
        FormatSniffer.sniff(zipHead, listOf("mimetype", "META-INF/container.xml", "OEBPS/content.opf")),
    )

    @Test fun officeFromZipEntries() {
        assertEquals(DocumentFormat.DOCX, FormatSniffer.sniff(zipHead, listOf("[Content_Types].xml", "word/document.xml")))
        assertEquals(DocumentFormat.XLSX, FormatSniffer.sniff(zipHead, listOf("[Content_Types].xml", "xl/workbook.xml")))
        assertEquals(DocumentFormat.PPTX, FormatSniffer.sniff(zipHead, listOf("[Content_Types].xml", "ppt/presentation.xml")))
    }

    @Test fun odfFromMimetypeEntryInHead() {
        fun odf(kind: String) = b("PK\u0003\u0004" + "x".repeat(26) + "mimetype" + "application/vnd.oasis.opendocument.$kind")
        val entries = listOf("mimetype", "content.xml", "META-INF/manifest.xml")
        assertEquals(DocumentFormat.ODT, FormatSniffer.sniff(odf("text"), entries))
        assertEquals(DocumentFormat.ODS, FormatSniffer.sniff(odf("spreadsheet"), entries))
        assertEquals(DocumentFormat.ODP, FormatSniffer.sniff(odf("presentation"), entries))
    }

    @Test fun comicArchiveIsZipFullOfImages() = assertEquals(
        DocumentFormat.CBZ,
        FormatSniffer.sniff(zipHead, listOf("001.jpg", "002.jpg", "003.png", "info.txt")),
    )

    @Test fun mobiHasBookmobiAtOffset60() {
        val head = ByteArray(80)
        "BOOKMOBI".toByteArray().copyInto(head, 60)
        assertEquals(DocumentFormat.MOBI, FormatSniffer.sniff(head))
    }

    @Test fun rtf() = assertEquals(DocumentFormat.RTF, FormatSniffer.sniff(b("{\\rtf1\\ansi Merhaba}")))

    @Test fun htmlIgnoresBomAndLeadingSpacesAndCase() {
        assertEquals(DocumentFormat.HTML, FormatSniffer.sniff(b("ï»¿  \n<!DOCTYPE HTML><html>")))
        assertEquals(DocumentFormat.HTML, FormatSniffer.sniff(b("<HTML><body>")))
    }

    @Test fun svg() = assertEquals(DocumentFormat.SVG, FormatSniffer.sniff(b("<svg xmlns=\"http://www.w3.org/2000/svg\">")))

    @Test fun images() {
        assertEquals(DocumentFormat.IMAGE, FormatSniffer.sniff(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte())))
        assertEquals(DocumentFormat.IMAGE, FormatSniffer.sniff(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A)))
        assertEquals(DocumentFormat.IMAGE, FormatSniffer.sniff(b("GIF89a....")))
        assertEquals(DocumentFormat.IMAGE, FormatSniffer.sniff(b("RIFF\u0000\u0000\u0000\u0000WEBPVP8 ")))
        assertEquals(DocumentFormat.IMAGE, FormatSniffer.sniff(b("BM\u0000\u0000\u0000\u0000\u0000\u0000\u0000\u0000")))
    }

    @Test fun plainUtf8TextIsTxt() =
        assertEquals(DocumentFormat.TXT, FormatSniffer.sniff("Merhaba dünya, bu bir düz metin.".toByteArray(Charsets.UTF_8)))

    @Test fun binaryGarbageAndEmptyAreUnknown() {
        assertNull(FormatSniffer.sniff(byteArrayOf(0, 1, 2, 3, 4, 5, 6, 7, 8, 9)))
        assertNull(FormatSniffer.sniff(ByteArray(0)))
    }

    @Test fun unknownZipIsNotGuessed() = assertNull(FormatSniffer.sniff(zipHead, listOf("a.bin", "b.dat")))
}
