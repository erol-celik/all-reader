"""Cihazda elle doğrulama için üretilmiş (kişisel veri içermeyen) örnek belgeler.

Kullanım: python docs/dev/make-samples.py <çıktı klasörü>
"""
import sys
import zipfile
from pathlib import Path

out = Path(sys.argv[1] if len(sys.argv) > 1 else "samples")
out.mkdir(parents=True, exist_ok=True)

LOREM = (
    "A reader that never goes online keeps everything on the phone. Nothing about what you read "
    "leaves the device, there is no account and no history on a server. "
) * 6
TR = "Çok güzel bir gün: ığdır, şeker, öğrenci, İstanbul. "


def chapter_xhtml(n: int) -> str:
    paras = "".join(f"<p>{LOREM}{TR}</p>" for _ in range(8))
    return (
        '<?xml version="1.0" encoding="utf-8"?>'
        '<html xmlns="http://www.w3.org/1999/xhtml"><head><title>Chapter %d</title></head>'
        "<body><h1>Chapter %d</h1>%s</body></html>" % (n, n, paras)
    )


def make_epub(path: Path, chapters: int = 3) -> None:
    with zipfile.ZipFile(path, "w") as z:
        z.writestr(zipfile.ZipInfo("mimetype"), "application/epub+zip", compress_type=zipfile.ZIP_STORED)
        z.writestr(
            "META-INF/container.xml",
            '<?xml version="1.0"?><container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container">'
            '<rootfiles><rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/></rootfiles></container>',
        )
        items = "".join(f'<item id="c{i}" href="c{i}.xhtml" media-type="application/xhtml+xml"/>' for i in range(1, chapters + 1))
        spine = "".join(f'<itemref idref="c{i}"/>' for i in range(1, chapters + 1))
        z.writestr(
            "OEBPS/content.opf",
            '<?xml version="1.0" encoding="utf-8"?><package xmlns="http://www.idpf.org/2007/opf" version="2.0" unique-identifier="id">'
            '<metadata xmlns:dc="http://purl.org/dc/elements/1.1/"><dc:title>Sample Book</dc:title><dc:language>en</dc:language>'
            '<dc:identifier id="id">sample-1</dc:identifier></metadata>'
            f'<manifest><item id="ncx" href="toc.ncx" media-type="application/x-dtbncx+xml"/>{items}</manifest>'
            f'<spine toc="ncx">{spine}</spine></package>',
        )
        nav = "".join(
            f'<navPoint id="n{i}" playOrder="{i}"><navLabel><text>Chapter {i}</text></navLabel><content src="c{i}.xhtml"/></navPoint>'
            for i in range(1, chapters + 1)
        )
        z.writestr(
            "OEBPS/toc.ncx",
            '<?xml version="1.0"?><ncx xmlns="http://www.daisy.org/z3986/2005/ncx/" version="2005-1">'
            '<head/><docTitle><text>Sample Book</text></docTitle>' f"<navMap>{nav}</navMap></ncx>",
        )
        for i in range(1, chapters + 1):
            z.writestr(f"OEBPS/c{i}.xhtml", chapter_xhtml(i))


make_epub(out / "sample.epub")
make_epub(out / "long.epub", chapters=40)
(out / "broken.epub").write_bytes(b"PK\x03\x04 this is not really an epub")
(out / "empty.epub").write_bytes(b"")

(out / "sample.fb2").write_text(
    '<?xml version="1.0" encoding="utf-8"?><FictionBook xmlns="http://www.gribuser.ru/xml/fictionbook/2.0">'
    "<description><title-info><genre>prose</genre><author><first-name>Sample</first-name><last-name>Author</last-name></author>"
    "<book-title>Sample FB2</book-title><lang>en</lang></title-info></description><body>"
    + "".join(f"<section><title><p>Part {i}</p></title>" + "".join(f"<p>{LOREM}{TR}</p>" for _ in range(6)) + "</section>" for i in range(1, 4))
    + "</body></FictionBook>",
    encoding="utf-8",
)

(out / "sample.svg").write_text(
    '<svg xmlns="http://www.w3.org/2000/svg" width="600" height="400" viewBox="0 0 600 400">'
    '<rect width="600" height="400" fill="#fbf3cf"/><circle cx="300" cy="200" r="120" fill="#6a8caf"/>'
    '<text x="300" y="210" font-size="36" text-anchor="middle" fill="#fff" font-family="sans-serif">All Reader</text></svg>',
    encoding="utf-8",
)

(out / "sample.html").write_text(
    "<!doctype html><html><head><title>Sample page</title><style>@import url(http://example.com/x.css);</style></head>"
    "<body><h1>HTML sample</h1><p>Plain paragraph with <b>bold</b> and <i>italic</i>. " + TR + "</p>"
    '<script>document.body.innerHTML="HACKED"</script><iframe src="http://example.com"></iframe>'
    '<img src="http://example.com/tracker.png" onerror="alert(1)"><a href="javascript:alert(1)">bad link</a>'
    "<table><tr><th>A</th><th>B</th></tr><tr><td>1</td><td>2</td></tr></table></body></html>",
    encoding="utf-8",
)

