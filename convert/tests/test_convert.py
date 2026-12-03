import contextlib
import io
import os
import tempfile
import unittest
import zipfile

from inkfollowpoint_convert import cli
from inkfollowpoint_convert.epub import TIMETABLE_PATH, ConvertError, convert, parse_clock, visible_text_ranges
from inkfollowpoint_convert.timetable import (book_id, find_sentence, normalize_title, read_timetable,
                                              track_key)

from . import fixture, golden


class ClockTest(unittest.TestCase):
    def test_formats(self):
        self.assertEqual(parse_clock("12.345s"), 12345)
        self.assertEqual(parse_clock("1500ms"), 1500)
        self.assertEqual(parse_clock("2min"), 120000)
        self.assertEqual(parse_clock("1h"), 3600000)
        self.assertEqual(parse_clock("01:02:03.5"), 3723500)
        self.assertEqual(parse_clock("02:03"), 123000)
        self.assertEqual(parse_clock("7"), 7000)
        with self.assertRaises(ConvertError):
            parse_clock("soon")


class VisibleTextTest(unittest.TestCase):
    """The reader finds the page of a sentence by this offset; it must count like CrossPoint."""

    def test_counts_code_points_inside_body_only(self):
        x = ('<?xml version="1.0"?><html xmlns="http://www.w3.org/1999/xhtml"><head><title>T</title>'
             '<style>p{}</style></head><body>\n<p><span id="a">Hi &amp; bye.</span> '
             '<span id="b">Café&nbsp;ok</span></p><script>x</script><p id="c">End</p></body></html>')
        self.assertEqual(visible_text_ranges(x.encode("utf-8")), {"a": (1, 10), "b": (11, 18), "c": (18, 21)})

    def test_ruby_annotation_parentheses_are_not_counted(self):
        x = '<html><body><ruby id="r">漢<rp>(</rp><rt>kan</rt><rp>)</rp></ruby><span id="s">x</span></body></html>'
        self.assertEqual(visible_text_ranges(x.encode("utf-8")), {"r": (0, 4), "s": (4, 5)})

    def test_named_entities_count_like_the_reader(self):
        # The reader expands the HTML 4 entities and &apos; to one character and keeps any other as written.
        x = ('<!DOCTYPE html PUBLIC "-//W3C//DTD XHTML 1.1//EN" "http://www.w3.org/TR/xhtml11/DTD/xhtml11.dtd">'
             '<html><body><span id="a">a&hellip;b&mdash;c&apos;d</span><span id="b">&check;</span></body></html>')
        self.assertEqual(visible_text_ranges(x.encode("utf-8")), {"a": (0, 7), "b": (7, 14)})

    def test_golden_chapter_shared_with_the_firmware(self):
        # The firmware's host test runs its real chapter parser over the same chapter with the same numbers.
        self.assertEqual(golden.compute(), golden.EXPECTED)

    def test_broken_xhtml_fails(self):
        with self.assertRaises(ConvertError):
            visible_text_ranges(b"<html><body><p>open</body></html>")


class IdentityTest(unittest.TestCase):
    def test_track_key_is_crc16_ccitt_false(self):
        self.assertEqual(track_key("123456789"), 0x29B1)  # published check value
        self.assertEqual(track_key("OEBPS/Audio/00001-00001.mp3"), track_key("00001-00001.mp3"))

    def test_title_normalisation(self):
        self.assertEqual(normalize_title("Dr. Jekyll & Mr. Hyde!"), "drjekyllmrhyde")
        self.assertEqual(normalize_title("Die Gabe des Imperators"), "diegabedesimperators")
        self.assertEqual(normalize_title("Größe"), "größe")
        self.assertEqual(book_id("A Test Book"), book_id("a test-book"))
        self.assertEqual(normalize_title("Part Ⅳ ²"), "part")  # roman numeral and superscript are not Nd
        self.assertEqual(book_id("The strange case of Dr. Jekyll and Mr. Hyde"), 0x5209C9F3)


