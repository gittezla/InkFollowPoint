"""Read a readaloud EPUB (EPUB 3 with Media Overlays) and write the reader edition."""
from __future__ import annotations

import posixpath
import re
import xml.etree.ElementTree as ET
import xml.parsers.expat
import zipfile
from dataclasses import dataclass, field
from html.entities import name2codepoint
from urllib.parse import unquote

from .timetable import Chapter, Sentence, TimeTable, Track, track_key

NS = {
    "opf": "http://www.idpf.org/2007/opf",
    "dc": "http://purl.org/dc/elements/1.1/",
    "smil": "http://www.w3.org/ns/SMIL",
    "c": "urn:oasis:names:tc:opendocument:xmlns:container",
}
TIMETABLE_PATH = "META-INF/inkfollowpoint.ifp"
SHORT_SENTENCE_MS = 300
TRACK_START_WINDOW_MS = 15000


class ConvertError(Exception):
    pass


# Elements whose text the reader does not count (CrossPoint VisibleTextUtils::isNonVisibleElement).
NON_VISIBLE = {"head", "style", "script", "title", "rp"}
# Named entities the reader expands to one character (CrossPoint htmlEntities.cpp): the HTML 4 set and &apos;.
# Any other named entity stays as written on the reader, so it counts with its full length.
KNOWN_ENTITIES = frozenset(name2codepoint) | {"apos"}


def visible_text_ranges(xhtml: bytes) -> dict[str, tuple[int, int]]:
    """Visible text offset at the start and the end of every element with an id.

    Counts exactly like the reader's chapter parser (CrossPoint ChapterHtmlSlimParser): Unicode code
    points of all character data inside <body>, outside head/style/script/title/rp, without collapsing
    white space. The named entities the reader knows count as one character, others as written. The
    reader finds the page of a sentence from this offset, so both sides must count the same way.
    """
    ranges: dict[str, tuple[int, int]] = {}
    open_ids: list[str | None] = []
    state = {"offset": 0, "body": False, "hidden": 0}

    def text(data: str) -> None:
        if state["body"] and state["hidden"] == 0:
            state["offset"] += len(data)

    def start(name: str, attrs: dict[str, str]) -> None:
        if name.lower() == "body":
            state["body"] = True
        if state["body"] and (state["hidden"] > 0 or name.lower() in NON_VISIBLE):
            state["hidden"] += 1
        element_id = attrs.get("id")
        open_ids.append(element_id)
        if element_id:
            ranges[element_id] = (state["offset"], state["offset"])

    def end(name: str) -> None:
        if state["hidden"] > 0:
            state["hidden"] -= 1
        element_id = open_ids.pop() if open_ids else None
        if element_id:
            ranges[element_id] = (ranges[element_id][0], state["offset"])
        if name == "body":
            state["body"] = False

    def default(data: str) -> None:
        if len(data) >= 3 and data[0] == "&" and data[-1] == ";":
            text("x" if data[1:-1] in KNOWN_ENTITIES else data)

    parser = xml.parsers.expat.ParserCreate()
    parser.StartElementHandler = start
    parser.EndElementHandler = end
    parser.CharacterDataHandler = text
    parser.SetParamEntityParsing(xml.parsers.expat.XML_PARAM_ENTITY_PARSING_NEVER)
    parser.UseForeignDTD(True)
    parser.DefaultHandlerExpand = default
    try:
        parser.Parse(xhtml, True)
    except xml.parsers.expat.ExpatError as e:
        raise ConvertError(f"text is not well-formed XHTML: {e}") from e
    return ranges


@dataclass
class Report:
    warnings: list[str] = field(default_factory=list)
    removed_files: int = 0
    removed_bytes: int = 0

    def warn(self, text: str) -> None:
        self.warnings.append(text)


def parse_clock(value: str) -> int:
    """SMIL clock value to milliseconds: '12.5s', '1500ms', '2min', '1h', '01:02:03.5', '02:03'."""
    v = value.strip()
    m = re.fullmatch(r"([\d.]+)\s*(h|min|s|ms)?", v)
    if m:
        number, unit = float(m.group(1)), m.group(2) or "s"
        factor = {"h": 3600000, "min": 60000, "s": 1000, "ms": 1}[unit]
        return round(number * factor)
    parts = v.split(":")
    if len(parts) in (2, 3) and all(re.fullmatch(r"[\d.]+", p) for p in parts):
        seconds = 0.0
        for p in parts:
            seconds = seconds * 60 + float(p)
        return round(seconds * 1000)
    raise ConvertError(f"cannot read SMIL clock value {value!r}")


def _resolve(base_file: str, ref: str) -> str:
    ref = unquote(ref.split("#", 1)[0])
    return posixpath.normpath(posixpath.join(posixpath.dirname(base_file), ref))


