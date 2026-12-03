"""Golden chapter shared with the reader firmware's host test.

The reader finds the page of a sentence from its visible text offset, so the converter must count
exactly like the firmware's chapter parser. The firmware repository runs its real parser over this very
chapter (test/chapter_html_slim_parser, test FollowOffsetsMatchConverter) and compares the word positions
with the numbers below. If either side changes how it counts, one of the two tests fails.

Run this file to print the expectations in the form the firmware test uses:
    python -m tests.golden        (inside convert/)
"""
from __future__ import annotations

import unicodedata
import xml.parsers.expat

from inkfollowpoint_convert.epub import KNOWN_ENTITIES, NON_VISIBLE, visible_text_ranges

CHAPTER = (
    '<?xml version="1.0" encoding="utf-8"?>\n'
    '<!DOCTYPE html PUBLIC "-//W3C//DTD XHTML 1.1//EN" "http://www.w3.org/TR/xhtml11/DTD/xhtml11.dtd">\n'
    '<html xmlns="http://www.w3.org/1999/xhtml">\n'
    '<head><title>Chapter title is not counted</title><style>p { margin: 0 }</style></head>\n'
    '<body>\n'
    '  <h2 id="h"><span id="s0">STORY OF THE DOOR</span></h2>\n'
    '  <p><span id="s1">Mr. Utterson the lawyer was a man of a rugged countenance.</span> '
    '<span id="s2">He was &ldquo;lean&rdquo;, long &amp; dusty&mdash;dreary and yet <em>somehow</em> lovable.</span>\n'
    '  <span id="s3">Caf&#233;s and na&#239;ve re&#x301;sume&#x301;s cost 5&nbsp;&euro; there.</span></p>\n'
    '  <script>var notCounted = 1;</script>\n'
    '  <p><span id="s4">A second paragraph with a <a href="#h">link</a> in it.</span>\n'
    '  <span id="s5">It ends &check; here.</span></p>\n'
    '  <div><img src="missing.png" alt=""/></div>\n'
    '  <p><span id="s6">Last sentence, after the picture.</span></p>\n'
    '</body>\n'
    '</html>\n'
)

SENTENCE_IDS = ["s0", "s1", "s2", "s3", "s4", "s5", "s6"]

# (id, text_start, text_end, words joined by one space, NFC, no-break space as space)
EXPECTED = [
    ("s0", 3, 20, "STORY OF THE DOOR"),
    ("s1", 23, 81, "Mr. Utterson the lawyer was a man of a rugged countenance."),
    ("s2", 82, 141, "He was “lean”, long & dusty—dreary and yet somehow lovable."),
    ("s3", 144, 185, "Cafés and naïve résumés cost 5 € there."),
    ("s4", 191, 228, "A second paragraph with a link in it."),
    ("s5", 231, 252, "It ends &check; here."),
    ("s6", 258, 291, "Last sentence, after the picture."),
]


def visible_text(xhtml: bytes) -> str:
    """The counted text itself, with every character at its offset."""
    out: list[str] = []
    state = {"body": False, "hidden": 0}

    def text(data: str) -> None:
        if state["body"] and state["hidden"] == 0:
            out.append(data)

    def start(name: str, attrs: dict[str, str]) -> None:
        if name.lower() == "body":
            state["body"] = True
        if state["body"] and (state["hidden"] > 0 or name.lower() in NON_VISIBLE):
            state["hidden"] += 1

    def end(name: str) -> None:
        if state["hidden"] > 0:
            state["hidden"] -= 1
        if name == "body":
            state["body"] = False

    def default(data: str) -> None:
        if len(data) >= 3 and data[0] == "&" and data[-1] == ";":
            name = data[1:-1]
            # An entity the reader knows is one character (the ones used in CHAPTER with their real value),
            # any other stays as written.
            text(_REAL.get(name, "?") if name in KNOWN_ENTITIES else data)

    parser = xml.parsers.expat.ParserCreate()
    parser.StartElementHandler = start
    parser.EndElementHandler = end
    parser.CharacterDataHandler = text
    parser.SetParamEntityParsing(xml.parsers.expat.XML_PARAM_ENTITY_PARSING_NEVER)
    parser.UseForeignDTD(True)
    parser.DefaultHandlerExpand = default
    parser.Parse(xhtml, True)
    return "".join(out)


_REAL = {"ldquo": "“", "rdquo": "”", "mdash": "—", "nbsp": " ", "euro": "€"}


def sentence_words(text: str, start: int, end: int) -> str:
    words = "".join(ch if ch not in " \t\r\n" else " " for ch in text[start:end]).split(" ")
    joined = " ".join(w for w in words if w)
    return unicodedata.normalize("NFC", joined).replace(" ", " ")


def compute() -> list[tuple[str, int, int, str]]:
    data = CHAPTER.encode("utf-8")
    ranges = visible_text_ranges(data)
    text = visible_text(data)
    return [(sid, ranges[sid][0], ranges[sid][1], sentence_words(text, *ranges[sid])) for sid in SENTENCE_IDS]


if __name__ == "__main__":
    for sid, start, end, words in compute():
        print(f'    {{"{sid}", {start}, {end}, "{words}"}},')
