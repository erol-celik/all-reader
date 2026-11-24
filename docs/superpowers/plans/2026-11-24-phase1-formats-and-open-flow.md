# Aşama 1: Biçimler ve dosya açma akışı, uygulama planı

> **Yürütme:** `superpowers:executing-plans` (tek oturumda, satır içi). Adımlar `- [ ]` ile izlenir.

**Goal:** Kullanıcı indirdiği yaygın bir dosyayı (EPUB, MOBI, FB2, XPS, SVG, HTML, RTF, CSV/TSV, ODT, ODS, ODP dahil) "Birlikte aç" ya da "Paylaş" ile açabilsin; uzantısı yanlış ya da MIME'ı `application/octet-stream` olan dosya da içeriğinden tanınsın.

**Architecture:** Mevcut iki motor korunur. MuPDF (`PAGE` motoru) EPUB/MOBI/FB2/XPS/SVG'yi açar; yeniden akışlı olanlar belge açılırken `layout()` ile sayfalanır. Metin tabanlı yeni biçimler (HTML, RTF, CSV, ODF) `REFLOW` motoruna HTML'e dönüştürücü olarak eklenir. Biçim tanıma tek yerde (`DocumentFormat` + yeni `FormatSniffer`).

**Tech Stack:** Kotlin, Jetpack Compose, MuPDF `fitz` 1.28.5, Room, DataStore, `kxml2` (testte), yeni: `org.jsoup:jsoup` (HTML temizleme).

**Spec:** `docs/superpowers/specs/2026-11-24-all-reader-v1-design.md` (Aşama 1).

## Global Constraints

- `INTERNET` izni yok; manifest'te `tools:node="remove"` kalır; her APK'da `aapt2 dump permissions` ile doğrula.
- WebView: JS kapalı, `blockNetworkLoads = true`; dönüştürücü çıktısı betik/iframe/uzak kaynak içermez.
- Dosya erişimi yalnızca Storage Access Framework; `MANAGE_EXTERNAL_STORAGE` yok.
- Tüm MuPDF çağrıları `withContext(mupdfDispatcher)` içinde (tek iş parçacığı).
- Bağımlılık sürümleri yalnızca `gradle/libs.versions.toml`; Hilt yok.
- Yalnızca `arm64-v8a`; APK ≤ 30 MB.
- Kullanıcıya gösterilen hata metinleri Türkçe ve anlaşılır (`OfficeFormatException` deseni).
- Commit mesajlarında Claude/Anthropic atfı yok.
- Cihazda kurulum: telefondaki kurulu uygulama release anahtarıyla imzalı; veri kaybetmemek için `./gradlew assembleRelease` + `adb install -r` kullan (`installDebug` imza uyuşmazlığı verir). `MSYS_NO_PATHCONV=1` ile `/sdcard` yolları.

## Review Focus

1. Bozuk/sıfır baytlık/şifreli (DRM) EPUB: çökme yok, Türkçe hata ekranı.
2. 100 MB'lık CSV ya da çok iç içe RTF grubu: bellek taşmaz, boyut sınırı ve anlamlı mesaj.
3. Betikli, iframe'li, uzak resimli HTML: betik çalışmaz, uzak içerik yüklenmez, metin okunur kalır.
4. Uzantısız ya da `octet-stream` dosya (indirilenler klasöründeki `indir (3)`): içeriğinden tanınır.
5. EPUB'da yazı boyutu değişince okuma konumu (oran olarak) korunur.
6. CSV: BOM, noktalı virgül ayırıcı, tırnak içinde satır sonu ve virgül, tek sütunlu dosya.

## Dosya yapısı

- Değişir: `engine/DocumentFormat.kt` (yeni biçimler, MIME), `engine/page/MuPdfDocument.kt` (yeniden akışlı belge), `engine/page/PageLayoutMath.kt` (`pageForProgress`), `engine/reflow/ReaderHtml.kt` yok, `engine/reflow/HtmlConverter.kt` (`TextHtml.render` yeni biçimleri yönlendirir), `engine/reflow/office/OfficeConverter` (ODF yönlendirme), `ui/reader/ReflowReaderViewModel.kt`, `ui/reader/PageReaderViewModel.kt`, `ui/reader/PageReaderScreen.kt`, `data/SettingsRepository.kt`, `MainActivity.kt`, `library/LibraryRepository.kt`, `AndroidManifest.xml`, `gradle/libs.versions.toml`, `app/build.gradle.kts`.
- Yeni: `engine/FormatSniffer.kt`, `engine/reflow/HtmlSanitizer.kt`, `engine/reflow/CsvConverter.kt`, `engine/reflow/RtfConverter.kt`, `engine/reflow/office/OdfConverter.kt`; testler `app/src/test/java/com/erol/allreader/engine/...` altında aynı adlarla.