@dataclass
class Book:
    opf_path: str
    opf_text: str
    title: str
    manifest: dict[str, dict[str, str]]      # id -> attributes, "path" = full path in the zip
    spine: list[str]                         # full paths in reading order
    removed_ids: set[str]


def read_book(zf: zipfile.ZipFile) -> Book:
    try:
        container = ET.fromstring(zf.read("META-INF/container.xml"))
    except KeyError as e:
        raise ConvertError("META-INF/container.xml is missing, not an EPUB") from e
    rootfile = container.find(".//c:rootfile", NS)
    if rootfile is None:
        raise ConvertError("container.xml names no package document")
    opf_path = rootfile.get("full-path", "")
    opf_text = zf.read(opf_path).decode("utf-8")
    opf = ET.fromstring(opf_text)

    manifest: dict[str, dict[str, str]] = {}
    for item in opf.findall("opf:manifest/opf:item", NS):
        attrs = dict(item.attrib)
        attrs["path"] = _resolve(opf_path, attrs.get("href", ""))
        manifest[attrs.get("id", "")] = attrs
    spine = [manifest[i.get("idref", "")]["path"] for i in opf.findall("opf:spine/opf:itemref", NS)
             if i.get("idref", "") in manifest]

    titles = opf.findall("opf:metadata/dc:title", NS)
    if not titles:
        raise ConvertError("the book has no title (dc:title)")
    title = titles[0].text or ""
    for t in titles:
        tid = t.get("id")
        if tid and opf.find(f"opf:metadata/opf:meta[@refines='#{tid}'][@property='title-type']", NS) is not None:
            meta = opf.find(f"opf:metadata/opf:meta[@refines='#{tid}'][@property='title-type']", NS)
            if (meta.text or "").strip() == "main":
                title = t.text or title
                break

    removed = {i for i, a in manifest.items()
               if a.get("media-type", "").startswith("audio/") or a.get("media-type") == "application/smil+xml"}
    return Book(opf_path, opf_text, title.strip(), manifest, spine, removed)


def build_timetable(zf: zipfile.ZipFile, book: Book, report: Report) -> TimeTable:
    tt = TimeTable(title=book.title)
    track_index: dict[str, int] = {}
    chapter_index: dict[str, int] = {}
    ranges_cache: dict[str, dict[str, tuple[int, int]]] = {}
    spine_pos = {path: i for i, path in enumerate(book.spine)}

    overlays = []
    for path in book.spine:
        item = next((a for a in book.manifest.values() if a["path"] == path), None)
        if item and item.get("media-overlay") in book.manifest:
            overlays.append(book.manifest[item["media-overlay"]]["path"])
    if not overlays:
        raise ConvertError("no Media Overlays found: is this a readaloud EPUB from Storyteller?")

    for smil_path in overlays:
        root = ET.fromstring(zf.read(smil_path))
        for par in root.iter(f"{{{NS['smil']}}}par"):
            text = par.find("smil:text", NS)
            audio = par.find("smil:audio", NS)
            if text is None or audio is None:
                continue
            src = text.get("src", "")
            fragment = unquote(src.split("#", 1)[1]) if "#" in src else ""
            text_path = _resolve(smil_path, src)
            audio_path = _resolve(smil_path, audio.get("src", ""))
            start = parse_clock(audio.get("clipBegin", "0s"))
            end = parse_clock(audio.get("clipEnd", audio.get("clipBegin", "0s")))
            if not fragment:
                report.warn(f"{smil_path}: entry without a sentence id skipped")
                continue
            if text_path not in ranges_cache:
                try:
                    xhtml = zf.read(text_path)
                except KeyError as e:
                    raise ConvertError(f"{smil_path} points to missing file {text_path}") from e
                try:
                    ranges_cache[text_path] = visible_text_ranges(xhtml)
                except ConvertError as e:
                    raise ConvertError(f"{text_path}: {e}") from e
            if fragment not in ranges_cache[text_path]:
                raise ConvertError(f"sentence id {fragment} is not in {text_path}")
            text_start, text_end = ranges_cache[text_path][fragment]
            if audio_path not in track_index:
                track_index[audio_path] = len(tt.tracks)
                tt.tracks.append(Track(posixpath.basename(audio_path)))
            if text_path not in chapter_index:
                chapter_index[text_path] = len(tt.chapters)
                tt.chapters.append(Chapter(spine_pos.get(text_path, 0xFFFF), text_path))
            tt.sentences.append(Sentence(start, end, track_index[audio_path], chapter_index[text_path], fragment,
                                         text_start, text_end))

    keys: dict[int, str] = {}
    for t in tt.tracks:
        if t.key in keys:
            raise ConvertError(f"audio files {keys[t.key]} and {t.name} share the same key, rename one of them")
        keys[t.key] = t.name
    _check_quality(tt, report)
    tt.finish()
    return tt


