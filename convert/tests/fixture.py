"""Builds a tiny synthetic readaloud EPUB shaped like Storyteller's output."""
from __future__ import annotations

import zipfile

OPF = """<?xml version="1.0" encoding="UTF-8"?>
<package xmlns="http://www.idpf.org/2007/opf" xmlns:dc="http://purl.org/dc/elements/1.1/" version="3.0" unique-identifier="id">
  <metadata>
    <dc:identifier id="id">urn:example:test-book</dc:identifier>
    <dc:language>en</dc:language>
    <dc:title id="t1">A Test Book: Second Edition</dc:title>
    <meta refines="#t1" property="title-type">main</meta>
    <meta property="media:duration" refines="#c1_overlay">00:00:20.000</meta>
    <meta property="media:duration" refines="#c2_overlay">00:00:30.000</meta>
    <meta property="media:duration">00:00:50.000</meta>
    <meta property="media:active-class">-epub-media-overlay-active</meta>
  </metadata>
  <manifest>
    <item id="nav" href="nav.xhtml" media-type="application/xhtml+xml" properties="nav"/>
    <item id="c1" href="Text/chapter%201.xhtml" media-type="application/xhtml+xml" media-overlay="c1_overlay"/>
    <item id="c2" href="Text/chapter2.xhtml" media-type="application/xhtml+xml" media-overlay="c2_overlay"/>
    <item id="a1" href="Audio/00001-00001.mp3" media-type="audio/mpeg"/>
    <item id="a2" href="Audio/00002-00001.mp3" media-type="audio/mpeg"/>
    <item id="c1_overlay" href="MediaOverlays/chapter1.smil" media-type="application/smil+xml"/>
    <item id="c2_overlay" href="MediaOverlays/chapter2.smil" media-type="application/smil+xml"/>
  </manifest>
  <spine>
    <itemref idref="nav"/>
    <itemref idref="c1"/>
    <itemref idref="c2"/>
  </spine>
</package>
"""

CONTAINER = """<?xml version="1.0"?>
<container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container">
  <rootfiles><rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/></rootfiles>
</container>
"""


def xhtml(prefix: str, sentences: list[str]) -> str:
    spans = "".join(f'<span id="{prefix}-s{i}">{text} </span>' for i, text in enumerate(sentences))
    return ('<?xml version="1.0" encoding="utf-8"?><html xmlns="http://www.w3.org/1999/xhtml"><head><title>x</title>'
            f"</head><body><p>{spans}</p></body></html>")


def smil(text_href: str, prefix: str, clips: list[tuple[str, str, str]]) -> str:
    pars = "".join(
        f'<par id="{prefix}-s{i}"><text src="{text_href}#{prefix}-s{i}"/>'
        f'<audio src="../Audio/{audio}" clipBegin="{b}" clipEnd="{e}"/></par>'
        for i, (audio, b, e) in enumerate(clips))
    return ('<smil xmlns="http://www.w3.org/ns/SMIL" xmlns:epub="http://www.idpf.org/2007/ops" version="3.0">'
            f'<body><seq id="{prefix}_overlay" epub:textref="{text_href}">{pars}</seq></body></smil>')


CH1 = ["Chapter One.", "It was a quiet morning.", "Nobody came.", "Oh!", "Then the door opened."]
CH1_CLIPS = [("00001-00001.mp3", "0.000s", "3.000s"), ("00001-00001.mp3", "3.000s", "7.500s"),
             ("00001-00001.mp3", "8.000s", "10.000s"), ("00001-00001.mp3", "10.000s", "10.001s"),
             ("00001-00001.mp3", "10.001s", "20.000s")]
CH2 = ["Chapter Two.", "A letter lay on the table.", "Last words of the chapter."]
CH2_CLIPS = [("00001-00001.mp3", "00:00:20.500", "00:00:24"), ("00001-00001.mp3", "24000ms", "35s"),
             ("00002-00001.mp3", "0.000s", "4.000s")]


def build(path: str) -> None:
    with zipfile.ZipFile(path, "w") as z:
        z.writestr(zipfile.ZipInfo("mimetype"), "application/epub+zip", zipfile.ZIP_STORED)
        z.writestr("META-INF/container.xml", CONTAINER)
        z.writestr("OEBPS/content.opf", OPF)
        z.writestr("OEBPS/nav.xhtml", '<html xmlns="http://www.w3.org/1999/xhtml"><body><nav/></body></html>')
        z.writestr("OEBPS/Text/chapter 1.xhtml", xhtml("c1", CH1))
        z.writestr("OEBPS/Text/chapter2.xhtml", xhtml("c2", CH2))
        z.writestr("OEBPS/MediaOverlays/chapter1.smil", smil("../Text/chapter%201.xhtml", "c1", CH1_CLIPS))
        z.writestr("OEBPS/MediaOverlays/chapter2.smil", smil("../Text/chapter2.xhtml", "c2", CH2_CLIPS))
        z.writestr("OEBPS/Audio/00001-00001.mp3", b"ID3" + bytes(5000))
        z.writestr("OEBPS/Audio/00002-00001.mp3", b"ID3" + bytes(3000))