---

### Task 1: Biçim kaydı ve MIME eşlemesi

**Files:** Modify `engine/DocumentFormat.kt`, `AndroidManifest.xml`; Test `engine/DocumentFormatTest.kt`.

**Interfaces:**
- Produces: yeni `DocumentFormat` girdileri `EPUB, MOBI, FB2, XPS, SVG` (Engine.PAGE) ve `HTML, RTF, CSV, ODT, ODS, ODP` (Engine.REFLOW); `val DocumentFormat.isReflowablePage: Boolean` (EPUB, MOBI, FB2 için true); `fromMime` bu biçimlerin MIME'larını tanır.

- [ ] **Step 1: Testler** `DocumentFormatTest` içine: `fromFileName("kitap.EPUB") == EPUB`; `fromFileName("a.mobi") == MOBI`, `"a.azw" -> MOBI`; `"x.fb2" -> FB2`; `"a.oxps" -> XPS`; `"a.htm" -> HTML`; `"a.tsv" -> CSV`; `"a.odt" -> ODT`; `fromMime("application/epub+zip") == EPUB`; `fromMime("text/html") == HTML`; `fromMime("application/rtf") == RTF`; `fromMime("text/csv") == CSV`; `fromMime("text/tab-separated-values") == CSV`; `fromMime("application/vnd.oasis.opendocument.text") == ODT` (spreadsheet → ODS, presentation → ODP); `fromMime("image/svg+xml") == SVG`; `fromMime("application/x-mobipocket-ebook") == MOBI`; `fromMime("application/x-fictionbook+xml") == FB2`; `fromMime("application/vnd.ms-xpsdocument") == XPS`; `EPUB.isReflowablePage` true, `PDF.isReflowablePage` false.
- [ ] **Step 2:** `./gradlew testDebugUnitTest --tests "*DocumentFormatTest*"` → FAIL.
- [ ] **Step 3: Uygula.** Girdileri ve eşlemeleri ekle; `azw3` eklenmez (MuPDF desteği doğrulanmadı). Manifest VIEW süzgecine yeni MIME'ları ekle (`application/epub+zip`, `application/x-mobipocket-ebook`, `application/x-fictionbook+xml`, `application/x-fb2+xml`, `application/vnd.ms-xpsdocument`, `application/oxps`, `image/svg+xml`, `text/html`, `application/xhtml+xml`, `application/rtf`, `text/rtf`, `text/csv`, `text/tab-separated-values`, `application/vnd.oasis.opendocument.text`, `...spreadsheet`, `...presentation`) ve ayrıca `application/octet-stream` (içerik koklama için, Görev 2).
- [ ] **Step 4:** Aynı komut → PASS.
- [ ] **Step 5: Commit** `feat: register EPUB, MOBI, FB2, XPS, SVG, HTML, RTF, CSV and ODF formats`.

### Task 2: İçerikten biçim tanıma

**Files:** Create `engine/FormatSniffer.kt`; Test `engine/FormatSnifferTest.kt`.

**Interfaces:**
- Produces: `object FormatSniffer { fun sniff(head: ByteArray, zipEntryNames: List<String> = emptyList()): DocumentFormat? }`. `head` dosyanın ilk ≤ 4096 baytı; `zipEntryNames` dosya ZIP ise girdi adları (çağıran doldurur).