def _check_quality(tt: TimeTable, report: Report) -> None:
    short = [s for s in tt.sentences if s.end_ms - s.start_ms < SHORT_SENTENCE_MS]
    if short:
        report.warn(f"{len(short)} sentence(s) shorter than {SHORT_SENTENCE_MS} ms, the alignment probably "
                    f"merged them with a neighbour (first: {short[0].fragment})")
    # A chapter whose sentences mostly live in one track but have a few at the very start of the
    # next track: usually the narrator's announcement was matched to the end of the chapter.
    by_chapter: dict[int, dict[int, int]] = {}
    for s in tt.sentences:
        by_chapter.setdefault(s.chapter, {}).setdefault(s.track, 0)
        by_chapter[s.chapter][s.track] += 1
    for s in tt.sentences:
        counts = by_chapter[s.chapter]
        main = max(counts, key=counts.get)
        if s.track != main and counts[s.track] <= 3 and s.start_ms < TRACK_START_WINDOW_MS:
            report.warn(f"{s.fragment} sits at {s.start_ms / 1000:.1f} s of {tt.tracks[s.track].name} although "
                        f"its chapter is in {tt.tracks[main].name}; check the alignment there")
    last: dict[int, int] = {}
    for s in sorted(tt.sentences, key=lambda x: (x.track, x.start_ms)):
        if s.start_ms + 5 < last.get(s.track, 0):
            report.warn(f"{s.fragment} overlaps the previous sentence in {tt.tracks[s.track].name}")
        last[s.track] = max(last.get(s.track, 0), s.end_ms)


_ITEM = re.compile(r"<item\b[^>]*?(?:/>|>\s*</item>)\s*", re.S)
_ATTR_ID = re.compile(r"""\bid\s*=\s*["']([^"']+)["']""")
_MEDIA_OVERLAY_ATTR = re.compile(r"""\s+media-overlay\s*=\s*["'][^"']*["']""")
_MEDIA_META = re.compile(
    r"""<meta\b[^>]*\bproperty\s*=\s*["']media:[^"']*["'][^>]*?(?:/>|>.*?</meta>)\s*""", re.S)


def reader_opf(book: Book) -> str:
    """The package document without audio, SMIL and Media Overlay metadata."""
    def drop_item(m: re.Match) -> str:
        idm = _ATTR_ID.search(m.group(0))
        return "" if idm and idm.group(1) in book.removed_ids else m.group(0)

    text = _ITEM.sub(drop_item, book.opf_text)
    text = _MEDIA_OVERLAY_ATTR.sub("", text)
    text = _MEDIA_META.sub("", text)
    ET.fromstring(text)  # still well-formed
    return text


def convert(src: str, dst: str) -> tuple[TimeTable, Report]:
    report = Report()
    with zipfile.ZipFile(src) as zin:
        book = read_book(zin)
        tt = build_timetable(zin, book, report)
        removed_paths = {book.manifest[i]["path"] for i in book.removed_ids}
        opf = reader_opf(book)
        with zipfile.ZipFile(dst, "w") as zout:
            zout.writestr(zipfile.ZipInfo("mimetype"), b"application/epub+zip", zipfile.ZIP_STORED)
            for info in zin.infolist():
                if info.filename == "mimetype" or info.filename == TIMETABLE_PATH:
                    continue
                if info.filename in removed_paths:
                    report.removed_files += 1
                    report.removed_bytes += info.file_size
                    continue
                data = opf.encode("utf-8") if info.filename == book.opf_path else zin.read(info.filename)
                out = zipfile.ZipInfo(info.filename, date_time=info.date_time)
                out.external_attr = info.external_attr
                zout.writestr(out, data, zipfile.ZIP_DEFLATED)
            # Stored, not compressed: the reader can seek into it on the SD card.
            zout.writestr(zipfile.ZipInfo(TIMETABLE_PATH), tt.to_bytes(), zipfile.ZIP_STORED)
    with zipfile.ZipFile(dst) as check:
        bad = check.testzip()
        if bad:
            raise ConvertError(f"written file is damaged at {bad}")
        missing = [a["path"] for i, a in book.manifest.items()
                   if i not in book.removed_ids and a["path"] not in check.namelist()]
        if missing:
            report.warn(f"{len(missing)} manifest item(s) missing in the input already, first: {missing[0]}")
    return tt, report


def read_reader_timetable(path: str) -> TimeTable:
    from .timetable import read_timetable
    with zipfile.ZipFile(path) as zf:
        if TIMETABLE_PATH in zf.namelist():
            return read_timetable(zf.read(TIMETABLE_PATH))
    raise ConvertError(f"{path} has no InkFollowPoint time table")


__all__ = ["ConvertError", "Report", "TIMETABLE_PATH", "convert", "parse_clock", "read_book",
           "build_timetable", "reader_opf", "read_reader_timetable", "track_key"]
