@file:Suppress("MaxLineLength", "TrimMultilineRawString") // Literal package and XHTML text reads better unwrapped.

package eu.kanade.tachiyomi.source.local

import java.io.File

/**
 * An EPUB as tools write it: mimetype first, an XML declaration and the XHTML namespace in every document, a
 * stylesheet, a nav document and an NCX, sections in a Text folder beside the package, and a file name with a space
 * that the package percent-encodes.
 */
fun realWorldEpub(
    file: File,
    chapters: Int = 3,
    paragraphs: Int = 25,
): File {
    val names = (1..chapters).map { number -> "Text/chapter $number.xhtml" }
    val hrefs = names.map { name -> name.replace(oldValue = " ", newValue = "%20") }
    val manifest =
        hrefs.mapIndexed { index, href ->
            """<item id="c${index + 1}" href="$href" media-type="application/xhtml+xml"/>"""
        }

    val spine = hrefs.indices.joinToString("") { index -> """<itemref idref="c${index + 1}"/>""" }
    val opf =
        """<?xml version="1.0" encoding="UTF-8"?>
<package xmlns="http://www.idpf.org/2007/opf" version="3.0" unique-identifier="uid">
  <metadata xmlns:dc="http://purl.org/dc/elements/1.1/">
    <dc:identifier id="uid">urn:uuid:1</dc:identifier><dc:title>Real Book</dc:title><dc:language>en</dc:language>
  </metadata>
  <manifest>
    <item id="nav" href="nav.xhtml" media-type="application/xhtml+xml" properties="nav"/>
    <item id="ncx" href="toc.ncx" media-type="application/x-dtbncx+xml"/>
    <item id="css" href="Styles/style.css" media-type="text/css"/>
    ${manifest.joinToString("\n    ")}
  </manifest>
  <spine toc="ncx">$spine</spine>
</package>"""
    val navItems = hrefs.mapIndexed { index, href -> """<li><a href="$href">Chapter ${index + 1}</a></li>""" }
    val nav =
        """<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE html>
<html xmlns="http://www.w3.org/1999/xhtml" xmlns:epub="http://www.idpf.org/2007/ops">
<head><title>Contents</title></head>
<body><nav epub:type="toc"><ol>${navItems.joinToString("")}</ol></nav></body>
</html>"""
    val points =
        hrefs.mapIndexed { index, href ->
            """<navPoint id="p${index + 1}" playOrder="${index + 1}"><navLabel><text>Chapter ${index + 1}</text></navLabel><content src="$href"/></navPoint>"""
        }

    val ncx =
        """<?xml version="1.0" encoding="UTF-8"?>
<ncx xmlns="http://www.daisy.org/z3986/2005/ncx/" version="2005-1"><navMap>${points.joinToString("")}</navMap></ncx>"""
    val entries = linkedMapOf<String, ByteArray>()

    entries["mimetype"] = "application/epub+zip".toByteArray()
    entries["META-INF/container.xml"] = CONTAINER_XML.toByteArray()
    entries["OEBPS/content.opf"] = opf.toByteArray()
    entries["OEBPS/nav.xhtml"] = nav.toByteArray()
    entries["OEBPS/toc.ncx"] = ncx.toByteArray()
    entries["OEBPS/Styles/style.css"] = "p { text-indent: 1em; }".toByteArray()
    names.forEachIndexed { index, name -> entries["OEBPS/$name"] = chapterXhtml(index + 1, paragraphs).toByteArray() }

    return writeZip(file, entries)
}

/** The smallest EPUB a tool writes: one short XHTML section and no navigation. */
fun minimalEpub(file: File): File =
    writeZip(
        file,
        linkedMapOf(
            "mimetype" to "application/epub+zip".toByteArray(),
            "META-INF/container.xml" to CONTAINER_XML.toByteArray(),
            "OEBPS/content.opf" to
                """<?xml version="1.0" encoding="UTF-8"?>
<package xmlns="http://www.idpf.org/2007/opf" version="3.0"><metadata xmlns:dc="http://purl.org/dc/elements/1.1/"><dc:title>Tiny</dc:title></metadata>
<manifest><item id="c1" href="c1.xhtml" media-type="application/xhtml+xml"/></manifest>
<spine><itemref idref="c1"/></spine></package>
""".toByteArray(),
            "OEBPS/c1.xhtml" to
                """<?xml version="1.0" encoding="UTF-8"?>
<html xmlns="http://www.w3.org/1999/xhtml"><head><title>One</title></head>
<body><p>Hello, tiny book.</p></body></html>
""".toByteArray(),
        ),
    )

fun chapterXhtml(
    number: Int,
    paragraphs: Int,
): String {
    val body = (1..paragraphs).joinToString("\n") { index -> "<p>Paragraph $index of chapter $number.</p>" }

    return """<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE html>
<html xmlns="http://www.w3.org/1999/xhtml" xmlns:epub="http://www.idpf.org/2007/ops" xml:lang="en" lang="en">
<head>
  <meta charset="UTF-8"/>
  <title>Chapter $number</title>
  <link rel="stylesheet" type="text/css" href="../Styles/style.css"/>
</head>
<body>
<section epub:type="chapter">
<h1>Chapter $number</h1>
$body
</section>
</body>
</html>"""
}

private const val CONTAINER_XML =
    """<?xml version="1.0" encoding="UTF-8"?><container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container"><rootfiles><rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/></rootfiles></container>"""