class ConvertTest(unittest.TestCase):
    def setUp(self):
        self.dir = tempfile.TemporaryDirectory()
        self.src = os.path.join(self.dir.name, "Test (readaloud).epub")
        self.dst = os.path.join(self.dir.name, "out.epub")
        fixture.build(self.src)
        self.tt, self.report = convert(self.src, self.dst)

    def tearDown(self):
        self.dir.cleanup()

    def test_output_structure(self):
        with zipfile.ZipFile(self.dst) as z:
            names = z.namelist()
            self.assertEqual(names[0], "mimetype")
            self.assertEqual(z.getinfo("mimetype").compress_type, zipfile.ZIP_STORED)
            self.assertFalse([n for n in names if n.endswith((".mp3", ".smil"))])
            self.assertIn("OEBPS/Text/chapter 1.xhtml", names)
            self.assertEqual(z.getinfo(TIMETABLE_PATH).compress_type, zipfile.ZIP_STORED)
            opf = z.read("OEBPS/content.opf").decode()
            self.assertNotIn("media-overlay", opf)
            self.assertNotIn("media:", opf)
            self.assertNotIn("audio/mpeg", opf)
            self.assertNotIn("smil", opf)
            self.assertIn('id="c1"', opf)
            self.assertIn('title-type', opf)
            self.assertIn('<span id="c1-s1">', z.read("OEBPS/Text/chapter 1.xhtml").decode())
        self.assertEqual(self.report.removed_files, 4)

    def test_timetable_round_trip(self):
        with zipfile.ZipFile(self.dst) as z:
            tt = read_timetable(z.read(TIMETABLE_PATH))
        self.assertEqual(tt.title, "A Test Book: Second Edition")
        self.assertEqual(tt.book_id, book_id("A Test Book: Second Edition"))
        self.assertEqual([t.name for t in tt.tracks], ["00001-00001.mp3", "00002-00001.mp3"])
        self.assertEqual([t.sentence_count for t in tt.tracks], [7, 1])
        self.assertEqual([c.spine_index for c in tt.chapters], [1, 2])
        self.assertEqual(tt.chapters[0].href, "OEBPS/Text/chapter 1.xhtml")
        self.assertEqual(len(tt.sentences), 8)
        self.assertEqual(tt.tracks[0].last_end_ms, 35000)
        starts = [s.start_ms for s in tt.sentences[:7]]
        self.assertEqual(starts, sorted(starts))
        # Text offsets: each sentence span holds "<text> ", so they follow each other without gaps.
        first = [s for s in tt.sentences if s.chapter == 0]
        self.assertEqual(first[0].text_start, 0)
        for a, b in zip(first, first[1:]):
            self.assertEqual(a.text_end, b.text_start)
            self.assertLess(a.text_start, a.text_end)

    def test_lookup_like_the_reader(self):
        k1, k2 = track_key("00001-00001.mp3"), track_key("00002-00001.mp3")
        tt = self.tt
        self.assertEqual(find_sentence(tt, k1, 0).fragment, "c1-s0")
        self.assertEqual(find_sentence(tt, k1, 5000).fragment, "c1-s1")
        self.assertEqual(find_sentence(tt, k1, 7700).fragment, "c1-s1")   # pause keeps the sentence
        self.assertEqual(find_sentence(tt, k1, 10000).fragment, "c1-s3")
        self.assertEqual(find_sentence(tt, k1, 20250).fragment, "c1-s4")
        self.assertEqual(find_sentence(tt, k1, 22000).fragment, "c2-s0")
        self.assertEqual(find_sentence(tt, k1, 99000).fragment, "c2-s1")  # after the end: last sentence
        self.assertEqual(find_sentence(tt, k2, 1000).fragment, "c2-s2")
        self.assertIsNone(find_sentence(tt, 0x1234, 1000))

    def test_warnings(self):
        text = "\n".join(self.report.warnings)
        self.assertIn("shorter than 300 ms", text)
        self.assertIn("c2-s2 sits at 0.0 s of 00002-00001.mp3", text)

    def test_missing_sentence_id_fails(self):
        broken = os.path.join(self.dir.name, "broken.epub")
        with zipfile.ZipFile(self.src) as zin, zipfile.ZipFile(broken, "w") as zout:
            for info in zin.infolist():
                data = zin.read(info.filename)
                if info.filename.endswith("chapter2.xhtml"):
                    data = data.replace(b'id="c2-s1"', b'id="other"')
                zout.writestr(info, data)
        with self.assertRaises(ConvertError):
            convert(broken, os.path.join(self.dir.name, "x.epub"))

    def test_not_a_readaloud(self):
        plain = os.path.join(self.dir.name, "plain.epub")
        with zipfile.ZipFile(self.src) as zin, zipfile.ZipFile(plain, "w") as zout:
            for info in zin.infolist():
                data = zin.read(info.filename)
                if info.filename.endswith(".opf"):
                    data = data.replace(b' media-overlay="c1_overlay"', b"").replace(b' media-overlay="c2_overlay"', b"")
                zout.writestr(info, data)
        with self.assertRaises(ConvertError):
            convert(plain, os.path.join(self.dir.name, "y.epub"))


class CliTest(unittest.TestCase):
    def test_folder_conversion_and_lookup(self):
        with tempfile.TemporaryDirectory() as d:
            book = os.path.join(d, "books", "Test")
            os.makedirs(book)
            fixture.build(os.path.join(book, "Test (readaloud).epub"))
            out = os.path.join(d, "out")
            buf = io.StringIO()
            with contextlib.redirect_stdout(buf):
                self.assertEqual(cli.main([os.path.join(d, "books"), "-d", out]), 0)
                self.assertEqual(cli.main([os.path.join(d, "books"), "-d", out, "--skip-existing"]), 0)
                result = os.path.join(out, "Test (follow).epub")
                self.assertEqual(cli.main(["lookup", result, "--track", "00001-00001.mp3", "--time", "5"]), 0)
                self.assertEqual(cli.main(["info", result]), 0)
            text = buf.getvalue()
            self.assertIn("ok     Test (readaloud).epub -> Test (follow).epub", text)
            self.assertIn("skip   Test (readaloud).epub", text)
            self.assertIn("c1-s1", text)


if __name__ == "__main__":
    unittest.main()
