package com.erol.allreader.engine.reflow

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CsvConverterTest {
    private fun cells(html: String, tag: String) = Regex("<$tag[^>]*>(.*?)</$tag>", RegexOption.DOT_MATCHES_ALL)
        .findAll(html).map { it.groupValues[1] }.toList()

    @Test fun commaSeparatedBecomesTableWithHeader() {
        val html = CsvConverter.toHtml("a,b\n1,2")
        assertEquals(listOf("a", "b"), cells(html, "th"))
        assertEquals(listOf("1", "2"), cells(html, "td"))
    }

    @Test fun semicolonDelimiterIsDetected() {
        val html = CsvConverter.toHtml("a;b\n1;2")
        assertEquals(listOf("a", "b"), cells(html, "th"))
        assertEquals(listOf("1", "2"), cells(html, "td"))
    }

    @Test fun tabDelimiterIsDetected() {
        val html = CsvConverter.toHtml("a\tb\n1\t2")
        assertEquals(listOf("a", "b"), cells(html, "th"))
    }

    @Test fun byteOrderMarkIsDropped() {
        val html = CsvConverter.toHtml("﻿a,b\n1,2")
        assertEquals(listOf("a", "b"), cells(html, "th"))
    }

    @Test fun quotedFieldKeepsCommasAndNewlines() {
        val html = CsvConverter.toHtml("name,note\nAda,\"x,y\"\nBob,\"a\nb\"")
        assertEquals(listOf("Ada", "x,y", "Bob", "a<br>b"), cells(html, "td"))
    }

    @Test fun escapedQuotesInsideQuotedField() {
        val html = CsvConverter.toHtml("a,b\n\"say \"\"hi\"\"\",2")
        assertEquals("say &quot;hi&quot;", cells(html, "td")[0])
    }

    @Test fun singleColumnFileStillBecomesTable() {
        val html = CsvConverter.toHtml("a\nb")
        assertEquals(listOf("a"), cells(html, "th"))
        assertEquals(listOf("b"), cells(html, "td"))
    }

    @Test fun htmlInCellsIsEscaped() {
        val html = CsvConverter.toHtml("x\n<b>")
        assertTrue(html.contains("&lt;b&gt;"))
        assertFalse(html.contains("<b>"))
    }

    @Test fun emptyInputShowsNote() {
        assertTrue(CsvConverter.toHtml("").contains("Boş dosya"))
    }

    @Test fun rowsWithFewerCellsArePadded() {
        val html = CsvConverter.toHtml("a,b,c\n1")
        assertEquals(3, cells(html, "td").size)
    }

    @Test fun oversizedInputIsTruncatedWithNote() {
        val big = "a,b\n" + "1,2\n".repeat(CsvConverter.MAX_CHARS / 4 + 100)
        val html = CsvConverter.toHtml(big)
        assertTrue(html.contains("class=\"note\""))
        assertTrue(html.length < big.length * 6)
    }
}
