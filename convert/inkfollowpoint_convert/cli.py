"""Command line: inkfollowpoint-convert."""
from __future__ import annotations

import argparse
import json
import os
import sys
from pathlib import Path

from . import __version__
from .epub import ConvertError, convert, read_reader_timetable
from .timetable import find_sentence, track_key

SUFFIX_IN = " (readaloud)"
SUFFIX_OUT = " (follow)"


def output_name(src: Path, out_dir: Path | None) -> Path:
    stem = src.stem
    if stem.endswith(SUFFIX_IN):
        stem = stem[: -len(SUFFIX_IN)]
    return (out_dir or src.parent) / f"{stem}{SUFFIX_OUT}.epub"


def _inputs(paths: list[str]) -> list[Path]:
    found: list[Path] = []
    for p in map(Path, paths):
        if p.is_dir():
            found += sorted(x for x in p.rglob("*.epub")
                            if x.stem.endswith(SUFFIX_IN) and not x.stem.endswith(SUFFIX_OUT))
        else:
            found.append(p)
    return found


def cmd_convert(a: argparse.Namespace) -> int:
    inputs = _inputs(a.input)
    if not inputs:
        print("no readaloud EPUB found", file=sys.stderr)
        return 1
    if a.output and len(inputs) != 1:
        print("--output works with a single input only, use --output-dir", file=sys.stderr)
        return 2
    out_dir = Path(a.output_dir) if a.output_dir else None
    if out_dir:
        out_dir.mkdir(parents=True, exist_ok=True)
    failed = 0
    for src in inputs:
        dst = Path(a.output) if a.output else output_name(src, out_dir)
        if dst.exists() and a.skip_existing and dst.stat().st_mtime >= src.stat().st_mtime:
            print(f"skip   {src.name} (up to date)")
            continue
        tmp = dst.with_name(dst.name + ".part")
        try:
            tt, report = convert(str(src), str(tmp))
            os.replace(tmp, dst)
        except (ConvertError, OSError, ValueError) as e:
            failed += 1
            print(f"error  {src.name}: {e}", file=sys.stderr)
            if tmp.exists():
                tmp.unlink()
            continue
        print(f"ok     {src.name} -> {dst.name}")
        print(f"       {len(tt.sentences)} sentences, {len(tt.chapters)} chapters, {len(tt.tracks)} audio files, "
              f"book id {tt.book_id:08x}, removed {report.removed_files} files "
              f"({report.removed_bytes / 1048576:.1f} MB), {dst.stat().st_size / 1024:.0f} KB written")
        for w in report.warnings:
            print(f"       warning: {w}")
        if a.json:
            Path(a.json if len(inputs) == 1 else dst.with_suffix(".json")).write_text(
                json.dumps(as_json(tt), indent=1, ensure_ascii=False), encoding="utf-8")
        if a.strict and report.warnings:
            failed += 1
    return 1 if failed else 0


def as_json(tt) -> dict:
    return {
        "title": tt.title,
        "book_id": f"{tt.book_id:08x}",
        "tracks": [{"name": t.name, "key": f"{t.key:04x}", "last_end_ms": t.last_end_ms,
                    "first_sentence": t.first_sentence, "sentences": t.sentence_count} for t in tt.tracks],
        "chapters": [{"spine_index": c.spine_index, "href": c.href} for c in tt.chapters],
        "sentences": [{"id": s.fragment, "track": s.track, "chapter": s.chapter,
                       "start_ms": s.start_ms, "end_ms": s.end_ms} for s in tt.sentences],
    }


def cmd_info(a: argparse.Namespace) -> int:
    tt = read_reader_timetable(a.file)
    print(f"title     {tt.title}")
    print(f"book id   {tt.book_id:08x}")
    print(f"chapters  {len(tt.chapters)}")
    print(f"sentences {len(tt.sentences)}")
    for t in tt.tracks:
        print(f"track     {t.key:04x}  {t.name}  {t.sentence_count} sentences, last ends at {t.last_end_ms / 1000:.1f} s")
    return 0


def cmd_lookup(a: argparse.Namespace) -> int:
    tt = read_reader_timetable(a.file)
    s = find_sentence(tt, track_key(a.track), round(a.time * 1000))
    if s is None:
        print("no sentence at this position")
        return 1
    print(f"{s.fragment}  {tt.chapters[s.chapter].href}  {s.start_ms / 1000:.3f}-{s.end_ms / 1000:.3f} s")
    return 0


def main(argv: list[str] | None = None) -> int:
    argv = list(sys.argv[1:] if argv is None else argv)
    if argv and argv[0] not in {"convert", "info", "lookup", "-h", "--help", "--version"}:
        argv.insert(0, "convert")
    ap = argparse.ArgumentParser(prog="inkfollowpoint-convert",
                                 description="Turn a Storyteller readaloud EPUB into an InkFollowPoint reader EPUB.")
    ap.add_argument("--version", action="version", version=f"%(prog)s {__version__}")
    sub = ap.add_subparsers(dest="cmd", required=True)
    c = sub.add_parser("convert", help="convert readaloud EPUBs (files or folders)")
    c.add_argument("input", nargs="+", help="readaloud EPUB(s) or folders to search for '* (readaloud).epub'")
    c.add_argument("-o", "--output", help="output file (single input only)")
    c.add_argument("-d", "--output-dir", help="write results here instead of next to the input")
    c.add_argument("--json", help="also write the time table as JSON (for checking)")
    c.add_argument("--skip-existing", action="store_true", help="skip books whose output is newer than the input")
    c.add_argument("--strict", action="store_true", help="treat warnings as errors")
    c.set_defaults(func=cmd_convert)
    i = sub.add_parser("info", help="show the time table of a reader EPUB")
    i.add_argument("file")
    i.set_defaults(func=cmd_info)
    lk = sub.add_parser("lookup", help="which sentence is spoken at a position (same lookup as the reader)")
    lk.add_argument("file")
    lk.add_argument("--track", required=True, help="audio file name, e.g. 00003-00001.mp3")
    lk.add_argument("--time", required=True, type=float, help="position in that audio file, in seconds")
    lk.set_defaults(func=cmd_lookup)
    a = ap.parse_args(argv)
    try:
        return a.func(a)
    except ConvertError as e:
        print(f"error: {e}", file=sys.stderr)
        return 1


if __name__ == "__main__":
    sys.exit(main())