- [ ] **Step 1: Testler** (baytlar kodda üretilir): `%PDF-1.7...` → PDF; `<?xml ...><FictionBook ...>` → FB2; ZIP (`PK\u0003\u0004`) ve girdiler `["mimetype","META-INF/container.xml","OEBPS/content.opf"]` → EPUB; girdiler `["[Content_Types].xml","word/document.xml"]` → DOCX, `xl/workbook.xml` → XLSX, `ppt/presentation.xml` → PPTX; `["mimetype","content.xml","META-INF/manifest.xml"]` ve `mimetype` içeriği ilk 100 bayt içinde `application/vnd.oasis.opendocument.text` → ODT (`spreadsheet` → ODS, `presentation` → ODP); ZIP ve girdilerde `.jpg/.png` ağırlıklı → CBZ; MOBI: baytların 60..67'si `BOOKMOBI` → MOBI; `{\rtf1` → RTF; `<!DOCTYPE html` ya da `<html` (büyük/küçük harf duyarsız, baştaki boşluk/BOM atlanır) → HTML; `<svg` → SVG; JPEG `FF D8 FF`, PNG `89 50 4E 47`, GIF `GIF8`, WEBP `RIFF....WEBP`, BMP `BM` → IMAGE; geçerli UTF-8 düz metin → TXT; ikili çöp (`00 01 02 ...`) → null; boş dizi → null.
- [ ] **Step 2:** testi çalıştır → FAIL (sınıf yok).
- [ ] **Step 3: Uygula** `sniff`; sıra: imzalar → ZIP içerik kuralları → XML kökü → metin sezgisi (ilk 4096 baytta NUL yok ve UTF-8 olarak çözülebiliyor).
- [ ] **Step 4:** testi çalıştır → PASS.
- [ ] **Step 5: Commit** `feat: recognise documents by content when name and MIME fail`.

### Task 3: MuPDF ile yeniden akışlı belgeler (EPUB, MOBI, FB2)

**Files:** Modify `engine/page/MuPdfDocument.kt`, `engine/page/PageLayoutMath.kt`; Test `engine/page/PageLayoutMathTest.kt`.