(out / "sample.rtf").write_text(
    r"{\rtf1\ansi\ansicpg1254{\fonttbl{\f0 Arial;}}{\colortbl;\red255\green0\blue0;}"
    r"\f0\fs24 Merhaba \b d\'fcnya\b0 , bu bir \i RTF\i0  belgesidir.\par "
    r"T\'fcrk\'e7e karakterler: \u351? \u287? \u305? \u304?.\par {\*\generator hidden;}\par Son sat\'fdr.}",
    encoding="cp1254",
)

(out / "sample.csv").write_bytes(
    ("﻿" + 'name;city;note\nAda;İzmir;"line one\nline two"\nEmre;Ankara;"has; a semicolon"\n').encode("utf-8")
)
(out / "sample.tsv").write_text("a\tb\tc\n1\t2\t3\n", encoding="utf-8")

CT_ODT = "application/vnd.oasis.opendocument.text"
CT_ODS = "application/vnd.oasis.opendocument.spreadsheet"
CT_ODP = "application/vnd.oasis.opendocument.presentation"
NS = (
    'xmlns:office="urn:oasis:names:tc:opendocument:xmlns:office:1.0" '
    'xmlns:text="urn:oasis:names:tc:opendocument:xmlns:text:1.0" '
    'xmlns:table="urn:oasis:names:tc:opendocument:xmlns:table:1.0" '
    'xmlns:draw="urn:oasis:names:tc:opendocument:xmlns:drawing:1.0" '
    'xmlns:style="urn:oasis:names:tc:opendocument:xmlns:style:1.0" '
    'xmlns:fo="urn:oasis:names:tc:opendocument:xmlns:xsl-fo-compatible:1.0"'
)


def make_odf(path: Path, mime: str, body: str, styles: str = "") -> None:
    with zipfile.ZipFile(path, "w") as z:
        z.writestr(zipfile.ZipInfo("mimetype"), mime, compress_type=zipfile.ZIP_STORED)
        z.writestr(
            "META-INF/manifest.xml",
            '<?xml version="1.0"?><manifest:manifest xmlns:manifest="urn:oasis:names:tc:opendocument:xmlns:manifest:1.0">'
            f'<manifest:file-entry manifest:full-path="/" manifest:media-type="{mime}"/>'
            '<manifest:file-entry manifest:full-path="content.xml" manifest:media-type="text/xml"/></manifest:manifest>',
        )
        z.writestr(
            "content.xml",
            f'<?xml version="1.0" encoding="utf-8"?><office:document-content {NS}>'
            f"<office:automatic-styles>{styles}</office:automatic-styles><office:body>{body}</office:body></office:document-content>",
        )


make_odf(
    out / "sample.odt",
    CT_ODT,
    "<office:text><text:h text:outline-level=\"1\">ODT sample</text:h>"
    f"<text:p>Normal text. <text:span text:style-name=\"B\">Bold part.</text:span> {TR}</text:p>"
    "<text:list><text:list-item><text:p>First item</text:p></text:list-item><text:list-item><text:p>Second item</text:p></text:list-item></text:list>"
    '<table:table><table:table-row><table:table-cell><text:p>A1</text:p></table:table-cell><table:table-cell><text:p>B1</text:p></table:table-cell></table:table-row></table:table>'
    "</office:text>",
    '<style:style style:name="B" style:family="text"><style:text-properties fo:font-weight="bold"/></style:style>',
)
make_odf(
    out / "sample.ods",
    CT_ODS,
    '<office:spreadsheet><table:table table:name="Sheet1">'
    '<table:table-row><table:table-cell office:value-type="string"><text:p>Item</text:p></table:table-cell><table:table-cell office:value-type="string"><text:p>Price</text:p></table:table-cell></table:table-row>'
    '<table:table-row><table:table-cell office:value-type="string"><text:p>Pen</text:p></table:table-cell><table:table-cell office:value-type="float" office:value="2.5"><text:p>2.5</text:p></table:table-cell></table:table-row>'
    '<table:table-row><table:table-cell table:number-columns-repeated="1000000"/></table:table-row>'
    "</table:table></office:spreadsheet>",
)
make_odf(
    out / "sample.odp",
    CT_ODP,
    '<office:presentation><draw:page draw:name="Slide 1"><draw:frame><draw:text-box><text:p>ODP title slide</text:p></draw:text-box></draw:frame></draw:page>'
    '<draw:page draw:name="Slide 2"><draw:frame><draw:text-box><text:p>Second slide</text:p></draw:text-box></draw:frame></draw:page></office:presentation>',
)

# Uzantısız ve octet-stream gibi gelen dosyalar için: aynı EPUB'un adı değişmiş kopyası.
(out / "indir (3)").write_bytes((out / "sample.epub").read_bytes())
print("samples written to", out.resolve())
