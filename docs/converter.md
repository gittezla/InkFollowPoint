# The converter

`inkfollowpoint-convert` turns a readaloud EPUB from Storyteller into a reader edition: the same book
without audio, with a time table the reader can search. It is a small Python package in
[convert/](../convert/) that uses only the standard library.

How to use it day to day is in [setup.md](setup.md#3-convert-a-book). This page explains what it does and
how.

## Commands

```sh
python -m inkfollowpoint_convert [convert] INPUT... [-o FILE | -d DIR] [--skip-existing] [--strict] [--json FILE]
python -m inkfollowpoint_convert info FILE
python -m inkfollowpoint_convert lookup FILE --track NAME --time SECONDS
```

Run them inside `convert/`, or install the package (`pip install ./convert`) and call
`inkfollowpoint-convert` from anywhere. The Docker image has the command as its entry point.

**convert** (the default when the first argument is a file or folder)

| Option | Meaning |
| --- | --- |
| `INPUT...` | Readaloud EPUBs, or folders. A folder is searched, with all its subfolders, for files named `* (readaloud).epub`. |
| `-o`, `--output FILE` | Name of the result. Only with a single input. |
| `-d`, `--output-dir DIR` | Folder for the results. Created if missing. Without it, each result is written next to its input. |
| `--skip-existing` | Skip a book whose result exists and is not older than the input. Makes the command cheap to run after every change of the library. |
| `--strict` | Count warnings as errors (the result is still written). For scripts that should notice doubtful alignment. |
| `--json FILE` | Also write the time table as JSON, for looking at it. With several inputs, the JSON goes next to each result. |

The result is named like the input with `(readaloud)` replaced by `(follow)`. It is written to a temporary
file first and renamed when it is complete, so a reader or a sync tool never sees half a book. The exit code
is 0 when every book was converted, 1 when one failed, 2 for a wrong combination of options.

**info** prints title, book id, and for every audio file its key, name, number of sentences and the end of
its last sentence:

```
title     A Test Book: Second Edition
book id   b4fbd6c7
chapters  2
sentences 8
track     1256  00001-00001.mp3  7 sentences, last ends at 35.0 s
track     6aac  00002-00001.mp3  1 sentences, last ends at 4.0 s
```

**lookup** answers "which sentence is spoken at this position" with exactly the search the reader uses. It
prints the sentence id, the chapter file and the sentence's time span, or "no sentence at this position".
It is the reference for the firmware's lookup.

```
c1-s1  OEBPS/Text/chapter 1.xhtml  3.000-7.500 s
```

## What goes in

A readaloud EPUB is an EPUB 3 with *Media Overlays*. For this project three things in it matter:

- **The text**, XHTML documents in which Storyteller has wrapped every sentence in a `span` with an id.
- **The audio**, usually one file per chapter or part.
- **The overlays**, one SMIL document per text document. Each entry (`par`) pairs a sentence id with an audio
  file and a time span:

  ```xml
  <par>
    <text src="../text/chapter3.xhtml#c3-s17"/>
    <audio src="../audio/00003-00001.mp3" clipBegin="754.210s" clipEnd="757.900s"/>
  </par>
  ```

The ids and paths in this example are made up; the converter takes whatever the book uses. The package
document (OPF) links each text document to its overlay with a `media-overlay` attribute and lists audio and
SMIL files in its manifest.

## What it does

1. **Read the package document.** Find it through `META-INF/container.xml`; read manifest, spine and title.
   If the book has several titles, the one marked as main title wins, otherwise the first.
2. **Walk the overlays** in spine order. For every entry: resolve the text document and the sentence id,
   resolve the audio file, read the time span. SMIL clock values in all usual spellings are understood
   (`12.5s`, `1500ms`, `2min`, `01:02:03.5`).
3. **Locate every sentence in the text.** Each text document is parsed once, counting visible characters
   the way the reader's chapter parser does; the count at the start and the end of every element with an id
   is recorded. That gives each sentence its *visible text offset*. The exact counting rules are part of the
   format: [timetable-format.md](timetable-format.md#visible-text-offset).
4. **Check.** A sentence id that is not in the text stops the conversion, and so do two audio files whose
   names produce the same key. Doubtful alignment produces warnings (below).
5. **Build the time table**: sort the sentences by audio file and start time, write header, tables and
   strings ([timetable-format.md](timetable-format.md)).
6. **Write the reader edition.** Copy every file of the EPUB except audio and SMIL. Remove those from the
   manifest of the package document, along with the `media-overlay` attributes and the `media:` metadata.
   Add the time table as `META-INF/inkfollowpoint.ifp`, stored without compression so the reader can read
   it in place. Text, images and styles are copied unchanged.
7. **Verify the result**: read the written file back and test its checksums.

The package document is edited as text, not parsed and written again, so everything the converter does not
touch stays exactly as Storyteller wrote it.

## Warnings

Warnings do not stop the conversion. They point at places where the mark will probably be wrong, and they
are about Storyteller's alignment, not about the converter.

| Warning | What it means | What to do |
| --- | --- | --- |
| `N sentence(s) shorter than 300 ms, the alignment probably merged them with a neighbour` | Nobody speaks a sentence in under a third of a second. The aligner found no audio of its own for these sentences and squeezed them in. | Usually harmless: the mark skips them. Many of them in one place mean the text and the recording differ there. |
| `ID sits at 0.0 s of FILE although its chapter is in OTHER FILE; check the alignment there` | A few sentences of a chapter were matched to the first seconds of the next audio file. Often the narrator announcing the next chapter was taken for the last words of this one. | The reader will jump back to these sentences for a moment when the next audio file starts. Aligning again may fix it. |
| `ID overlaps the previous sentence in FILE` | Two sentences claim the same stretch of audio. | The earlier one loses the overlap. |
| `FILE: entry without a sentence id skipped` | An overlay entry points at a whole document, not at a sentence. | Nothing; there is nothing to mark. |
| `N manifest item(s) missing in the input already` | The readaloud EPUB lists files it does not contain. | Nothing here; the input was incomplete before. |

## Errors

| Message | Cause |
| --- | --- |
| `META-INF/container.xml is missing, not an EPUB` | The file is not an EPUB. |
| `no Media Overlays found: is this a readaloud EPUB from Storyteller?` | An ordinary ebook without timing. Storyteller has to align it first. |
| `the book has no title (dc:title)` | No title, so no book id. |
| `sentence id X is not in FILE` | The overlay names a sentence the text does not have. The readaloud EPUB is inconsistent; let Storyteller build it again. |
| `audio files A and B share the same key, rename one of them` | Two audio file names have the same 16-bit checksum. Rare. Rename one of the audio files and let Storyteller build the book again. |

## The code

| File | Content |
| --- | --- |
| `inkfollowpoint_convert/cli.py` | Command line: arguments, folder search, output names, messages. |
| `inkfollowpoint_convert/epub.py` | Reading the EPUB, counting visible text, walking the overlays, quality checks, writing the reader edition. |
| `inkfollowpoint_convert/timetable.py` | The time table: ids and keys, writing, reading, lookup. |
| `tests/fixture.py` | Builds a tiny readaloud EPUB in memory for the tests. |
| `tests/golden.py` | A chapter with the special cases of visible text counting, and the expected offsets. The firmware's host test uses the same chapter. |
| `tests/test_convert.py` | The tests. |

Building, testing and the Docker image: [development.md](development.md#converter).