**Interfaces:**
- Produces: `data class ReflowLayout(val widthPt: Float = 360f, val heightPt: Float = 600f, val fontSizePt: Float = 12f)`; `MuPdfDocument.open(context, uri, format, displayName, layout: ReflowLayout? = null)` (var olan çağrılar derlenmeye devam eder); `val MuPdfDocument.isReflowable: Boolean`; `PageLayoutMath.pageForProgress(progress: Float, pageCount: Int): Int` (0..pageCount-1'e kırpar); `magicFor` bütün PAGE biçimlerini `"file.<uzantı>"`'ya eşler.

- [ ] **Step 1: Testler** `PageLayoutMathTest`: `pageForProgress(0f, 10) == 0`; `pageForProgress(1f, 10) == 9`; `pageForProgress(0.5f, 10) == 5`; `pageForProgress(-1f, 10) == 0`; `pageForProgress(0.3f, 1) == 0`.
- [ ] **Step 2:** testi çalıştır → FAIL.
- [ ] **Step 3: Uygula.** `pageForProgress`. `open`: belge açıldıktan sonra `doc.isReflowable` ise `doc.layout(layout.widthPt, layout.heightPt, layout.fontSizePt)`; `fromAuthenticated` sayfa sayısını layout'tan sonra okur; `PendingDocument.authenticate` da aynı `layout` ile sayfalar. `isReflowable` değerini `MuPdfDocument` alanı olarak sakla.
- [ ] **Step 4:** testi çalıştır → PASS; `./gradlew assembleDebug` derlenir.
- [ ] **Step 5: Deney (cihaz, Görev 10 betiğiyle üretilen örnekler):** release APK kurup `sample.epub`, `sample.fb2`, `sample.svg` aç; açılmayan varsa `DocumentFormat`'tan çıkar ve belgeye not düş. `sample.mobi` ve `.xps` için gerçek dosya yoksa "doğrulanmadı" olarak README'de işaretle.
- [ ] **Step 6: Commit** `feat: lay out reflowable MuPDF documents (EPUB, MOBI, FB2)`.

### Task 4: Yazı boyutu ayarı (yeniden akışlı sayfa belgeleri)

**Files:** Modify `data/SettingsRepository.kt`, `ui/reader/PageReaderViewModel.kt`, `ui/reader/PageReaderScreen.kt`, `ui/reader/ReaderChrome.kt` (ayar sayfası); Test `engine/page/PageLayoutMathTest.kt`.

**Interfaces:**
- Consumes: Görev 3 `ReflowLayout`, `pageForProgress`.
- Produces: `object ReflowFontSize { const val MIN = 8f; const val MAX = 28f; const val DEFAULT = 12f; fun step(current: Float, delta: Float): Float }` (`MIN..MAX` kırpar); `SettingsRepository.reflowFontSize: Flow<Float>` ve `suspend fun setReflowFontSize(Float)`; `PageReaderViewModel.setFontSize(Float)` belgeyi yeni `ReflowLayout` ile yeniden açar ve `progress` oranından sayfayı geri yükler.

- [ ] **Step 1: Testler:** `step(12f, 1f) == 13f`; `step(MIN, -1f) == MIN`; `step(MAX, 1f) == MAX`; `step(12f, -100f) == MIN`.
- [ ] **Step 2:** FAIL.
- [ ] **Step 3: Uygula.** Ayar sayfasında yalnızca `isReflowable` belgede "Yazı boyutu" A− / A+ ve değer göstergesi; değişimde 300 ms debounce ile yeniden aç. Konum oranı yeniden açmadan önce `currentPage / pageCount` olarak alınıp `pageForProgress` ile geri yüklenir.
- [ ] **Step 4:** testler PASS; cihazda EPUB'da boyutu 12→20 değiştir, aynı yerde kaldığını doğrula.
- [ ] **Step 5: Commit** `feat: adjustable font size for reflowable books`.

### Task 5: HTML temizleyici, HTML ve CSV dönüştürücüleri

**Files:** Modify `gradle/libs.versions.toml`, `app/build.gradle.kts`, `engine/reflow/HtmlConverter.kt`; Create `engine/reflow/HtmlSanitizer.kt`, `engine/reflow/CsvConverter.kt`; Test `engine/reflow/HtmlConvertersTest.kt`.

**Interfaces:**
- Produces: `object HtmlSanitizer { fun clean(html: String): String }` (gövde içeriğini döndürür); `object CsvConverter { const val MAX_CHARS = 5_000_000; fun toHtml(text: String): String }`; `TextHtml.render` HTML, CSV ve (Görev 6) RTF için yönlendirir. Sınır aşılırsa `OfficeFormatException("Dosya çok büyük: ilk bölümü gösteriliyor")` fırlatılmaz; çıktı kesilir ve sonuna `<p class="note">…</p>` eklenir.

- [ ] **Step 1: Testler:** `clean("<p>Merhaba</p><script>alert(1)</script>")` → `<script` içermez, `Merhaba` içerir; `clean("<img src=\"http://x.com/a.png\" onerror=\"x()\">")` → `onerror` ve `http://` içermez; `clean("<a href=\"javascript:x()\">a</a>")` → `javascript:` içermez; `clean("<iframe src=...>")` → `iframe` içermez; `clean("<style>@import url(http://x)</style><p>a</p>")` → `http://` içermez. CSV: `"a,b\n1,2"` → iki `<th>`/`<td>` sütunlu tablo; `"a;b\n1;2"` noktalı virgül ayırıcıyı algılar; `"﻿a,b"` BOM'u atar; `"\"x,y\",z"` tırnak içi virgülü böler; `"\"a\nb\",c"` tırnak içi satır sonunu hücrede korur (`<br>`); tek sütunlu `"a\nb"` tablo olur; `"<b>"` hücre içinde kaçırılır (`&lt;b&gt;`); boş girdi → boş tablo yerine "Boş dosya" notu; `MAX_CHARS`'tan uzun girdi kesilir ve `class="note"` içerir.
- [ ] **Step 2:** FAIL.
- [ ] **Step 3: Uygula.** `jsoup` bağımlılığı (`libs.versions.toml`'da sürüm `1.18.3`); `clean`: `Jsoup.clean(html, Safelist.relaxed().removeTags(...))` ile yalnızca `http(s)` olmayan göreli bağlantılar ve `data:` görseller kalsın, uzak `img src` kaldırılsın. CSV ayırıcısı ilk satırdaki `,` `;` `\t` sayısına göre seçilir. Gövde `TextHtml.render` içinden `ReaderHtml.wrap` ile sarılır (mevcut akış).
- [ ] **Step 4:** testler PASS.
- [ ] **Step 5: Commit** `feat: open HTML and CSV/TSV files`.

### Task 6: RTF dönüştürücü

**Files:** Create `engine/reflow/RtfConverter.kt`; Modify `engine/reflow/HtmlConverter.kt`; Test `engine/reflow/RtfConverterTest.kt`.

**Interfaces:**
- Produces: `object RtfConverter { const val MAX_DEPTH = 100; fun toHtml(rtf: String): String }`.

- [ ] **Step 1: Testler:** `{\rtf1\ansi Merhaba}` → `Merhaba`; `\par` → yeni paragraf; `\b a\b0 b` → `<b>a</b>b`; `\i`, `\ul` → `<i>`, `<u>`; `\'e7` (Windows-1254 `ç`) → `ç`; `\u231?` → `ç`; `\uc1` ile atlanan karakter doğru atlanır; `{\*\generator x}` hedefi atlanır; `{\fonttbl ...}` ve `{\colortbl ...}` çıktıya girmez; 101 iç içe `{` → çökmeden `OfficeFormatException`; RTF olmayan girdi (`"abc"`) → `OfficeFormatException("Bu dosya geçerli bir RTF değil")`.
- [ ] **Step 2:** FAIL.
- [ ] **Step 3: Uygula** tek geçişli ayrıştırıcı, grup yığını (biçim durumu: kalın, italik, altı çizili; atlama bayrağı), `MAX_DEPTH`. `TextHtml.render` `RTF` dalını ekler; kodlama için `TextCodec` kullanılır, RTF 7-bit olduğundan Latin-1 okuma yeterlidir.
- [ ] **Step 4:** testler PASS.
- [ ] **Step 5: Commit** `feat: open RTF documents`.

### Task 7: OpenDocument (ODT, ODS, ODP)

**Files:** Create `engine/reflow/office/OdfConverter.kt`; Modify `engine/reflow/office/OfficeConverter.kt` (var olan yönlendirici; `format` ODT/ODS/ODP için `OdfConverter` çağırır); Test `engine/reflow/office/OfficeConvertersTest.kt`.

**Interfaces:**
- Consumes: `OfficePackage`, `XmlNode` (var), `OfficeFormatException`.
- Produces: `object OdfConverter { fun toHtml(format: DocumentFormat, input: InputStream): String }`.

- [ ] **Step 1: Testler** (testte bellekte ZIP üretilir): ODT `content.xml` ile `text:h` → `<h1..>`, `text:p` → `<p>`, `text:span` kalın/italik `text:style-name` stilleri `office:automatic-styles` içindeki `fo:font-weight="bold"`/`fo:font-style="italic"` ile eşlenir, `text:list`/`text:list-item` → `<ul>/<li>`, `table:table` → tablo; ODS `table:table-cell` `table:number-columns-repeated` en çok 100 tekrarla sınırlı, `office:value` ve metin hücresi gösterilir; ODP `draw:page` → slayt bölümü; `content.xml` olmayan ZIP → `OfficeFormatException`; `mimetype` dosyası biçimle uyuşmuyorsa (ODS beklenirken ODT) yine de içerik açılır.
- [ ] **Step 2:** FAIL.
- [ ] **Step 3: Uygula**; var olan DOCX/PPTX dönüştürücüsünün desenini (OfficePackage boyut sınırları, `OfficeCommon` yardımcıları) kullan; ODS için DOCX/XLSX'deki tablo sınırlarını yeniden kullan.
- [ ] **Step 4:** testler PASS.
- [ ] **Step 5: Commit** `feat: open ODT, ODS and ODP documents`.

### Task 8: Okuyucu ve kütüphane bağlantıları

**Files:** Modify `ui/reader/ReflowReaderViewModel.kt`, `ui/reader/ReflowReaderScreen.kt` (düzenleme düğmesini yalnızca TXT/MD için tut), `ui/library/LibraryScreen.kt` (biçim etiketi), `library/FolderScanner.kt` (yalnız kontrol); Test `engine/DocumentFormatTest.kt`.

- [ ] **Step 1:** `ReflowReaderViewModel.load()`: ZIP tabanlı ODF biçimleri `OfficeConverter` yoluna (stream) girer; HTML/RTF/CSV metin yoluna (`TextFileStore.read` → `TextHtml.render`) girer ve `editable = false` olur (yalnız TXT ve MD düzenlenebilir). `OfficeFormatException` Türkçe mesajı mevcut Failed durumuna taşınır.
- [ ] **Step 2:** Test: `DocumentFormat.entries.filter { it.engine == Engine.REFLOW }` her biri için `TextHtml`/`OfficeConverter` yönlendirmesi bir dal taşıyor (örnek girdiyle `render`/`toHtml` boş olmayan dize döndürür, `else` dalına düşmez).
- [ ] **Step 3:** `./gradlew testDebugUnitTest lintDebug` → temiz.
- [ ] **Step 4:** Kütüphane taraması yeni uzantıları kendiliğinden listeler (`FolderScanner` `fromFileName` kullanıyor); biçim etiketi (`label`) listede görünür; PAGE biçimleri için kapak (`renderCover`) EPUB/FB2'de çalışır, çalışmazsa `.none` işaretçisi kalır.
- [ ] **Step 5: Commit** `feat: route new formats through the readers and the library`.

### Task 9: "Paylaş" ve uzantısız dosya akışı

**Files:** Modify `MainActivity.kt`, `library/LibraryRepository.kt` (`openExternal`), `AndroidManifest.xml`; Test `engine/FormatSnifferTest.kt`.

**Interfaces:**
- Consumes: Görev 2 `FormatSniffer`.
- Produces: `MainActivity` `ACTION_SEND` (`EXTRA_STREAM`, tekil) ve `ACTION_VIEW`'u aynı yolla işler; `LibraryRepository.openExternal(uri, mimeType)` biçimi sırayla dosya adı, MIME, içerik koklama ile bulur (koklama için dosyanın ilk 4096 baytı ve ZIP ise girdi adları okunur).

- [ ] **Step 1:** Manifest'e `ACTION_SEND` süzgeci: `*/*` yerine Görev 1'deki MIME listesi + `application/octet-stream`; `ACTION_SEND_MULTIPLE` eklenmez (kapsam dışı).
- [ ] **Step 2:** `takeViewIntent`: `ACTION_SEND` için `intent.getParcelableExtra(EXTRA_STREAM)`; `data` boşsa devam etme.
- [ ] **Step 3:** `openExternal`: `fromFileName ?: fromMime ?: sniff(...)`; hâlâ `null` ise mevcut "açılamadı" iletisi.
- [ ] **Step 4:** Test: `FormatSniffer` dışındaki mantık `openExternal`'da olduğu için tek birim testi `sniff`'in `octet-stream` adlı bir EPUB'u (girdi adlarıyla) EPUB tanıdığını doğrular (Görev 2'de var; burada yalnızca derleme ve lint).
- [ ] **Step 5: Commit** `feat: accept shared files and unknown file types`.

### Task 10: Cihazda doğrulama ve belgeler

**Files:** Create `docs/dev/make-samples.mjs` (örnek dosya üretici: EPUB, FB2, SVG, HTML, RTF, CSV, ODT, ODS, ODP, bozuk EPUB, uzantısız PDF); Modify `README.md`, `CLAUDE.md`.

- [ ] **Step 1:** Örnekleri üret, `adb push` ile `/sdcard/Download/AllReaderSamples/` altına koy; MediaStore taraması yap (`MEDIA_SCANNER_SCAN_FILE`).
- [ ] **Step 2:** `./gradlew testDebugUnitTest lintDebug assembleRelease`; hepsi yeşil. `aapt2 dump permissions app-release.apk` içinde `INTERNET` yok; APK boyutu ≤ 30 MB.
- [ ] **Step 3:** `adb install -r`; her örneği `am start -a VIEW -f 1 -d content://media/external/file/<id> -n com.erol.allreader/.MainActivity` ile aç, ekran görüntüsü al, gözle doğrula; bozuk EPUB'da Türkçe hata ekranı; uzantısız PDF'in açıldığı; Dosyalarım uygulamasından "Paylaş" ile açılış.
- [ ] **Step 4:** `README.md` özellik listesi ve biçim tablosu (MOBI/XPS doğrulama durumu dürüstçe), `CLAUDE.md` mimari bölümü (yeni dönüştürücüler, sniffer, yeniden akışlı belgeler, yayın imzasıyla kurulum notu) güncellenir.
- [ ] **Step 5: Commit** `docs: formats, sniffing and device verification notes`.

## Öz denetim

- **Kapsam:** Spec Aşama 1 maddeleri: MuPDF biçimleri (G3), HTML/RTF/CSV/ODF (G5–7), VIEW ve SEND süzgeçleri (G1, G9), içerik koklama (G2, G9), kütüphanesiz açma ve son açılanlar (var olan `EXTERNAL_ROOT` akışı, G8 doğrular). Boşluk yok.
- **Tip tutarlılığı:** `ReflowLayout`, `pageForProgress`, `FormatSniffer.sniff`, `OdfConverter.toHtml` adları görevler arasında aynı.
- **Orantı:** Plan, kodun adlarını ve testlerini veriyor, gövdeleri yazmıyor.
