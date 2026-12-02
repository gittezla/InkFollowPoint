"""Compact time table that maps audio positions to sentence ids.

The layout is described in docs/timetable-format.md. Everything is little endian.
The reader firmware implements the same lookup as :func:`find_sentence`.
"""
from __future__ import annotations

import binascii
import struct
import unicodedata
import zlib
from dataclasses import dataclass, field

MAGIC = b"IFP1"
FORMAT_VERSION = 2
HEADER = struct.Struct("<4sHHIHHIIIIIIII")   # 48 bytes
TRACK = struct.Struct("<HHIIII")             # 20 bytes
CHAPTER = struct.Struct("<HHI")              # 8 bytes
SENTENCE = struct.Struct("<IIIIHHI")         # 24 bytes
assert HEADER.size == 48 and TRACK.size == 20 and CHAPTER.size == 8 and SENTENCE.size == 24


def normalize_title(title: str) -> str:
    """NFC, lower case, then only letters (category L*) and decimal digits (Nd).

    The companion app applies the same rule (Kotlin: Char.isLetter() or Char.isDigit()).
    """
    title = unicodedata.normalize("NFC", title).lower()
    return "".join(ch for ch in title if unicodedata.category(ch)[0] == "L" or unicodedata.category(ch) == "Nd")


def book_id(title: str) -> int:
    return zlib.crc32(normalize_title(title).encode("utf-8")) & 0xFFFFFFFF


def track_key(audio_name: str) -> int:
    """CRC-16/CCITT-FALSE of the audio file name without folders."""
    name = audio_name.replace("\\", "/").rsplit("/", 1)[-1]
    return binascii.crc_hqx(name.encode("utf-8"), 0xFFFF)


@dataclass
class Track:
    name: str
    last_end_ms: int = 0
    first_sentence: int = 0
    sentence_count: int = 0

    @property
    def key(self) -> int:
        return track_key(self.name)


@dataclass
class Chapter:
    spine_index: int
    href: str


@dataclass
class Sentence:
    start_ms: int
    end_ms: int
    track: int
    chapter: int
    fragment: str
    text_start: int = 0   # visible text offset of the sentence in its chapter, see visible_text_ranges()
    text_end: int = 0


@dataclass
class TimeTable:
    title: str
    tracks: list[Track] = field(default_factory=list)
    chapters: list[Chapter] = field(default_factory=list)
    sentences: list[Sentence] = field(default_factory=list)
    book_id: int = 0

    def finish(self) -> None:
        """Sort sentences by track and start time and fill the per-track index."""
        self.book_id = book_id(self.title)
        order = {id(s): i for i, s in enumerate(self.sentences)}
        self.sentences.sort(key=lambda s: (s.track, s.start_ms, order[id(s)]))
        for t in self.tracks:
            t.first_sentence, t.sentence_count, t.last_end_ms = 0, 0, 0
        for i, s in enumerate(self.sentences):
            t = self.tracks[s.track]
            if t.sentence_count == 0:
                t.first_sentence = i
            t.sentence_count += 1
            t.last_end_ms = max(t.last_end_ms, s.end_ms)

    def to_bytes(self) -> bytes:
        self.finish()
        strings = bytearray()
        offsets: dict[str, int] = {}

        def put(text: str) -> int:
            if text not in offsets:
                offsets[text] = len(strings)
                strings.extend(text.encode("utf-8") + b"\0")
            return offsets[text]

        title_off = put(self.title)
        tracks = b"".join(TRACK.pack(t.key, 0, put(t.name), t.last_end_ms, t.first_sentence, t.sentence_count)
                          for t in self.tracks)
        chapters = b"".join(CHAPTER.pack(c.spine_index, 0, put(c.href)) for c in self.chapters)
        sentences = b"".join(SENTENCE.pack(s.start_ms, s.end_ms, s.text_start, s.text_end, s.track, s.chapter,
                                           put(s.fragment))
                             for s in self.sentences)
        tracks_off = HEADER.size
        chapters_off = tracks_off + len(tracks)
        sentences_off = chapters_off + len(chapters)
        strings_off = sentences_off + len(sentences)
        header = HEADER.pack(MAGIC, FORMAT_VERSION, HEADER.size, self.book_id, len(self.tracks),
                             len(self.chapters), len(self.sentences), tracks_off, chapters_off,
                             sentences_off, strings_off, len(strings), title_off, 0)
        return header + tracks + chapters + sentences + bytes(strings)


def _string(data: bytes, base: int, off: int) -> str:
    end = data.index(b"\0", base + off)
    return data[base + off:end].decode("utf-8")


def read_timetable(data: bytes) -> TimeTable:
    (magic, version, header_size, bid, n_tracks, n_chapters, n_sentences, tracks_off, chapters_off,
     sentences_off, strings_off, strings_size, title_off, _reserved) = HEADER.unpack_from(data, 0)
    if magic != MAGIC:
        raise ValueError("not an InkFollowPoint time table")
    if version != FORMAT_VERSION:
        raise ValueError(f"unsupported time table version {version}")
    if strings_off + strings_size > len(data):
        raise ValueError("time table is truncated")
    tt = TimeTable(title=_string(data, strings_off, title_off), book_id=bid)
    for i in range(n_tracks):
        key, _flags, name, last_end, first, count = TRACK.unpack_from(data, tracks_off + i * TRACK.size)
        t = Track(_string(data, strings_off, name), last_end, first, count)
        if t.key != key:
            raise ValueError(f"track key mismatch for {t.name}")
        tt.tracks.append(t)
    for i in range(n_chapters):
        spine, _r, href = CHAPTER.unpack_from(data, chapters_off + i * CHAPTER.size)
        tt.chapters.append(Chapter(spine, _string(data, strings_off, href)))
    for i in range(n_sentences):
        start, end, text_start, text_end, track, chapter, frag = SENTENCE.unpack_from(
            data, sentences_off + i * SENTENCE.size)
        tt.sentences.append(Sentence(start, end, track, chapter, _string(data, strings_off, frag), text_start, text_end))
    return tt


def find_track(tt: TimeTable, key: int) -> int | None:
    for i, t in enumerate(tt.tracks):
        if t.key == key:
            return i
    return None


def find_sentence(tt: TimeTable, key: int, position_ms: int) -> Sentence | None:
    """The sentence being spoken at position_ms in the track with this key.

    During a pause between two sentences the previous sentence stays current.
    Before the first sentence of a track the result is None (narrator intro, silence).
    """
    ti = find_track(tt, key)
    if ti is None:
        return None
    t = tt.tracks[ti]
    lo, hi = t.first_sentence, t.first_sentence + t.sentence_count - 1
    if t.sentence_count == 0 or position_ms < tt.sentences[lo].start_ms:
        return None
    while lo < hi:                       # last sentence with start_ms <= position_ms
        mid = (lo + hi + 1) // 2
        if tt.sentences[mid].start_ms <= position_ms:
            lo = mid
        else:
            hi = mid - 1
    return tt.sentences[lo]
