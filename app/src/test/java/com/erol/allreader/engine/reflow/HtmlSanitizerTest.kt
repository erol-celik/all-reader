package com.erol.allreader.engine.reflow

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HtmlSanitizerTest {
    @Test fun removesScriptsButKeepsText() {
        val out = HtmlSanitizer.clean("<p>Merhaba</p><script>alert(1)</script>")
        assertFalse(out.contains("<script", ignoreCase = true))
        assertFalse(out.contains("alert(1)"))
        assertTrue(out.contains("Merhaba"))
    }

    @Test fun removesEventHandlersAndRemoteImages() {
        val out = HtmlSanitizer.clean("<img src=\"http://x.com/a.png\" onerror=\"x()\"><p>metin</p>")
        assertFalse(out.contains("onerror"))
        assertFalse(out.contains("http://"))
        assertTrue(out.contains("metin"))
    }

    @Test fun removesJavascriptLinks() {
        val out = HtmlSanitizer.clean("<a href=\"javascript:x()\">tikla</a>")
        assertFalse(out.contains("javascript:", ignoreCase = true))
        assertTrue(out.contains("tikla"))
    }

    @Test fun removesIframesObjectsAndEmbeds() {
        val out = HtmlSanitizer.clean("<iframe src=\"http://x\"></iframe><object data=\"a\"></object><embed src=\"b\"><p>ok</p>")
        assertFalse(out.contains("iframe", ignoreCase = true))
        assertFalse(out.contains("<object", ignoreCase = true))
        assertFalse(out.contains("<embed", ignoreCase = true))
        assertTrue(out.contains("ok"))
    }

    @Test fun removesStylesheetsThatFetchRemoteContent() {
        val out = HtmlSanitizer.clean("<style>@import url(http://x.com/a.css)</style><p>a</p>")
        assertFalse(out.contains("http://"))
        assertTrue(out.contains("a"))
    }

    @Test fun keepsBasicFormattingAndTables() {
        val out = HtmlSanitizer.clean("<h1>Baslik</h1><p><b>kalin</b> <i>egik</i></p><table><tr><td>1</td></tr></table>")
        assertTrue(out.contains("<h1>"))
        assertTrue(out.contains("<b>kalin</b>"))
        assertTrue(out.contains("<table"))
    }

    @Test fun keepsInlineDataImages() {
        val out = HtmlSanitizer.clean("<img src=\"data:image/png;base64,iVBORw0KGgo=\">")
        assertTrue(out.contains("data:image/png"))
    }

    @Test fun fullDocumentReturnsOnlyBodyContent() {
        val out = HtmlSanitizer.clean("<!doctype html><html><head><title>T</title></head><body><p>govde</p></body></html>")
        assertFalse(out.contains("<html", ignoreCase = true))
        assertFalse(out.contains("<head", ignoreCase = true))
        assertTrue(out.contains("govde"))
    }
}
