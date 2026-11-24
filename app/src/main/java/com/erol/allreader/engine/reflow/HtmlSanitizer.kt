package com.erol.allreader.engine.reflow

import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.safety.Safelist

/**
 * HTML dosyalarını okumadan önce temizler: betik, iframe, nesne, uzak görsel ve stil yok.
 * (WebView'de JS ve ağ zaten kapalı; bu ikinci savunma hattıdır ve metni okunur bırakır.)
 */
object HtmlSanitizer {
    private val safelist: Safelist = Safelist.relaxed()
        .preserveRelativeLinks(true)
        .removeProtocols("img", "src", "http", "https")
        .addProtocols("img", "src", "data")

    /** Belgenin gövde içeriğini temizlenmiş HTML olarak döndürür. */
    fun clean(html: String): String =
        Jsoup.clean(html, "", safelist, Document.OutputSettings().prettyPrint(false))
}
